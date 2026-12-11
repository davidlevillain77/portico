/*
 *   Copyright 2018 The Portico Project
 *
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
package org.portico2.common.services.federation.msg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.portico.lrc.model.ObjectModel;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.MessageType;

/**
 * Sent by the RTI to the federates already in a federation when a joining federate extends
 * the federation's object model with FOM modules of its own. Each receiver merges the same
 * modules into its copy of the model, so that every federate can resolve the new classes.
 */
public class ExtendFom extends PorticoMessage
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final long serialVersionUID = 98121116105109L;

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private byte[] modules; // serialized on construction, see the constructor

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	/**
	 * The modules are captured as they are right now. This matters: the message is only
	 * put on the wire later, and the receivers must merge exactly what the RTI merged, not
	 * whatever the module objects have become once the RTI has worked with them.
	 */
	public ExtendFom( List<ObjectModel> modules )
	{
		try
		{
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			ObjectOutputStream out = new ObjectOutputStream( bytes );
			out.writeObject( new ArrayList<>(modules) );
			out.close();
			this.modules = bytes.toByteArray();
		}
		catch( IOException e )
		{
			throw new IllegalStateException( "Could not capture FOM modules: "+e.getMessage(), e );
		}
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public MessageType getType()
	{
		return MessageType.ExtendFom;
	}

	/** @return A fresh copy of the modules, as they were when the message was created */
	@SuppressWarnings("unchecked")
	public List<ObjectModel> getModules()
	{
		try
		{
			ObjectInputStream in = new ObjectInputStream( new ByteArrayInputStream(modules) );
			return (List<ObjectModel>)in.readObject();
		}
		catch( IOException | ClassNotFoundException e )
		{
			throw new IllegalStateException( "Could not read FOM modules: "+e.getMessage(), e );
		}
	}

	/**
	 * The model has to be extended as soon as the message arrives, not when the federate next
	 * asks for callbacks: the federate may ask for the handle of a new class at any moment.
	 */
	@Override
	public boolean isImmediateProcessingRequired()
	{
		return true;
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
