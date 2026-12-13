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
package org.portico.impl.hla1516e.handlers2;

import java.util.Map;

import org.portico.impl.hla1516e.types.HLA1516eHandle;
import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.services.ownership.msg.QueryOwnershipResponse;
import org.portico2.common.messaging.MessageContext;

import hla.rti1516e.ObjectInstanceHandle;
import hla.rti1516e.exceptions.FederateInternalError;

/**
 * Delivers the answer to queryAttributeOwnership: informAttributeOwnership,
 * attributeIsNotOwned or attributeIsOwnedByRTI.
 */
public class OwnershipQueryCallbackHandler extends LRC1516eCallbackHandler
{
	@Override
	public void configure( Map<String,Object> properties ) throws JConfigurationException
	{
		super.configure( properties );
	}

	@Override
	public void callback( MessageContext context ) throws FederateInternalError
	{
		QueryOwnershipResponse notice = context.getRequest( QueryOwnershipResponse.class, this );
		ObjectInstanceHandle object = new HLA1516eHandle( notice.getObjectHandle() );
		HLA1516eHandle attribute = new HLA1516eHandle( notice.getAttributeHandle() );
		if( logger.isTraceEnabled() )
			logger.trace( "CALLBACK attribute ownership (object="+object+",attribute="+attribute+",owner="+notice.getOwner()+")" );

		if( notice.isUnowned() )
			fedamb().attributeIsNotOwned( object, attribute );
		else if( notice.isOwnedByRti() )
			fedamb().attributeIsOwnedByRTI( object, attribute );
		else
			fedamb().informAttributeOwnership( object, attribute, new HLA1516eHandle(notice.getOwner()) );
		context.success();
	}
}
