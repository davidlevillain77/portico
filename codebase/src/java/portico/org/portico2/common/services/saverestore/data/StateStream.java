/*
 *   This file is part of portico.
 *
 *   portico is free software; you can redistribute it and/or modify
 *   it under the terms of the Common Developer and Distribution License (CDDL) 
 *   as published by Sun Microsystems. For more information see the LICENSE file.
 *   
 *   Use of this software is strictly AT YOUR OWN RISK!!!
 *   If something bad happens you do not have permission to come crying to me.
 *   (that goes for your lawyer as well)
 *
 */
package org.portico2.common.services.saverestore.data;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;

import org.portico.lrc.compat.JRTIinternalError;
import org.portico.lrc.model.ACMetadata;
import org.portico.lrc.model.ICMetadata;
import org.portico.lrc.model.OCMetadata;
import org.portico.lrc.model.ObjectModel;
import org.portico.lrc.model.Space;

/**
 * Turns a piece of federation state into bytes and back, for federation save and restore.
 * <p/>
 * The state (object instances, interests, regions...) points all over the object model. The
 * model is not part of what gets saved: a reference to one of its classes is written as the
 * handle of that class, and resolved against the live model when the state is read back. What
 * comes out of {@link #read(ObjectModel, byte[])} is therefore wired to the same model
 * objects as everything else in the running RTI or LRC.
 */
public class StateStream
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	private StateStream()
	{
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
	/**
	 * Write the given objects, in one go so that what they share stays shared.
	 */
	public static byte[] write( Object... state ) throws JRTIinternalError
	{
		try
		{
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			Writer writer = new Writer( bytes );
			writer.writeObject( state );
			writer.close();
			return bytes.toByteArray();
		}
		catch( IOException e )
		{
			throw new JRTIinternalError( "Could not save the state: "+e.getMessage(), e );
		}
	}

	/**
	 * Read back what {@link #write(Object...)} produced.
	 * 
	 * @param fom the object model the state has to refer to
	 */
	public static Object[] read( ObjectModel fom, byte[] data ) throws JRTIinternalError
	{
		try
		{
			Reader reader = new Reader( new ByteArrayInputStream(data), fom );
			return (Object[])reader.readObject();
		}
		catch( Exception e )
		{
			throw new JRTIinternalError( "Could not read the saved state: "+e.getMessage(), e );
		}
	}

	/**
	 * @return true if the class is part of the management object model. The objects of those
	 *         classes describe the federation as it is now; they are not saved or restored.
	 */
	public static boolean isMom( OCMetadata type )
	{
		for( OCMetadata current = type; current != null; current = current.getParent() )
		{
			OCMetadata parent = current.getParent();
			if( parent != null && parent.getParent() == null )
			{
				String name = current.getLocalName();
				return "HLAmanager".equals(name) || "Manager".equals(name);
			}
		}
		
		return false;
	}

	//----------------------------------------------------------
	//                      INNER CLASSES
	//----------------------------------------------------------
	/** Stands in the stream for a piece of the object model */
	private static class ModelReference implements Serializable
	{
		private static final long serialVersionUID = 1L;
		private static final int MODEL = 0, OBJECT_CLASS = 1, ATTRIBUTE = 2, INTERACTION = 3, SPACE = 4;
		private final int kind;
		private final int handle;
		private final int container;
		
		private ModelReference( int kind, int handle, int container )
		{
			this.kind = kind;
			this.handle = handle;
			this.container = container;
		}
	}

	private static class Writer extends ObjectOutputStream
	{
		private Writer( OutputStream out ) throws IOException
		{
			super( out );
			enableReplaceObject( true );
		}

		@Override
		protected Object replaceObject( Object object ) throws IOException
		{
			if( object instanceof OCMetadata )
			{
				return new ModelReference( ModelReference.OBJECT_CLASS, ((OCMetadata)object).getHandle(), 0 );
			}
			else if( object instanceof ACMetadata )
			{
				ACMetadata attribute = (ACMetadata)object;
				OCMetadata container = attribute.getContainer();
				return new ModelReference( ModelReference.ATTRIBUTE,
				                           attribute.getHandle(),
				                           container == null ? -1 : container.getHandle() );
			}
			else if( object instanceof ICMetadata )
			{
				return new ModelReference( ModelReference.INTERACTION, ((ICMetadata)object).getHandle(), 0 );
			}
			else if( object instanceof Space )
			{
				return new ModelReference( ModelReference.SPACE, ((Space)object).getHandle(), 0 );
			}
			else if( object instanceof ObjectModel )
			{
				return new ModelReference( ModelReference.MODEL, 0, 0 );
			}

			return object;
		}
	}

	private static class Reader extends ObjectInputStream
	{
		private final ObjectModel fom;

		private Reader( InputStream in, ObjectModel fom ) throws IOException
		{
			super( in );
			this.fom = fom;
			enableResolveObject( true );
		}

		@Override
		protected Object resolveObject( Object object ) throws IOException
		{
			if( object instanceof ModelReference == false )
				return object;
			
			ModelReference reference = (ModelReference)object;
			Object found = null;
			switch( reference.kind )
			{
				case ModelReference.MODEL:
					return fom;
				case ModelReference.OBJECT_CLASS:
					found = fom.getObjectClass( reference.handle );
					break;
				case ModelReference.ATTRIBUTE:
					OCMetadata container = fom.getObjectClass( reference.container );
					found = container == null ? null : container.getAttribute( reference.handle );
					break;
				case ModelReference.INTERACTION:
					found = fom.getInteractionClass( reference.handle );
					break;
				case ModelReference.SPACE:
					found = fom.getSpace( reference.handle );
					break;
				default:
					break;
			}
			
			if( found == null )
				throw new IOException( "The saved state refers to something the object model no longer has" );
			
			return found;
		}
	}
}
