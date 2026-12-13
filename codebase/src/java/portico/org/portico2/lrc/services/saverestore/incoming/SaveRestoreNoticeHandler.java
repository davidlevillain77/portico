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
package org.portico2.lrc.services.saverestore.incoming;

import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice;
import org.portico2.lrc.LRCMessageHandler;

/**
 * Receives what the RTI says about a federation save or restore, before the federate gets the
 * callback. This is where the LRC notes that a save or a restore is going on (most services
 * are refused meanwhile) and where, on a restore, it goes back to what it knew at the save.
 */
public class SaveRestoreNoticeHandler extends LRCMessageHandler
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
		SaveRestoreNotice notice = context.getRequest( SaveRestoreNotice.class, this );
		vetoUnlessForUs( notice );
		
		if( logger.isDebugEnabled() )
			logger.debug( "SAVE/RESTORE notice [%s]: label=%s", notice.getKind(), notice.getLabel() );

		switch( notice.getKind() )
		{
			case INITIATE_SAVE:
				lrcState.setSaveInProgress( notice.getLabel() );
				break;
			case FEDERATION_SAVED:
			case FEDERATION_NOT_SAVED:
				lrcState.setSaveInProgress( null );
				break;
			case RESTORE_BEGUN:
				lrcState.setRestoreInProgress( notice.getLabel() );
				break;
			case INITIATE_RESTORE:
				// The federates change handles one after the other. The instruction for the
				// federate that had the handle we have just been given may still come by: it
				// is not for us.
				if( lrcState.isRestoreInProgress() == false || lrcState.isRestoreInitiated() )
					veto( "Restore instruction for the previous holder of our handle" );

				lrcState.restoreState( notice.getState(), notice.getFederateHandle() );
				break;
			case FEDERATION_RESTORED:
			case FEDERATION_NOT_RESTORED:
				lrcState.setRestoreInProgress( null );
				break;
			default:
				break;
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
