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
package org.portico.impl.hla1516e.handlers2;

import java.util.Map;

import org.portico.impl.hla1516e.types.HLA1516eHandle;
import org.portico.impl.hla1516e.types.time.DoubleTime;
import org.portico.lrc.compat.JConfigurationException;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice.Failure;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice.Status;

import hla.rti1516e.FederateHandleSaveStatusPair;
import hla.rti1516e.FederateRestoreStatus;
import hla.rti1516e.RestoreFailureReason;
import hla.rti1516e.RestoreStatus;
import hla.rti1516e.SaveFailureReason;
import hla.rti1516e.SaveStatus;
import hla.rti1516e.exceptions.FederateInternalError;

/**
 * Delivers the federation save and restore callbacks (IEEE 1516.1-2010, 4.17 to 4.32).
 */
public class SaveRestoreCallbackHandler extends LRC1516eCallbackHandler
{
	@Override
	public void configure( Map<String,Object> properties ) throws JConfigurationException
	{
		super.configure( properties );
	}

	@Override
	public void callback( MessageContext context ) throws FederateInternalError
	{
		SaveRestoreNotice notice = context.getRequest( SaveRestoreNotice.class, this );
		String label = notice.getLabel();
		if( logger.isTraceEnabled() )
			logger.trace( "CALLBACK save/restore "+notice.getKind()+" (label="+label+")" );

		switch( notice.getKind() )
		{
			case INITIATE_SAVE:
				if( notice.getTime() == null )
					fedamb().initiateFederateSave( label );
				else
					fedamb().initiateFederateSave( label, new DoubleTime(notice.getTime()) );
				break;
			case FEDERATION_SAVED:
				fedamb().federationSaved();
				break;
			case FEDERATION_NOT_SAVED:
				fedamb().federationNotSaved( saveFailure(notice.getFailure()) );
				break;
			case SAVE_STATUS:
			{
				Map<Integer,Status> status = notice.getStatus();
				FederateHandleSaveStatusPair[] response = new FederateHandleSaveStatusPair[status.size()];
				int i = 0;
				for( Map.Entry<Integer,Status> entry : status.entrySet() )
				{
					response[i++] = new FederateHandleSaveStatusPair( new HLA1516eHandle(entry.getKey()),
					                                                  saveStatus(entry.getValue()) );
				}
				fedamb().federationSaveStatusResponse( response );
				break;
			}
			case RESTORE_REQUEST_SUCCEEDED:
				fedamb().requestFederationRestoreSucceeded( label );
				break;
			case RESTORE_REQUEST_FAILED:
				fedamb().requestFederationRestoreFailed( label );
				break;
			case RESTORE_BEGUN:
				fedamb().federationRestoreBegun();
				break;
			case INITIATE_RESTORE:
				fedamb().initiateFederateRestore( label,
				                                  notice.getFederateName(),
				                                  new HLA1516eHandle(notice.getFederateHandle()) );
				break;
			case FEDERATION_RESTORED:
				fedamb().federationRestored();
				break;
			case FEDERATION_NOT_RESTORED:
				fedamb().federationNotRestored( restoreFailure(notice.getFailure()) );
				break;
			case RESTORE_STATUS:
			{
				Map<Integer,Status> status = notice.getStatus();
				FederateRestoreStatus[] response = new FederateRestoreStatus[status.size()];
				int i = 0;
				for( Map.Entry<Integer,Status> entry : status.entrySet() )
				{
					// the handles are those of the save from the moment the restore begins
					HLA1516eHandle handle = new HLA1516eHandle( entry.getKey() );
					response[i++] = new FederateRestoreStatus( handle, handle, restoreStatus(entry.getValue()) );
				}
				fedamb().federationRestoreStatusResponse( response );
				break;
			}
			default:
				break;
		}

		context.success();
	}

	private SaveFailureReason saveFailure( Failure failure )
	{
		if( failure == null )
			return SaveFailureReason.RTI_DETECTED_FAILURE_DURING_SAVE;

		switch( failure )
		{
			case FEDERATE_REPORTED_FAILURE: return SaveFailureReason.FEDERATE_REPORTED_FAILURE_DURING_SAVE;
			case FEDERATE_RESIGNED:         return SaveFailureReason.FEDERATE_RESIGNED_DURING_SAVE;
			case RTI_UNABLE:                return SaveFailureReason.RTI_UNABLE_TO_SAVE;
			case ABORTED:                   return SaveFailureReason.SAVE_ABORTED;
			case TIME_CANNOT_BE_HONORED:    return SaveFailureReason.SAVE_TIME_CANNOT_BE_HONORED;
			default:                        return SaveFailureReason.RTI_DETECTED_FAILURE_DURING_SAVE;
		}
	}

	private RestoreFailureReason restoreFailure( Failure failure )
	{
		if( failure == null )
			return RestoreFailureReason.RTI_DETECTED_FAILURE_DURING_RESTORE;

		switch( failure )
		{
			case FEDERATE_REPORTED_FAILURE: return RestoreFailureReason.FEDERATE_REPORTED_FAILURE_DURING_RESTORE;
			case FEDERATE_RESIGNED:         return RestoreFailureReason.FEDERATE_RESIGNED_DURING_RESTORE;
			case RTI_UNABLE:                return RestoreFailureReason.RTI_UNABLE_TO_RESTORE;
			case ABORTED:                   return RestoreFailureReason.RESTORE_ABORTED;
			default:                        return RestoreFailureReason.RTI_DETECTED_FAILURE_DURING_RESTORE;
		}
	}

	private SaveStatus saveStatus( Status status )
	{
		switch( status )
		{
			case INSTRUCTED:             return SaveStatus.FEDERATE_INSTRUCTED_TO_SAVE;
			case SAVING:                 return SaveStatus.FEDERATE_SAVING;
			case WAITING_FOR_FEDERATION: return SaveStatus.FEDERATE_WAITING_FOR_FEDERATION_TO_SAVE;
			default:                     return SaveStatus.NO_SAVE_IN_PROGRESS;
		}
	}

	private RestoreStatus restoreStatus( Status status )
	{
		switch( status )
		{
			case RESTORING:              return RestoreStatus.FEDERATE_RESTORING;
			case WAITING_FOR_FEDERATION: return RestoreStatus.FEDERATE_WAITING_FOR_FEDERATION_TO_RESTORE;
			default:                     return RestoreStatus.NO_RESTORE_IN_PROGRESS;
		}
	}
}
