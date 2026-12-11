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
import org.portico2.common.services.time.msg.NextEventRequest;
import org.portico2.rti.services.RTIMessageHandler;

/**
 * A federate asks to move to its next TSO message, or to the given time if no message comes
 * before it. The grant stops at the first message, so the federate never skips an event.
 */
public class NextEventRequestHandler extends RTIMessageHandler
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
		NextEventRequest request = context.getRequest( NextEventRequest.class, this );
		int federate = request.getSourceFederate();
		double newTime = request.getTime();

		if( logger.isDebugEnabled() )
		{
			logger.debug( "Federate [%s] requests NEXT MESSAGE up to time [%f]%s",
			              moniker(federate), newTime, request.isNera() ? " (available)" : "" );
		}

		timeManager.requestAdvance( federate, newTime, true, request.isNera() );
		timeManager.recalculateLBTS();
		federation.issueTimeAdvances();
		context.success();
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
