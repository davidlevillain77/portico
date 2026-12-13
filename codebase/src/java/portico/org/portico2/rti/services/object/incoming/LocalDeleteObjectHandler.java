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
package org.portico2.rti.services.object.incoming;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JObjectNotKnown;
import org.portico.lrc.model.OCMetadata;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.object.msg.DiscoverObject;
import org.portico2.common.services.object.msg.LocalDelete;
import org.portico2.rti.services.RTIMessageHandler;
import org.portico2.rti.services.object.data.ROCInstance;

/**
 * Handles the local deletion of an object instance by a federate. The federate forgets the
 * instance; if its subscriptions still cover the class of the object, it discovers the
 * instance again, as the most specific class it is now subscribed to. If they do not, the
 * instance will be discovered again when a later subscription covers it.
 */
public class LocalDeleteObjectHandler extends RTIMessageHandler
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

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public void configure( Map<String,Object> properties ) throws JConfigurationException
	{
		super.configure( properties );
	}

	@Override
	public void process( MessageContext context ) throws JException
	{
		LocalDelete request = context.getRequest( LocalDelete.class, this );
		int federateHandle = request.getSourceFederate();
		int objectHandle = request.getObjectHandle();

		ROCInstance instance = repository.getObject( objectHandle );
		if( instance == null )
			throw new JObjectNotKnown( "Can't local delete object ["+objectHandle+"]: unknown" );

		// the federate no longer knows the instance
		instance.undiscover( federateHandle );
		context.success();

		if( logger.isDebugEnabled() )
		{
			logger.debug( "Federate [%s] locally deleted object [%s]",
			              moniker(federateHandle),
			              objectMoniker(objectHandle) );
		}

		// rediscovery check: is the federate still subscribed to the class or a parent of it?
		OCMetadata discoveredAs = interests.getDiscoveryType( federateHandle,
		                                                      instance.getRegisteredClassHandle() );
		if( discoveredAs == null )
			return;

		instance.discover( federateHandle, discoveredAs );
		DiscoverObject discover = new DiscoverObject( instance );
		discover.setClassHandle( instance.getRegisteredClassHandle() );
		// the federate removes the instance once it has our answer: the discovery must wait
		discover.setImmediateProcessingFlag( false );
		momManager.objectDiscovered( federateHandle, instance );
		super.queueUnicast( discover, federateHandle );

		if( logger.isDebugEnabled() )
		{
			logger.debug( "Queued rediscovery of object [%s] for federate [%s] (discoveredAs=%s)",
			              objectMoniker(objectHandle),
			              moniker(federateHandle),
			              ocMoniker(discoveredAs.getHandle()) );
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
