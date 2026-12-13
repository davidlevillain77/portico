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
package org.portico2.rti.services.ownership.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.portico.lrc.PorticoConstants;
import org.portico.lrc.compat.JAttributeAcquisitionWasNotRequested;
import org.portico.lrc.compat.JAttributeAlreadyBeingAcquired;
import org.portico.lrc.compat.JAttributeAlreadyBeingDivested;
import org.portico.lrc.compat.JAttributeAlreadyOwned;
import org.portico.lrc.compat.JAttributeDivestitureWasNotRequested;
import org.portico.lrc.compat.JAttributeNotDefined;
import org.portico.lrc.compat.JAttributeNotOwned;
import org.portico.lrc.compat.JAttributeNotPublished;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JFederateOwnsAttributes;
import org.portico.lrc.compat.JObjectNotKnown;
import org.portico.lrc.compat.JNoAcquisitionPending;
import org.portico.lrc.model.OCMetadata;
import org.portico.lrc.services.ownership.msg.AttributeDivest;
import org.portico.lrc.services.ownership.msg.AttributesUnavailable;
import org.portico.lrc.services.ownership.msg.CancelConfirmation;
import org.portico.lrc.services.ownership.msg.DivestConfirmation;
import org.portico.lrc.services.ownership.msg.OwnershipAcquired;
import org.portico.lrc.services.ownership.msg.QueryOwnershipResponse;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.services.ownership.msg.AttributeAcquire;
import org.portico2.rti.federation.Federation;
import org.portico2.rti.services.object.data.RACInstance;
import org.portico2.rti.services.object.data.ROCInstance;

/**
 * The ownership management services of a federation (IEEE 1516.1-2010, clause 7), as run by
 * the RTI. The RTI is the only authority on who owns an attribute: federates ask, and learn
 * the outcome through the notifications sent from here.
 * <p/>
 * Who owns an attribute is kept on the attribute itself ({@link RACInstance}). This class
 * holds what is in flight around it: whether its owner has offered it (a negotiated
 * divestiture) and which federates are waiting to acquire it.
 * <p/>
 * All methods must be called with the federation lock held, which is the case for anything
 * called while processing a control request.
 */
public class OwnershipService
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final byte[] NO_TAG = new byte[0];

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private final Federation federation;
	/** object handle -> attribute handle -> what is pending for that attribute */
	private final Map<Integer,Map<Integer,Pending>> pending;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public OwnershipService( Federation federation )
	{
		this.federation = federation;
		this.pending = new HashMap<>();
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------

	///////////////////////////////////////////////////////////////////////////////////////
	///  Divestiture  /////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * 7.2 Unconditional Attribute Ownership Divestiture. The federate stops owning the
	 * attributes at once. Each goes to a federate that was waiting for it, or becomes unowned
	 * and is offered to the federates that could take it.
	 */
	public void divestUnconditionally( int federate, int object, Set<Integer> attributes )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
		release( instance, attributes, federate, NO_TAG );
	}

	/**
	 * 7.3 Negotiated Attribute Ownership Divestiture. The federate keeps the attributes until
	 * another one wants them and it has confirmed the hand-over.
	 */
	public void divestNegotiated( int federate, int object, Set<Integer> attributes, byte[] tag )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state != null && state.divesting )
			{
				throw new JAttributeAlreadyBeingDivested( "Attribute "+name(instance,attribute)+
				                                          " is already being divested" );
			}
		}
		
		Set<Integer> wanted = new TreeSet<>();
		for( int attribute : attributes )
		{
			Pending state = get( object, attribute );
			state.divesting = true;
			state.divestTag = tag == null ? NO_TAG : tag;
			if( state.acquirers.isEmpty() == false )
			{
				state.confirmationRequested = true;
				wanted.add( attribute );
			}
		}
		
		// somebody is already waiting for some of them: the owner only has to confirm
		if( wanted.isEmpty() == false )
			unicast( new DivestConfirmation(object,wanted), federate );

		// offer them to everybody who could take them
		offer( instance, attributes, federate, tag );
	}

	/**
	 * 7.6 Confirm Divestiture. The owner hands over attributes it had offered, now that
	 * the RTI told it somebody wants them.
	 */
	public void confirmDivestiture( int federate, int object, Set<Integer> attributes, byte[] tag )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state == null || state.divesting == false )
			{
				throw new JAttributeDivestitureWasNotRequested( "Attribute "+name(instance,attribute)+
				                                                " is not being divested" );
			}
			
			if( state.acquirers.isEmpty() )
			{
				throw new JNoAcquisitionPending( "Nobody is acquiring attribute "+
				                                 name(instance,attribute) );
			}
		}
		
		release( instance, attributes, federate, tag == null ? NO_TAG : tag );
	}

	/**
	 * 7.12 Attribute Ownership Divestiture If Wanted. Hands over the attributes that somebody
	 * is waiting for and keeps the others.
	 * 
	 * @return The attributes the federate no longer owns
	 */
	public Set<Integer> divestIfWanted( int federate, int object, Set<Integer> attributes )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
		
		Set<Integer> wanted = new TreeSet<>();
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state != null && state.acquirers.isEmpty() == false )
				wanted.add( attribute );
		}
		
		release( instance, wanted, federate, NO_TAG );
		return wanted;
	}

	/**
	 * 7.13 Cancel Negotiated Attribute Ownership Divestiture.
	 */
	public void cancelDivest( int federate, int object, Set<Integer> attributes ) throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state == null || state.divesting == false )
			{
				throw new JAttributeDivestitureWasNotRequested( "Attribute "+name(instance,attribute)+
				                                                " is not being divested" );
			}
		}
		
		for( int attribute : attributes )
			stopDivesting( instance, attribute, federate );
		
		flush( object );
	}

	/**
	 * 7.11 (response) Attribute Ownership Release Denied. The owner will not let go. Those
	 * waiting stay waiting until they cancel; the owner is simply not asked again.
	 */
	public void releaseDenied( int federate, int object, Set<Integer> attributes ) throws JException
	{
		ROCInstance instance = getObject( object );
		checkOwned( instance, attributes, federate );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Acquisition  /////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * 7.8 Attribute Ownership Acquisition. Unowned attributes are given at once. For the
	 * others the owner is asked to release them and the federate waits.
	 */
	public void acquire( int federate, int object, Set<Integer> attributes, byte[] tag )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkCanAcquire( instance, attributes, federate );
		if( tag == null )
			tag = NO_TAG;

		Map<Integer,Set<Integer>> toRelease = new TreeMap<>();
		Map<Integer,Set<Integer>> toConfirm = new TreeMap<>();
		for( int attribute : attributes )
		{
			RACInstance ac = instance.getAttribute( attribute );
			if( ac.isOwnedByRti() )
			{
				refusals.computeIfAbsent(federate,k -> new TreeSet<>()).add( attribute );
				continue;
			}
			
			if( ac.isUnowned() )
			{
				grant( instance, attribute, federate, tag );
				continue;
			}
			
			Pending state = get( object, attribute );
			state.acquirers.put( federate, new Request(tag,false) );
			if( state.divesting )
			{
				if( state.confirmationRequested == false )
				{
					state.confirmationRequested = true;
					toConfirm.computeIfAbsent(ac.getOwner(),k -> new TreeSet<>()).add( attribute );
				}
			}
			else
			{
				toRelease.computeIfAbsent(ac.getOwner(),k -> new TreeSet<>()).add( attribute );
			}
		}
		
		for( Map.Entry<Integer,Set<Integer>> entry : toConfirm.entrySet() )
			unicast( new DivestConfirmation(object,entry.getValue()), entry.getKey() );
		for( Map.Entry<Integer,Set<Integer>> entry : toRelease.entrySet() )
			unicast( new AttributeAcquire(object,entry.getValue(),tag), entry.getKey() );

		flush( object );
	}

	/**
	 * 7.9 Attribute Ownership Acquisition If Available. Takes what is unowned or on offer;
	 * the federate is told which attributes it cannot have.
	 */
	public void acquireIfAvailable( int federate, int object, Set<Integer> attributes )
		throws JException
	{
		ROCInstance instance = getObject( object );
		checkCanAcquire( instance, attributes, federate );
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state != null && state.acquirers.containsKey(federate) )
			{
				throw new JAttributeAlreadyBeingAcquired( "Attribute "+name(instance,attribute)+
				                                          " is already being acquired" );
			}
		}
		
		Set<Integer> unavailable = new TreeSet<>();
		Map<Integer,Set<Integer>> toConfirm = new TreeMap<>();
		for( int attribute : attributes )
		{
			RACInstance ac = instance.getAttribute( attribute );
			if( ac.isUnowned() )
			{
				grant( instance, attribute, federate, NO_TAG );
				continue;
			}
			
			Pending state = peek( object, attribute );
			if( ac.isOwnedByRti() || state == null || state.divesting == false )
			{
				unavailable.add( attribute );
				continue;
			}
			
			state.acquirers.put( federate, new Request(NO_TAG,true) );
			if( state.confirmationRequested == false )
			{
				state.confirmationRequested = true;
				toConfirm.computeIfAbsent(ac.getOwner(),k -> new TreeSet<>()).add( attribute );
			}
		}
		
		for( Map.Entry<Integer,Set<Integer>> entry : toConfirm.entrySet() )
			unicast( new DivestConfirmation(object,entry.getValue()), entry.getKey() );
		if( unavailable.isEmpty() == false )
			unicast( new AttributesUnavailable(object,unavailable), federate );

		flush( object );
	}

	/**
	 * 7.14 Cancel Attribute Ownership Acquisition.
	 */
	public void cancelAcquire( int federate, int object, Set<Integer> attributes ) throws JException
	{
		ROCInstance instance = getObject( object );
		checkDefined( instance, attributes );
		for( int attribute : attributes )
		{
			if( instance.getAttribute(attribute).isOwnedBy(federate) )
			{
				throw new JAttributeAlreadyOwned( "Attribute "+name(instance,attribute)+
				                                  " is already owned by the federate" );
			}
			
			Pending state = peek( object, attribute );
			Request request = state == null ? null : state.acquirers.get( federate );
			if( request == null || request.ifAvailable )
			{
				throw new JAttributeAcquisitionWasNotRequested( "Attribute "+name(instance,attribute)+
				                                                " is not being acquired" );
			}
		}
		
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			state.acquirers.remove( federate );
			if( state.acquirers.isEmpty() )
				state.confirmationRequested = false;
		}

		unicast( new CancelConfirmation(object,new TreeSet<>(attributes)), federate );
		flush( object );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Queries  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * 7.16 Query Attribute Ownership. The answer is sent to the federate as a callback.
	 */
	public void query( int federate, int object, int attribute ) throws JException
	{
		ROCInstance instance = getObject( object );
		Set<Integer> single = new HashSet<>();
		single.add( attribute );
		checkDefined( instance, single );
		
		int owner = instance.getAttribute(attribute).getOwner();
		unicast( new QueryOwnershipResponse(object,attribute,owner), federate );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Federation Events  ///////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * A federate has left. It is no longer waiting for anything, and what it owned (other
	 * than the objects that were deleted with it) goes to those who were waiting, or becomes
	 * unowned and is offered around.
	 */
	public void federateResigned( int federate )
	{
		// it isn't waiting for anything any longer
		for( Map<Integer,Pending> attributes : pending.values() )
		{
			for( Pending state : attributes.values() )
			{
				state.acquirers.remove( federate );
				if( state.acquirers.isEmpty() )
					state.confirmationRequested = false;
			}
		}
		
		// pass on what it owned
		for( ROCInstance instance : new ArrayList<>(federation.getRepository().getAllInstances()) )
		{
			Set<Integer> owned = new TreeSet<>();
			for( RACInstance attribute : instance.getAllAttributesOwnedBy(federate) )
				owned.add( attribute.getHandle() );
			
			if( owned.isEmpty() == false )
				release( instance, owned, federate, NO_TAG );
		}
	}

	/** The object is gone: nothing can be pending for it any longer. */
	public void objectRemoved( int object )
	{
		pending.remove( object );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Transfer Machinery  //////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * The owner lets go of the attributes. Each goes to the federate that has waited longest
	 * for it; those nobody waits for become unowned and are offered to whoever could take them.
	 */
	private void release( ROCInstance instance, Set<Integer> attributes, int owner, byte[] tag )
	{
		int object = instance.getHandle();
		Set<Integer> orphans = new TreeSet<>();
		for( int attribute : attributes )
		{
			Pending state = peek( object, attribute );
			if( state != null )
			{
				state.divesting = false;
				state.confirmationRequested = false;
			}
			
			RACInstance ac = instance.getAttribute( attribute );
			if( state == null || state.acquirers.isEmpty() )
			{
				ac.unown();
				orphans.add( attribute );
			}
			else
			{
				Map.Entry<Integer,Request> next = state.acquirers.entrySet().iterator().next();
				byte[] given = tag.length > 0 ? tag : next.getValue().tag;
				grant( instance, attribute, next.getKey(), given );
			}
		}

		if( orphans.isEmpty() == false )
			offer( instance, orphans, owner, tag );
		
		flush( object );
	}

	/**
	 * Make the federate the owner of the attribute. The notification is batched and goes out
	 * with {@link #flush(int)}. Federates still waiting for the attribute now wait on the
	 * new owner, who is asked to release it.
	 */
	private void grant( ROCInstance instance, int attribute, int federate, byte[] tag )
	{
		int object = instance.getHandle();
		instance.getAttribute(attribute).setOwner( federate );
		grants.computeIfAbsent(federate,k -> new Grant(tag)).attributes.add( attribute );
		
		Pending state = peek( object, attribute );
		if( state == null )
			return;
		
		state.divesting = false;
		state.confirmationRequested = false;
		state.acquirers.remove( federate );

		// if-available requests don't outlive the moment the attribute was available
		Set<Integer> turnedDown = new TreeSet<>();
		Iterator<Map.Entry<Integer,Request>> iterator = state.acquirers.entrySet().iterator();
		while( iterator.hasNext() )
		{
			Map.Entry<Integer,Request> entry = iterator.next();
			if( entry.getValue().ifAvailable )
			{
				turnedDown.add( entry.getKey() );
				iterator.remove();
			}
		}
		for( int loser : turnedDown )
			refusals.computeIfAbsent(loser,k -> new TreeSet<>()).add( attribute );
		
		// the others now wait on the new owner
		for( Map.Entry<Integer,Request> entry : state.acquirers.entrySet() )
		{
			releaseRequests.computeIfAbsent(federate,k -> new LinkedHashMap<>())
			               .computeIfAbsent(entry.getKey(),k -> new Grant(entry.getValue().tag))
			               .attributes.add( attribute );
		}
	}

	/** The owner withdraws its offer of the attribute. */
	private void stopDivesting( ROCInstance instance, int attribute, int owner )
	{
		Pending state = peek( instance.getHandle(), attribute );
		if( state == null )
			return;
		
		state.divesting = false;
		state.confirmationRequested = false;

		Iterator<Map.Entry<Integer,Request>> iterator = state.acquirers.entrySet().iterator();
		while( iterator.hasNext() )
		{
			Map.Entry<Integer,Request> entry = iterator.next();
			if( entry.getValue().ifAvailable )
			{
				// it only wanted the attribute while it was on offer
				refusals.computeIfAbsent(entry.getKey(),k -> new TreeSet<>()).add( attribute );
				iterator.remove();
			}
			else
			{
				// it still wants it: ask the owner the regular way
				releaseRequests.computeIfAbsent(owner,k -> new LinkedHashMap<>())
				               .computeIfAbsent(entry.getKey(),k -> new Grant(entry.getValue().tag))
				               .attributes.add( attribute );
			}
		}
	}

	/**
	 * 7.4 Request Attribute Ownership Assumption. Tell every federate that could own the
	 * attributes (it publishes them and isn't the one letting go) that they can be had.
	 */
	private void offer( ROCInstance instance, Set<Integer> attributes, int owner, byte[] tag )
	{
		for( int candidate : new TreeSet<>(federation.getFederateHandles()) )
		{
			if( candidate == owner )
				continue;
			
			Set<Integer> offered = new TreeSet<>();
			for( int attribute : attributes )
			{
				if( instance.getAttribute(attribute).isOwnedBy(candidate) )
					continue;
				Pending state = peek( instance.getHandle(), attribute );
				if( state != null && state.acquirers.containsKey(candidate) )
					continue;
				if( publishes(candidate,instance,attribute) )
					offered.add( attribute );
			}

			if( offered.isEmpty() == false )
				unicast( new AttributeDivest(instance.getHandle(),offered,tag==null?NO_TAG:tag), candidate );
		}
	}

	// notifications gathered while an operation runs, so that a federate gets one callback
	// for the whole operation rather than one per attribute
	private final Map<Integer,Grant> grants = new LinkedHashMap<>();
	private final Map<Integer,Set<Integer>> refusals = new LinkedHashMap<>();
	private final Map<Integer,Map<Integer,Grant>> releaseRequests = new LinkedHashMap<>();
	
	/** Send the notifications gathered by the operation that just ran on the object. */
	private void flush( int object )
	{
		for( Map.Entry<Integer,Grant> entry : grants.entrySet() )
		{
			OwnershipAcquired notice = new OwnershipAcquired( object, entry.getValue().attributes, false );
			notice.setTag( entry.getValue().tag );
			unicast( notice, entry.getKey() );
		}
		grants.clear();

		for( Map.Entry<Integer,Set<Integer>> entry : refusals.entrySet() )
			unicast( new AttributesUnavailable(object,entry.getValue()), entry.getKey() );
		refusals.clear();
		
		for( Map.Entry<Integer,Map<Integer,Grant>> owner : releaseRequests.entrySet() )
		{
			for( Grant request : owner.getValue().values() )
				unicast( new AttributeAcquire(object,request.attributes,request.tag), owner.getKey() );
		}
		releaseRequests.clear();
		
		// forget the attributes nothing is pending for
		Map<Integer,Pending> attributes = pending.get( object );
		if( attributes != null )
		{
			attributes.values().removeIf( s -> s.divesting == false && s.acquirers.isEmpty() );
			if( attributes.isEmpty() )
				pending.remove( object );
		}
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Save and Restore  ////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** @return what a federation save has to keep of the transfers in flight */
	public Object saveState()
	{
		return this.pending;
	}

	/** Put back what {@link #saveState()} returned */
	@SuppressWarnings("unchecked")
	public void restoreState( Object state )
	{
		this.pending.clear();
		this.pending.putAll( (Map<Integer,Map<Integer,Pending>>)state );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Checks and Helpers  //////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private ROCInstance getObject( int object ) throws JObjectNotKnown
	{
		ROCInstance instance = federation.getRepository().getObject( object );
		if( instance == null )
		{
			pending.remove( object );
			throw new JObjectNotKnown( "Object instance ["+object+"] is not known" );
		}
		
		return instance;
	}

	private void checkDefined( ROCInstance instance, Set<Integer> attributes )
		throws JAttributeNotDefined
	{
		for( int attribute : attributes )
		{
			if( instance.getAttribute(attribute) == null )
			{
				throw new JAttributeNotDefined( "Attribute ["+attribute+"] is not defined for object ["+
				                                instance.getName()+"]" );
			}
		}
	}

	private void checkOwned( ROCInstance instance, Set<Integer> attributes, int federate )
		throws JAttributeNotDefined, JAttributeNotOwned
	{
		checkDefined( instance, attributes );
		for( int attribute : attributes )
		{
			if( instance.getAttribute(attribute).isOwnedBy(federate) == false )
			{
				throw new JAttributeNotOwned( "Attribute "+name(instance,attribute)+
				                              " is not owned by the federate" );
			}
		}
	}

	private void checkCanAcquire( ROCInstance instance, Set<Integer> attributes, int federate )
		throws JAttributeNotDefined, JFederateOwnsAttributes, JAttributeNotPublished
	{
		checkDefined( instance, attributes );
		for( int attribute : attributes )
		{
			if( instance.getAttribute(attribute).isOwnedBy(federate) )
			{
				throw new JFederateOwnsAttributes( "Attribute "+name(instance,attribute)+
				                                   " is already owned by the federate" );
			}
			
			if( publishes(federate,instance,attribute) == false )
			{
				throw new JAttributeNotPublished( "Attribute "+name(instance,attribute)+
				                                  " is not published by the federate" );
			}
		}
	}

	/**
	 * Does the federate publish the attribute for this object? It may publish it at the class
	 * the object was registered with or at any of its parents.
	 */
	private boolean publishes( int federate, ROCInstance instance, int attribute )
	{
		OCMetadata type = instance.getRegisteredType();
		while( type != null )
		{
			if( federation.getInterestManager().isAttributeClassPublished(federate,type.getHandle(),attribute) )
				return true;
			type = type.getParent();
		}
		
		return false;
	}

	private String name( ROCInstance instance, int attribute )
	{
		return "["+instance.getAttribute(attribute).getType().getName()+"] of object ["+instance.getName()+"]";
	}

	private Pending peek( int object, int attribute )
	{
		Map<Integer,Pending> attributes = pending.get( object );
		return attributes == null ? null : attributes.get( attribute );
	}

	private Pending get( int object, int attribute )
	{
		return pending.computeIfAbsent(object,k -> new HashMap<>())
		              .computeIfAbsent(attribute,k -> new Pending());
	}

	private void unicast( PorticoMessage message, int federate )
	{
		message.setSourceFederate( PorticoConstants.RTI_HANDLE );
		message.setTargetFederates( federate );
		federation.queueControlMessage( message );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------

	///////////////////////////////////////////////////////////////////////////////////////
	///  Private Types  ///////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** What is in flight for one attribute of one object */
	private static class Pending implements java.io.Serializable
	{
		private static final long serialVersionUID = 1L;
		/** The owner has offered the attribute (negotiated divestiture) */
		boolean divesting = false;
		byte[] divestTag = NO_TAG;
		/** The owner has been told that somebody wants what it offered */
		boolean confirmationRequested = false;
		/** The federates waiting for the attribute, longest wait first */
		final Map<Integer,Request> acquirers = new LinkedHashMap<>();
	}

	/** A federate's request for an attribute */
	private static class Request implements java.io.Serializable
	{
		private static final long serialVersionUID = 1L;
		final byte[] tag;
		final boolean ifAvailable;
		Request( byte[] tag, boolean ifAvailable )
		{
			this.tag = tag;
			this.ifAvailable = ifAvailable;
		}
	}

	/** A set of attributes with the tag to pass along with them */
	private static class Grant
	{
		final byte[] tag;
		final Set<Integer> attributes = new TreeSet<>();
		Grant( byte[] tag )
		{
			this.tag = tag;
		}
	}
}
