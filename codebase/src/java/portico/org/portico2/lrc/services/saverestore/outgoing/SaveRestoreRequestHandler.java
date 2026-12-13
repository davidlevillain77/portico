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
package org.portico2.lrc.services.saverestore.outgoing;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JSaveNotInitiated;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.saverestore.msg.SaveRestoreRequest;
import org.portico2.lrc.LRCMessageHandler;

/**
 * Sends a federation save or restore request to the RTI, which runs the save or the restore.
 * When the federate reports that it has saved itself, what the LRC knows goes along: the RTI
 * keeps it with the save and gives it back when the save is restored.
 */
public class SaveRestoreRequestHandler extends LRCMessageHandler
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
		lrcState.checkJoined();
		SaveRestoreRequest request = context.getRequest( SaveRestoreRequest.class, this );
		
		// what can't be asked while a save or a restore is going on
		switch( request.getOperation() )
		{
			case REQUEST_SAVE:
			case REQUEST_RESTORE:
				lrcState.checkSave();
				lrcState.checkRestore();
				break;
			case SAVE_BEGUN:
				lrcState.checkRestore();
				if( lrcState.isSaveInProgress() == false )
					throw new JSaveNotInitiated( "The federate has not been told to save" );
				break;
			case SAVE_COMPLETE:
				lrcState.checkRestore();
				if( lrcState.isSaveInProgress() && lrcState.isSaveBegun() )
					request.setState( lrcState.saveState() );
				break;
			case SAVE_NOT_COMPLETE:
			case QUERY_SAVE:
				lrcState.checkRestore();
				break;
			case RESTORE_COMPLETE:
			case RESTORE_NOT_COMPLETE:
			case QUERY_RESTORE:
				lrcState.checkSave();
				break;
			default:
				break;
		}

		if( logger.isDebugEnabled() )
			logger.debug( "ATTEMPT Save/restore request [%s]: label=%s", request.getOperation(), request.getLabel() );

		connection.sendControlRequest( context );
		if( context.isErrorResponse() )
			throw context.getErrorResponseException();
		
		if( request.getOperation() == SaveRestoreRequest.Operation.SAVE_BEGUN )
			lrcState.setSaveBegun( true );

		if( logger.isDebugEnabled() )
			logger.debug( "SUCCESS Save/restore request [%s]", request.getOperation() );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
