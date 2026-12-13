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
package org.portico2.lrc.services.ownership.outgoing;

import java.util.Map;
import java.util.Set;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.services.ownership.msg.AttributeDivest;
import org.portico.lrc.services.ownership.msg.AttributeRelease;
import org.portico.lrc.services.ownership.msg.DivestConfirmation;
import org.portico2.common.messaging.MessageContext;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.lrc.LRCMessageHandler;
import org.portico2.lrc.services.object.data.LACInstance;
import org.portico2.lrc.services.object.data.LOCInstance;

/**
 * Sends an ownership management request to the RTI, which holds the rules and the state.
 * The only thing done locally is to note which attributes the federate has just let go of,
 * so that it cannot update them from the moment the call returns.
 */
public class OwnershipRequestHandler extends LRCMessageHandler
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
	@SuppressWarnings("unchecked")
	public void process( MessageContext context ) throws JException
	{
		lrcState.checkJoined();
		lrcState.checkSave();
		lrcState.checkRestore();

		PorticoMessage request = context.getRequest();
		if( logger.isDebugEnabled() )
			logger.debug( "ATTEMPT Ownership request [%s]", request.getType() );

		connection.sendControlRequest( context );
		if( context.isErrorResponse() )
			throw context.getErrorResponseException();

		// what did we just stop owning?
		if( request instanceof AttributeDivest )
		{
			AttributeDivest divest = (AttributeDivest)request;
			if( divest.isUnconditional() )
				letGo( divest.getObjectHandle(), divest.getAttributes() );
		}
		else if( request instanceof DivestConfirmation )
		{
			DivestConfirmation confirm = (DivestConfirmation)request;
			letGo( confirm.getObjectHandle(), confirm.getAttributes() );
		}
		else if( request instanceof AttributeRelease && ((AttributeRelease)request).isDenied() == false )
		{
			Object divested = context.getResponse().getResult();
			if( divested instanceof Set )
				letGo( ((AttributeRelease)request).getObjectHandle(), (Set<Integer>)divested );
		}

		if( logger.isDebugEnabled() )
			logger.debug( "SUCCESS Ownership request [%s]", request.getType() );
	}

	private void letGo( int objectHandle, Set<Integer> attributes )
	{
		LOCInstance instance = repository.getObject( objectHandle );
		if( instance == null || attributes == null )
			return;
		
		for( int attribute : attributes )
		{
			LACInstance attributeInstance = instance.getAttribute( attribute );
			if( attributeInstance != null && attributeInstance.isOwnedBy(federateHandle()) )
				attributeInstance.unown();
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
