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
package org.portico2.rti.services.saverestore.incoming;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JRTIinternalError;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.saverestore.msg.SaveRestoreRequest;
import org.portico2.rti.services.RTIMessageHandler;
import org.portico2.rti.services.saverestore.data.SaveRestoreService;

/**
 * Receives every federation save and restore request a federate makes and hands it to the
 * federation's {@link SaveRestoreService}, which holds the rules.
 */
public class SaveRestoreHandler extends RTIMessageHandler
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
		SaveRestoreRequest request = context.getRequest( SaveRestoreRequest.class, this );
		int federate = request.getSourceFederate();
		checkIsMember( federate );
		SaveRestoreService service = federation.getSaveRestoreService();

		if( logger.isDebugEnabled() )
		{
			logger.debug( "SAVE/RESTORE request [%s] from federate [%s]: label=%s",
			              request.getOperation(), moniker(federate), request.getLabel() );
		}

		switch( request.getOperation() )
		{
			case REQUEST_SAVE:
				service.requestSave( federate, request.getLabel(), request.getTime() );
				break;
			case SAVE_BEGUN:
				service.saveBegun( federate );
				break;
			case SAVE_COMPLETE:
				service.saveComplete( federate, true, request.getState() );
				break;
			case SAVE_NOT_COMPLETE:
				service.saveComplete( federate, false, null );
				break;
			case ABORT_SAVE:
				service.abortSave( federate );
				break;
			case QUERY_SAVE:
				service.querySave( federate );
				break;
			case REQUEST_RESTORE:
				service.requestRestore( federate, request.getLabel() );
				break;
			case RESTORE_COMPLETE:
				service.restoreComplete( federate, true );
				break;
			case RESTORE_NOT_COMPLETE:
				service.restoreComplete( federate, false );
				break;
			case ABORT_RESTORE:
				service.abortRestore( federate );
				break;
			case QUERY_RESTORE:
				service.queryRestore( federate );
				break;
			default:
				throw new JRTIinternalError( "Not a save or restore request: "+request.getOperation() );
		}

		context.success();
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
