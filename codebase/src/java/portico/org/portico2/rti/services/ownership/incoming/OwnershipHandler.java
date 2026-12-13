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
package org.portico2.rti.services.ownership.incoming;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JRTIinternalError;
import org.portico.lrc.services.ownership.msg.AttributeDivest;
import org.portico.lrc.services.ownership.msg.AttributeRelease;
import org.portico.lrc.services.ownership.msg.CancelAcquire;
import org.portico.lrc.services.ownership.msg.CancelDivest;
import org.portico.lrc.services.ownership.msg.DivestConfirmation;
import org.portico.lrc.services.ownership.msg.QueryOwnership;
import org.portico2.common.messaging.MessageContext;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.services.ownership.msg.AttributeAcquire;
import org.portico2.rti.services.RTIMessageHandler;
import org.portico2.rti.services.ownership.data.OwnershipService;

/**
 * Receives every ownership management request a federate makes and hands it to the
 * federation's {@link OwnershipService}, which holds the rules.
 */
public class OwnershipHandler extends RTIMessageHandler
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
		PorticoMessage message = context.getRequest();
		int federate = message.getSourceFederate();
		checkIsMember( federate );
		OwnershipService service = federation.getOwnershipService();
		
		if( logger.isDebugEnabled() )
			logger.debug( "OWNERSHIP request [%s] from federate [%s]", message.getType(), moniker(federate) );

		if( message instanceof AttributeDivest )
		{
			AttributeDivest request = (AttributeDivest)message;
			if( request.isUnconditional() )
				service.divestUnconditionally( federate, request.getObjectHandle(), copy(request.getAttributes()) );
			else
				service.divestNegotiated( federate, request.getObjectHandle(), copy(request.getAttributes()), request.getTag() );
			context.success();
		}
		else if( message instanceof AttributeAcquire )
		{
			AttributeAcquire request = (AttributeAcquire)message;
			if( request.isIfAvailable() )
				service.acquireIfAvailable( federate, request.getObjectHandle(), copy(request.getAttributes()) );
			else
				service.acquire( federate, request.getObjectHandle(), copy(request.getAttributes()), request.getTag() );
			context.success();
		}
		else if( message instanceof AttributeRelease )
		{
			AttributeRelease request = (AttributeRelease)message;
			if( request.isDenied() )
			{
				service.releaseDenied( federate, request.getObjectHandle(), copy(request.getAttributes()) );
				context.success();
			}
			else
			{
				Set<Integer> divested = service.divestIfWanted( federate, request.getObjectHandle(), copy(request.getAttributes()) );
				context.success( new HashSet<Integer>(divested) );
			}
		}
		else if( message instanceof DivestConfirmation )
		{
			DivestConfirmation request = (DivestConfirmation)message;
			service.confirmDivestiture( federate, request.getObjectHandle(), copy(request.getAttributes()), request.getTag() );
			context.success();
		}
		else if( message instanceof CancelDivest )
		{
			CancelDivest request = (CancelDivest)message;
			service.cancelDivest( federate, request.getObjectHandle(), copy(request.getAttributes()) );
			context.success();
		}
		else if( message instanceof CancelAcquire )
		{
			CancelAcquire request = (CancelAcquire)message;
			service.cancelAcquire( federate, request.getObjectHandle(), copy(request.getAttributes()) );
			context.success();
		}
		else if( message instanceof QueryOwnership )
		{
			QueryOwnership request = (QueryOwnership)message;
			service.query( federate, request.getObjectHandle(), request.getAttributeHandle() );
			context.success();
		}
		else
		{
			throw new JRTIinternalError( "Not an ownership request: "+message.getType() );
		}
	}

	private Set<Integer> copy( Set<Integer> attributes )
	{
		return attributes == null ? new HashSet<>() : new HashSet<>( attributes );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
