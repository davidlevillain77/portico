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
package org.portico2.rti.services.time.incoming;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.time.msg.FlushQueueRequest;
import org.portico2.rti.services.RTIMessageHandler;

/**
 * A federate asks for all the TSO messages it has, whatever their timestamp, and to be
 * moved as far as is safe towards the given time. Unlike the other requests this one never
 * waits: the grant is issued at once.
 */
public class FlushQueueRequestHandler extends RTIMessageHandler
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
		FlushQueueRequest request = context.getRequest( FlushQueueRequest.class, this );
		int federate = request.getSourceFederate();

		double granted = timeManager.flush( federate, request.getTime() );
		if( logger.isDebugEnabled() )
		{
			logger.debug( "Federate [%s] FLUSHED its queue up to [%f], granted to [%f]",
			              moniker(federate), request.getTime(), granted );
		}

		federation.sendTimeAdvanceGrant( federate, granted, true );

		// its guarantee to the others has changed, which may be what some were waiting for
		federation.issueTimeAdvances();
		context.success();
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
