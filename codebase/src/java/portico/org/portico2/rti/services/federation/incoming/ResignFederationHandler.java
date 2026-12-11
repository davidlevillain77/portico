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
package org.portico2.rti.services.federation.incoming;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JFederateNotExecutionMember;
import org.portico.lrc.compat.JFederateOwnsAttributes;
import org.portico.lrc.compat.JResignAction;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.federation.msg.ResignFederation;
import org.portico2.common.services.object.msg.DeleteObject;
import org.portico2.common.services.sync.msg.FederationSynchronized;
import org.portico2.common.services.time.data.TimeStatus;
import org.portico2.common.services.time.msg.TimeAdvanceGrant;
import org.portico2.rti.federation.Federate;
import org.portico2.rti.services.RTIMessageHandler;
import org.portico2.rti.services.object.data.RACInstance;
import org.portico2.rti.services.object.data.ROCInstance;
import org.portico2.rti.services.sync.data.SyncPoint;

public class ResignFederationHandler extends RTIMessageHandler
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
		ResignFederation request = context.getRequest( ResignFederation.class );
		String federateName = request.getFederateName();
		JResignAction action = request.getResignAction();
		if( action == null )
			action = JResignAction.NO_ACTION;
		
		logger.info( "ATTEMPT Resign federate [%s] from federation [%s] with action [%s]",
		             federateName, federationName(), action );
		
		// Check that the federate is joined
		Federate federate = federation.getFederate( federateName );
		if( federate == null )
		{
			logger.error( "FAILURE Federate [%s] is not part of federation [%s]", federateName, federationName() );
			throw new JFederateNotExecutionMember( "Federate [%s] not a member of federation [%s]",
			                                       federateName, federationName() );
		}

		int federateHandle = federate.getFederateHandle();
		
		// Check that the resign action is valid for the current state of the federation
		validateResignAction( action, federate );
		
		// Hand back or remove everything the federate was responsible for. This has to happen
		// while it is still a member, so that the notifications sent to the other federates
		// can still identify where they came from
		if( request.isFederateLost() )
			safely( "report lost federate", () -> momManager.federateLost(federateHandle,"Connection lost") );

		final JResignAction resignAction = action;
		safely( "clean up objects", () -> cleanupObjects(federateHandle,resignAction) );
		safely( "clean up interests", () -> cleanupInterests(federateHandle) );

		// Remove the federate
		federation.resignFederate( federate );
		context.success();
		logger.info( "SUCCESS Federate [%s] resigned from federation [%s] with action [%s]",
		             federateName, federationName(), action );

		// Do any house keeping necessary
		timeManager.resignedFederation( federateHandle );
		if( request.isFederateLost() == false ) // already taken care of when it is reported lost
			safely( "clean up MOM", () -> momManager.resignedFederation(federate) );
		
		// The federate may have been the one holding others back
		safely( "reassess sync points", () -> releaseSyncPoints(federateHandle) );
		safely( "reassess time advances", () -> releaseTimeAdvances() );
	}

	private void validateResignAction( JResignAction action, Federate federate ) throws JException
	{
		// if the resign action is NO_ACTION make sure we don't own any attributes
		if( action == JResignAction.NO_ACTION )
		{
			int federateHandle = federate.getFederateHandle();
			for( ROCInstance instance : repository.getAllInstances() )
			{
				Set<Integer> handles = new HashSet<Integer>();
				for( RACInstance attribute : instance.getAllAttributesOwnedBy(federateHandle) )
					handles.add( attribute.getHandle() );

				if( handles.isEmpty() )
					continue;
				
				throw new JFederateOwnsAttributes( "Can't resign, federate ["+federate.getFederateName()+
				                                   "] owns attributes "+handles+
				                                   " of object ["+instance.getName()+"]" );
			}
		}
	}

	/**
	 * Apply the resign action to the objects the federate has a stake in: delete the ones it
	 * holds the delete privilege for (telling everyone who discovered them) and/or release the
	 * attributes it owns. Whatever the action, the federate ends up owning nothing and is
	 * forgotten as a discoverer of every other object.
	 */
	private void cleanupObjects( int federateHandle, JResignAction action )
	{
		boolean delete = action == JResignAction.DELETE_OBJECTS ||
		                 action == JResignAction.DELETE_OBJECTS_AND_RELEASE_ATTRIBUTES;

		for( ROCInstance instance : new ArrayList<>(repository.getAllInstances()) )
		{
			if( delete && instance.isOwner(federateHandle) )
			{
				repository.deleteObject( instance.getHandle() );
				ownership.cancelAcquisition( instance.getHandle(), attributeHandles(instance) );
				momManager.objectRemoved( federateHandle, instance );

				Set<Integer> targets = new HashSet<>( instance.getDiscoverers() );
				targets.remove( federateHandle );
				if( targets.isEmpty() == false )
				{
					DeleteObject notice = new DeleteObject( instance.getHandle(), new byte[0] );
					notice.setSourceFederate( federateHandle );
					queueManycast( notice, targets );
				}
				
				if( logger.isDebugEnabled() )
					logger.debug( "Deleted object [%s] owned by resigning federate", instance.getName() );
				continue;
			}
			
			// the object survives; the federate can't own any part of it any longer
			for( RACInstance attribute : instance.getAllAttributesOwnedBy(federateHandle) )
				attribute.unown();

			instance.undiscover( federateHandle );
		}
	}

	private Set<Integer> attributeHandles( ROCInstance instance )
	{
		Set<Integer> handles = new HashSet<>();
		for( RACInstance attribute : instance.getAllAttributes() )
			handles.add( attribute.getHandle() );
		return handles;
	}

	/** Remove all the publications and subscriptions the federate has. */
	private void cleanupInterests( int federateHandle )
	{
		for( int handle : new ArrayList<>(interests.getAllSubscribedObjectClasses(federateHandle)) )
			safely( "unsubscribe object class", () -> interests.unsubscribeObjectClass(federateHandle,handle) );
		for( int handle : new ArrayList<>(interests.getAllPublishedObjectClasses(federateHandle)) )
			safely( "unpublish object class", () -> interests.unpublishObjectClass(federateHandle,handle) );
		for( int handle : new ArrayList<>(interests.getAllSubscribedInteractionClasses(federateHandle)) )
			safely( "unsubscribe interaction class", () -> interests.unsubscribeInteractionClass(federateHandle,handle) );
		for( int handle : new ArrayList<>(interests.getAllPublishedInteractionClasses(federateHandle)) )
			safely( "unpublish interaction class", () -> interests.unpublishInteractionClass(federateHandle,handle) );
	}

	/** Tell the federation about any sync point that only the departed federate was holding up. */
	private void releaseSyncPoints( int federateHandle )
	{
		if( federation.containsFederates() == false )
			return;

		for( SyncPoint point : syncManager.federateResigned(federateHandle) )
		{
			logger.info( "Federation has synchronized on point [%s] (after federate resigned)",
			             point.getLabel() );
			queueManycast( new FederationSynchronized(point), point.getFederates() );
		}
	}

	/** Grant any time advance that only the departed federate was holding back. */
	private void releaseTimeAdvances()
	{
		double federationLbts = timeManager.recalculateLBTS();
		for( Integer constrained : new ArrayList<>(timeManager.getConstrainedFederates()) )
		{
			TimeStatus status = timeManager.getTimeStatus( constrained );
			if( status == null || status.canAdvance(federationLbts) == false )
				continue;

			status.advanceFederate();
			queueUnicast( new TimeAdvanceGrant(status.getRequestedTime()), constrained );
		}
	}

	/**
	 * Runs one step of the clean up. A problem in one step must never prevent the federate
	 * from being removed or the other steps from running, so it is logged and we move on.
	 */
	private void safely( String step, Runnable task )
	{
		try
		{
			task.run();
		}
		catch( Exception e )
		{
			logger.warn( "Resign: could not "+step+": "+e.getMessage(), e );
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
