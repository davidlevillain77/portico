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

import org.portico.impl.hla1516e.types.HLA1516eAttributeHandleSet;
import org.portico.impl.hla1516e.types.HLA1516eHandle;
import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.services.ownership.msg.AttributeDivest;
import org.portico2.common.messaging.MessageContext;

import hla.rti1516e.AttributeHandleSet;
import hla.rti1516e.ObjectInstanceHandle;
import hla.rti1516e.exceptions.FederateInternalError;

/**
 * Delivers requestAttributeOwnershipAssumption: attributes are on offer or unowned.
 */
public class AssumptionRequestCallbackHandler extends LRC1516eCallbackHandler
{
	@Override
	public void configure( Map<String,Object> properties ) throws JConfigurationException
	{
		super.configure( properties );
	}

	@Override
	public void callback( MessageContext context ) throws FederateInternalError
	{
		AttributeDivest notice = context.getRequest( AttributeDivest.class, this );
		ObjectInstanceHandle object = new HLA1516eHandle( notice.getObjectHandle() );
		AttributeHandleSet attributes = new HLA1516eAttributeHandleSet( notice.getAttributes() );
		byte[] tag = notice.getTag() == null ? new byte[0] : notice.getTag();
		if( logger.isTraceEnabled() )
			logger.trace( "CALLBACK requestAttributeOwnershipAssumption(object="+object+",attributes="+attributes+")" );

		fedamb().requestAttributeOwnershipAssumption( object, attributes, tag );
		helper.reportServiceInvocation( "requestAttributeOwnershipAssumption", true, null, object, attributes, tag );
		context.success();
	}
}
