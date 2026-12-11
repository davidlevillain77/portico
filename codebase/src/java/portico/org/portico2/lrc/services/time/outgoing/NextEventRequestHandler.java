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
package org.portico2.lrc.services.time.outgoing;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JFederationTimeAlreadyPassed;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.time.data.TimeStatus;
import org.portico2.common.services.time.msg.NextEventRequest;
import org.portico2.lrc.LRCMessageHandler;

public class NextEventRequestHandler extends LRCMessageHandler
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
		// basic validity checks
		lrcState.checkJoined();          // FederateNotExecutionMemeber
		lrcState.checkAdvancing();       // TimeAdvanceAlreadyInProgress
		lrcState.checkTimeRegulation();  // EnableTimeRegulationPending
		lrcState.checkTimeConstrained(); // EnableTimeConstrainedPending
		lrcState.checkSave();            // SaveInProgress
		lrcState.checkRestore();         // RestoreInProgress

		NextEventRequest request = context.getRequest( NextEventRequest.class, this );
		double time = request.getTime();
		TimeStatus ourStatus = timeStatus();
		if( logger.isDebugEnabled() )
			logger.debug( "REQUEST Next message request for ["+moniker()+"]: time="+time );

		if( time < ourStatus.getCurrentTime() )
			throw new JFederationTimeAlreadyPassed( "Time " + time + " has already passed" );

		// The RTI decides how far we go: it knows which TSO messages are on their way to us,
		// including those that have not reached our queue yet. Asking for the timestamp at
		// the head of the local queue, as used to be done here, could skip such a message.
		ourStatus.timeAdvanceRequested( time );
		ourStatus.nextMessage = true;

		connection.sendControlRequest( context );
		if( context.isErrorResponse() )
		{
			ourStatus.advanceGrantCallbackProcessed( ourStatus.getCurrentTime() ); // not advancing
			throw context.getErrorResponseException();
		}

		context.success();
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
