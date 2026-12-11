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
import org.portico2.common.services.time.data.TimeStatus;
import org.portico2.common.services.time.msg.TimeAdvanceGrant;
import org.portico2.common.services.time.msg.TimeAdvanceRequest;
import org.portico2.rti.services.RTIMessageHandler;

public class TimeAdvanceRequestHandler extends RTIMessageHandler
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
		TimeAdvanceRequest request = context.getRequest( TimeAdvanceRequest.class, this );
		int federate = request.getSourceFederate();
		double newTime = request.getTime();

		// A dummy request only asks for the pending requests to be looked at again
		if( request.isDummyRequest() == false )
		{
			if( logger.isDebugEnabled() )
			{
				logger.debug( "Federate [%s] requests ADVANCE to time [%f]%s",
				              moniker(federate), newTime, request.isTara() ? " (available)" : "" );
			}

			timeManager.requestAdvance( federate, newTime, false, request.isTara() );
		}

		// This request may be grantable at once, and as it moves what the federate guarantees
		// to the others, it may be what some of them were waiting for
		timeManager.recalculateLBTS();
		federation.issueTimeAdvances();
		context.success();
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
