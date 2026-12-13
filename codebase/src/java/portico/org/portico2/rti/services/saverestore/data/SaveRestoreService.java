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
package org.portico2.rti.services.saverestore.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.Logger;
import org.portico.lrc.PorticoConstants;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JFederateHasNotBegunSave;
import org.portico.lrc.compat.JFederationTimeAlreadyPassed;
import org.portico.lrc.compat.JRestoreInProgress;
import org.portico.lrc.compat.JRestoreNotInProgress;
import org.portico.lrc.compat.JRestoreNotRequested;
import org.portico.lrc.compat.JSaveInProgress;
import org.portico.lrc.compat.JSaveNotInProgress;
import org.portico.lrc.compat.JSaveNotInitiated;
import org.portico2.common.services.saverestore.data.StateStream;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice.Failure;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice.Kind;
import org.portico2.common.services.saverestore.msg.SaveRestoreNotice.Status;
import org.portico2.rti.federation.Federate;
import org.portico2.rti.federation.Federation;
import org.portico2.rti.services.time.data.TimeManager;

/**
 * Runs the federation save and restore of one federation (IEEE 1516.1-2010, 4.16 to 4.32).
 * <p/>
 * <b>Save.</b> A federate asks for a save, now or at a logical time. Every federate is told
 * to save itself, says when it has begun and when it is done. Once the last one is done the
 * RTI keeps, under the label of the save, its own state (object instances and who owns what,
 * publications and subscriptions, time management, synchronization points, regions,
 * ownership transfers in flight) and what each federate's LRC knew, which the LRC sends along
 * when it reports completion. Then everybody is told that the federation is saved.
 * <p/>
 * <b>Restore.</b> A federate asks for a save to be restored. That is accepted if the save
 * exists and the federates joined now can each take the place of one that was there for the
 * save: by name first, then by type. Each federate is told who it is from then on and gets
 * its LRC state back; the federates are renumbered with the handles of the save and the
 * RTI's own state is put back. The federates restore themselves and report; then everybody
 * is told that the federation is restored.
 * <p/>
 * The saves are kept in memory: they live as long as the federation.
 * <p/>
 * All methods are to be called with the federation locked, which is the case of anything
 * called while a request is processed.
 */
public class SaveRestoreService
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private enum Phase{ IDLE, SAVE_SCHEDULED, SAVING, RESTORING };

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private final Federation federation;
	private final Logger logger;
	private final Map<String,Save> saves;

	// what is going on now
	private Phase phase;
	private String label;
	private Double time;
	private boolean failed;
	private String lastSaveLabel;                 // the last save that succeeded
	private Double lastSaveTime;
	private final Map<Integer,Status> status;     // where each federate stands
	private final Map<Integer,byte[]> lrcStates;  // what the LRCs sent with their completion

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public SaveRestoreService( Federation federation )
	{
		this.federation = federation;
		this.logger = federation.getLogger();
		this.saves = new HashMap<>();
		this.status = new LinkedHashMap<>();
		this.lrcStates = new HashMap<>();
		reset();
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	///////////////////////////////////////////////////////////////////////////////////////
	///  Save  ////////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * @param time the logical time the save has to happen at, or null for a save right now
	 */
	public void requestSave( int federate, String label, Double time ) throws JException
	{
		checkNothingInProgress();
		
		this.label = label;
		this.time = time;
		if( time != null )
		{
			TimeManager timeManager = federation.getTimeManager();
			if( time <= timeManager.getCurrentTime(federate) )
			{
				reset();
				throw new JFederationTimeAlreadyPassed( "Save requested for time "+time+
				                                        ", which has already passed" );
			}

			this.phase = Phase.SAVE_SCHEDULED;
			logger.info( "SAVE [%s] scheduled for time %f", label, time );
			timeAdvanced();
		}
		else
		{
			initiateSave();
		}
	}

	/**
	 * To be called whenever federates have been granted time advances: a save that was asked
	 * for a logical time starts once every time-regulating federate has got to that time.
	 * With no time-regulating federate there is nothing to wait for.
	 */
	public void timeAdvanced()
	{
		if( phase != Phase.SAVE_SCHEDULED )
			return;

		TimeManager timeManager = federation.getTimeManager();
		for( int federate : timeManager.getRegulatingFederates() )
		{
			if( timeManager.getCurrentTime(federate) < time )
				return;
		}
		
		initiateSave();
	}

	private void initiateSave()
	{
		this.phase = Phase.SAVING;
		momStateChanged();
		this.failed = false;
		this.status.clear();
		this.lrcStates.clear();
		for( int federate : sorted(federation.getFederateHandles()) )
		{
			status.put( federate, Status.INSTRUCTED );
			SaveRestoreNotice notice = new SaveRestoreNotice( Kind.INITIATE_SAVE, label );
			notice.setTime( time );
			send( notice, federate );
		}

		logger.info( "SAVE [%s] initiated: federates=%s", label, status.keySet() );
	}

	public void saveBegun( int federate ) throws JException
	{
		if( phase != Phase.SAVING || status.get(federate) != Status.INSTRUCTED )
			throw new JSaveNotInitiated( "The federate has not been told to save, or has begun already" );
		
		status.put( federate, Status.SAVING );
	}

	/**
	 * @param successful false if the federate could not save itself
	 * @param lrcState   what the federate's LRC will need to get back on a restore
	 */
	public void saveComplete( int federate, boolean successful, byte[] lrcState ) throws JException
	{
		if( phase != Phase.SAVING || status.get(federate) != Status.SAVING )
			throw new JFederateHasNotBegunSave( "The federate has not begun to save" );
		
		status.put( federate, Status.WAITING_FOR_FEDERATION );
		lrcStates.put( federate, lrcState );
		if( successful == false )
			this.failed = true;
		
		if( allAre(Status.WAITING_FOR_FEDERATION) )
			finishSave();
	}

	private void finishSave()
	{
		if( failed )
		{
			endSave( Failure.FEDERATE_REPORTED_FAILURE );
			return;
		}
		
		try
		{
			Save save = new Save();
			for( int handle : status.keySet() )
			{
				Federate federate = federation.getFederate( handle );
				save.federates.add( new SavedFederate(federate.getFederateName(),
				                                      federate.getFederateType(),
				                                      handle,
				                                      lrcStates.get(handle)) );
			}

			save.rtiState = StateStream.write( federation.getRegionStore().saveState(),
			                                   federation.getRepository().saveState(),
			                                   federation.getInterestManager().saveState(),
			                                   federation.getTimeManager().saveState(),
			                                   federation.getSyncPointManager().saveState(),
			                                   federation.getOwnershipService().saveState() );
			saves.put( label, save );
			this.lastSaveLabel = label;
			this.lastSaveTime = time;
			logger.info( "SAVE [%s] complete: %d federates, %d bytes of RTI state",
			             label, save.federates.size(), save.rtiState.length );
			endSave( null );
		}
		catch( Exception e )
		{
			logger.error( "SAVE ["+label+"] failed: the RTI could not save its state", e );
			endSave( Failure.RTI_UNABLE );
		}
	}

	/** Tell everybody how the save ended, and forget about it */
	private void endSave( Failure failure )
	{
		for( int federate : status.keySet() )
		{
			if( federation.containsFederate(federate) == false )
				continue;

			SaveRestoreNotice notice =
			    new SaveRestoreNotice( failure == null ? Kind.FEDERATION_SAVED : Kind.FEDERATION_NOT_SAVED, label );
			notice.setFailure( failure );
			send( notice, federate );
		}

		if( failure != null )
			logger.info( "SAVE [%s] did not complete: %s", label, failure );

		reset();
	}

	public void abortSave( int federate ) throws JException
	{
		if( phase != Phase.SAVING && phase != Phase.SAVE_SCHEDULED )
			throw new JSaveNotInProgress( "There is no federation save to abort" );
		
		endSave( Failure.ABORTED );
	}

	public void querySave( int federate )
	{
		SaveRestoreNotice notice = new SaveRestoreNotice( Kind.SAVE_STATUS, label );
		notice.setStatus( statusOfEverybody(phase == Phase.SAVING) );
		send( notice, federate );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Restore  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	public void requestRestore( int requester, String label ) throws JException
	{
		checkNothingInProgress();

		// can it be done? a refusal is not an error of the call: it comes as a callback
		Save save = saves.get( label );
		Map<Integer,SavedFederate> roles = save == null ? null : assignRoles( save );
		Object[] rtiState = null;
		if( roles != null )
		{
			try
			{
				rtiState = StateStream.read( federation.getFOM(), save.rtiState );
			}
			catch( Exception e )
			{
				logger.error( "RESTORE ["+label+"] refused: the saved state can't be read", e );
			}
		}

		if( rtiState == null )
		{
			logger.info( "RESTORE [%s] refused: %s", label,
			             save == null ? "no such save" :
			             roles == null ? "the joined federates are not those of the save" : "unreadable" );
			send( new SaveRestoreNotice(Kind.RESTORE_REQUEST_FAILED,label), requester );
			return;
		}

		//
		// tell the federates, under the handles they have now
		//
		this.phase = Phase.RESTORING;
		momStateChanged();
		this.label = label;
		this.failed = false;
		this.status.clear();
		send( new SaveRestoreNotice(Kind.RESTORE_REQUEST_SUCCEEDED,label), requester );
		for( int federate : roles.keySet() )
			send( new SaveRestoreNotice(Kind.RESTORE_BEGUN,label), federate );

		Map<Integer,Integer> newHandles = new HashMap<>();
		for( Map.Entry<Integer,SavedFederate> role : roles.entrySet() )
		{
			SavedFederate saved = role.getValue();
			SaveRestoreNotice notice = new SaveRestoreNotice( Kind.INITIATE_RESTORE, label );
			notice.setRestoredFederate( saved.name, saved.handle, saved.lrcState );
			send( notice, role.getKey() );
			newHandles.put( role.getKey(), saved.handle );
			status.put( saved.handle, Status.RESTORING );
		}

		//
		// become the federation of the save again
		//
		// the management objects describe the federates under their handles: those of the
		// federates that change handle have to go and come back
		List<Federate> renumbered = new ArrayList<>();
		for( Map.Entry<Integer,Integer> entry : newHandles.entrySet() )
		{
			if( entry.getKey().equals(entry.getValue()) == false )
				renumbered.add( federation.getFederate(entry.getKey()) );
		}

		for( Federate federate : renumbered )
			safely( "remove the MOM object of a federate", () -> federation.getMomManager().resignedFederation(federate) );

		federation.renumberFederates( newHandles );
		federation.getRegionStore().restoreState( rtiState[0] );
		federation.getRepository().restoreState( (Object[])rtiState[1] );
		federation.getInterestManager().restoreState( (Object[])rtiState[2] );
		federation.getTimeManager().restoreState( (Object[])rtiState[3] );
		federation.getSyncPointManager().restoreState( rtiState[4] );
		federation.getOwnershipService().restoreState( rtiState[5] );

		for( Federate federate : renumbered )
			safely( "create the MOM object of a federate", () -> federation.getMomManager().joinedFederation(federate) );

		logger.info( "RESTORE [%s] initiated: federates (old handle=new handle) %s", label, newHandles );
	}

	/**
	 * Find, for each federate of the save, a federate joined now to take its place: one of the
	 * same name if there is one, otherwise one of the same type.
	 * 
	 * @return the saved federate each joined federate becomes, by current federate handle, or
	 *         null if the federates joined now are not those of the save
	 */
	private Map<Integer,SavedFederate> assignRoles( Save save )
	{
		List<Federate> free = new ArrayList<>();
		for( int handle : sorted(federation.getFederateHandles()) )
			free.add( federation.getFederate(handle) );

		if( free.size() != save.federates.size() )
			return null;
		
		Map<Integer,SavedFederate> roles = new LinkedHashMap<>();
		List<SavedFederate> unassigned = new ArrayList<>();
		for( SavedFederate saved : save.federates )
		{
			Federate match = null;
			for( Federate candidate : free )
			{
				if( candidate.getFederateName().equalsIgnoreCase(saved.name) )
					match = candidate;
			}
			
			if( match == null )
			{
				unassigned.add( saved );
			}
			else
			{
				free.remove( match );
				roles.put( match.getFederateHandle(), saved );
			}
		}
		
		for( SavedFederate saved : unassigned )
		{
			Federate match = null;
			for( Federate candidate : free )
			{
				if( match == null && sameType(candidate.getFederateType(),saved.type) )
					match = candidate;
			}
			
			if( match == null )
				return null;
			
			free.remove( match );
			roles.put( match.getFederateHandle(), saved );
		}
		
		return roles;
	}

	private boolean sameType( String a, String b )
	{
		return a == null ? b == null : a.equals( b );
	}

	public void restoreComplete( int federate, boolean successful ) throws JException
	{
		if( phase != Phase.RESTORING || status.get(federate) != Status.RESTORING )
			throw new JRestoreNotRequested( "The federate has not been told to restore, or is done already" );
		
		status.put( federate, Status.WAITING_FOR_FEDERATION );
		if( successful == false )
			this.failed = true;
		
		if( allAre(Status.WAITING_FOR_FEDERATION) )
			endRestore( failed ? Failure.FEDERATE_REPORTED_FAILURE : null );
	}

	/** Tell everybody how the restore ended, and forget about it */
	private void endRestore( Failure failure )
	{
		for( int federate : status.keySet() )
		{
			if( federation.containsFederate(federate) == false )
				continue;

			SaveRestoreNotice notice =
			    new SaveRestoreNotice( failure == null ? Kind.FEDERATION_RESTORED : Kind.FEDERATION_NOT_RESTORED, label );
			notice.setFailure( failure );
			send( notice, federate );
		}

		logger.info( "RESTORE [%s] %s", label, failure == null ? "complete" : "did not complete: "+failure );
		reset();
		
		// the federation is where it was at the save: somebody may be able to move
		if( failure == null )
			federation.issueTimeAdvances();
	}

	public void abortRestore( int federate ) throws JException
	{
		if( phase != Phase.RESTORING )
			throw new JRestoreNotInProgress( "There is no federation restore to abort" );
		
		endRestore( Failure.ABORTED );
	}

	public void queryRestore( int federate )
	{
		SaveRestoreNotice notice = new SaveRestoreNotice( Kind.RESTORE_STATUS, label );
		notice.setStatus( statusOfEverybody(phase == Phase.RESTORING) );
		send( notice, federate );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Federation events  ///////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * To be called once a federate has left the federation. A save or a restore that was
	 * waiting for it can't complete any more.
	 */
	public void federateResigned( int federate )
	{
		if( phase == Phase.SAVING && status.containsKey(federate) )
			endSave( Failure.FEDERATE_RESIGNED );
		else if( phase == Phase.RESTORING && status.containsKey(federate) )
			endRestore( Failure.FEDERATE_RESIGNED );
		else if( phase == Phase.SAVE_SCHEDULED )
			timeAdvanced();
	}

	public boolean isSaveInProgress()
	{
		return phase == Phase.SAVING;
	}

	public boolean isRestoreInProgress()
	{
		return phase == Phase.RESTORING;
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Helpers  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private void reset()
	{
		this.phase = Phase.IDLE;
		this.label = null;
		this.time = null;
		this.failed = false;
		this.status.clear();
		this.lrcStates.clear();
		momStateChanged();
	}

	/** The federates are saving, restoring or back to normal: their MOM objects say so */
	private void momStateChanged()
	{
		if( federation.getMomManager() == null )
			return;

		for( int federate : federation.getFederateHandles() )
			federation.getMomManager().federateAttributesChanged( federate, "HLAfederateState" );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  What the MOM reports  ////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** @return the HLAfederateState of the federates: 1 active, 3 saving, 5 restoring */
	public int getMomFederateState()
	{
		if( phase == Phase.SAVING )
			return 3;
		else if( phase == Phase.RESTORING )
			return 5;
		else
			return 1;
	}

	/** @return the label of the last successful save, or an empty string */
	public String getLastSaveName()
	{
		return lastSaveLabel == null ? "" : lastSaveLabel;
	}

	/** @return the logical time of the last successful save, 0 if it had none */
	public double getLastSaveTime()
	{
		return lastSaveTime == null ? 0.0 : lastSaveTime;
	}

	/** @return the label of the save that is scheduled for a later logical time, or an empty string */
	public String getNextSaveName()
	{
		return phase == Phase.SAVE_SCHEDULED && label != null ? label : "";
	}

	public double getNextSaveTime()
	{
		return phase == Phase.SAVE_SCHEDULED && time != null ? time : 0.0;
	}

	private void checkNothingInProgress() throws JException
	{
		if( phase == Phase.SAVING || phase == Phase.SAVE_SCHEDULED )
			throw new JSaveInProgress( "Federation save in progress: label="+label );
		if( phase == Phase.RESTORING )
			throw new JRestoreInProgress( "Federation restore in progress: label="+label );
	}

	private boolean allAre( Status expected )
	{
		for( Status current : status.values() )
		{
			if( current != expected )
				return false;
		}
		
		return true;
	}

	private Map<Integer,Status> statusOfEverybody( boolean inProgress )
	{
		Map<Integer,Status> answer = new LinkedHashMap<>();
		for( int federate : sorted(federation.getFederateHandles()) )
		{
			Status current = inProgress ? status.get( federate ) : null;
			answer.put( federate, current == null ? Status.NONE : current );
		}

		return answer;
	}

	private List<Integer> sorted( java.util.Collection<Integer> handles )
	{
		List<Integer> list = new ArrayList<>( handles );
		java.util.Collections.sort( list );
		return list;
	}

	private void send( SaveRestoreNotice notice, int federate )
	{
		notice.setSourceFederate( PorticoConstants.RTI_HANDLE );
		notice.setTargetFederates( federate );
		federation.queueControlMessage( notice );
	}

	private void safely( String what, Runnable action )
	{
		try
		{
			action.run();
		}
		catch( Exception e )
		{
			logger.warn( "Could not "+what+" during a restore: "+e.getMessage(), e );
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                      INNER CLASSES
	//----------------------------------------------------------
	/** What is kept of one federation save */
	private static class Save
	{
		byte[] rtiState;
		final List<SavedFederate> federates = new ArrayList<>();
	}

	/** A federate that took part in a save */
	private static class SavedFederate
	{
		final String name;
		final String type;
		final int handle;
		final byte[] lrcState;
		
		SavedFederate( String name, String type, int handle, byte[] lrcState )
		{
			this.name = name;
			this.type = type;
			this.handle = handle;
			this.lrcState = lrcState;
		}
	}
}
