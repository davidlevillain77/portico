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
package org.portico2.lrc.services.ownership.incoming;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.services.ownership.msg.OwnershipAcquired;
import org.portico2.common.messaging.MessageContext;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.lrc.LRCMessageHandler;
import org.portico2.lrc.services.object.data.LACInstance;
import org.portico2.lrc.services.object.data.LOCInstance;

/**
 * Receives the ownership notifications the RTI sends. They are always addressed to one
 * federate, so anything meant for another one stops here. When the notification says the
 * federate now owns attributes, that is recorded before the callback is delivered.
 */
public class OwnershipNoticeHandler extends LRCMessageHandler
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
		PorticoMessage notice = context.getRequest();

		// the RTI changed the owner of attributes on its own (MOM): every LRC takes note
		if( notice instanceof org.portico2.common.services.ownership.msg.OwnershipChanged )
		{
			org.portico2.common.services.ownership.msg.OwnershipChanged changed =
				(org.portico2.common.services.ownership.msg.OwnershipChanged)notice;
			LOCInstance instance = repository.getObject( changed.getObjectHandle() );
			if( instance != null )
			{
				for( int attribute : changed.getAttributeHandles() )
				{
					LACInstance attributeInstance = instance.getAttribute( attribute );
					if( attributeInstance != null )
						attributeInstance.setOwner( changed.getOwner() );
				}
			}

			context.success();
			return;
		}

		vetoUnlessForUs( notice );

		if( logger.isDebugEnabled() )
			logger.debug( "OWNERSHIP notice [%s]", notice.getType() );

		if( notice instanceof OwnershipAcquired )
		{
			OwnershipAcquired acquired = (OwnershipAcquired)notice;
			LOCInstance instance = repository.getObject( acquired.getObjectHandle() );
			if( instance == null )
				veto( "Ownership of an object that isn't known here" );

			for( int attribute : acquired.getAttributeHandles() )
			{
				LACInstance attributeInstance = instance.getAttribute( attribute );
				if( attributeInstance != null )
					attributeInstance.setOwner( federateHandle() );
			}
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
