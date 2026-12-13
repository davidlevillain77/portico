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
package org.portico2.lrc.services.ddm.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.portico.lrc.compat.JInvalidRegionContext;
import org.portico.lrc.compat.JRegionInUse;
import org.portico.lrc.compat.JRegionNotKnown;
import org.portico2.common.services.ddm.data.RegionSnapshots;

/**
 * The data distribution management state of one federate, as IEEE 1516-2010 defines it
 * (clause 9): the regions the federate has created, the regions its attribute updates go
 * out with, and the regions its subscriptions are limited to.
 * <p/>
 * A region is a set of dimensions with a range on each. It belongs to the federate that
 * created it and nobody else ever names it, so it lives here, in the LRC. What the others
 * need is carried by the messages themselves: an update or an interaction sent with regions
 * goes out with the ranges of those regions, and the LRC of each receiver compares them with
 * the regions of its own subscription, if that subscription was made with regions. Something
 * sent without region, or received through a subscription made without region, is not
 * filtered at all: no region means the whole space.
 * <p/>
 * Ranges set on a region take effect when the region is committed.
 */
public class DdmManager
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private int lastRegionHandle;
	private Map<Integer,Region> regions;
	// object handle -> attribute handle -> regions the attribute is updated with
	private Map<Integer,Map<Integer,Set<Integer>>> updateRegions;
	// object class handle -> attribute handle -> regions the subscription is limited to
	private Map<Integer,Map<Integer,Set<Integer>>> attributeSubscriptions;
	// interaction class handle -> regions the subscription is limited to
	private Map<Integer,Set<Integer>> interactionSubscriptions;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public DdmManager()
	{
		this.lastRegionHandle = 0;
		this.regions = new HashMap<>();
		this.updateRegions = new HashMap<>();
		this.attributeSubscriptions = new HashMap<>();
		this.interactionSubscriptions = new HashMap<>();
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	///////////////////////////////////////////////////////////////////////////////////////
	///  Regions  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * Create a region. Until told otherwise it spans each of its dimensions entirely.
	 * 
	 * @param dimensions the upper bound of each dimension of the region, by dimension handle
	 * @return the handle of the region
	 */
	public synchronized int createRegion( Map<Integer,Long> dimensions )
	{
		Region region = new Region();
		for( Map.Entry<Integer,Long> dimension : dimensions.entrySet() )
		{
			region.working.put( dimension.getKey(), new long[]{0,dimension.getValue()} );
			region.committed.put( dimension.getKey(), new long[]{0,dimension.getValue()} );
		}

		int handle = ++lastRegionHandle;
		regions.put( handle, region );
		return handle;
	}

	/** Make sure the region exists (it can only be one of ours) */
	public synchronized void checkRegion( int region ) throws JRegionNotKnown
	{
		getRegion( region );
	}

	private Region getRegion( int handle ) throws JRegionNotKnown
	{
		Region region = regions.get( handle );
		if( region == null )
			throw new JRegionNotKnown( "No region with handle ["+handle+"] has been created by this federate" );
		
		return region;
	}

	public synchronized Set<Integer> getDimensions( int region ) throws JRegionNotKnown
	{
		return new HashSet<>( getRegion(region).working.keySet() );
	}

	/** @return the bounds last set for the dimension (lower, upper), or null if the region doesn't have it */
	public synchronized long[] getRange( int region, int dimension ) throws JRegionNotKnown
	{
		long[] range = getRegion(region).working.get( dimension );
		return range == null ? null : range.clone();
	}

	/**
	 * Set the bounds of a dimension. Nothing changes for what is sent or received until the
	 * region is committed.
	 * 
	 * @return false if the region doesn't have that dimension
	 */
	public synchronized boolean setRange( int region, int dimension, long lower, long upper )
		throws JRegionNotKnown
	{
		Region theRegion = getRegion( region );
		if( theRegion.working.containsKey(dimension) == false )
			return false;
		
		theRegion.working.put( dimension, new long[]{lower,upper} );
		return true;
	}

	/** The bounds set since the last commit take effect */
	public synchronized void commit( Set<Integer> handles ) throws JRegionNotKnown
	{
		for( int handle : handles )
			getRegion( handle );
		
		for( int handle : handles )
		{
			Region region = regions.get( handle );
			region.committed = copy( region.working );
		}
	}

	public synchronized void deleteRegion( int handle ) throws JRegionNotKnown, JRegionInUse
	{
		getRegion( handle );
		if( isUsed(handle,updateRegions.values()) || isUsed(handle,attributeSubscriptions.values()) )
			throw new JRegionInUse( "Region ["+handle+"] is in use for attribute updates or subscriptions" );
		
		for( Set<Integer> used : interactionSubscriptions.values() )
		{
			if( used.contains(handle) )
				throw new JRegionInUse( "Region ["+handle+"] is in use for an interaction subscription" );
		}
		
		regions.remove( handle );
	}

	private boolean isUsed( int region, java.util.Collection<Map<Integer,Set<Integer>>> uses )
	{
		for( Map<Integer,Set<Integer>> byAttribute : uses )
		{
			for( Set<Integer> used : byAttribute.values() )
			{
				if( used.contains(region) )
					return true;
			}
		}
		
		return false;
	}

	/**
	 * Check that the regions can be used with something that is available in the given
	 * dimensions only: none of them may have a dimension outside of those.
	 */
	public synchronized void checkContext( Set<Integer> regionHandles, Set<Integer> availableDimensions, String what )
		throws JRegionNotKnown, JInvalidRegionContext
	{
		for( int handle : regionHandles )
		{
			for( int dimension : getRegion(handle).working.keySet() )
			{
				if( availableDimensions.contains(dimension) == false )
				{
					throw new JInvalidRegionContext( "Region ["+handle+"] has dimension ["+dimension+
					                                 "], which is not available for "+what );
				}
			}
		}
	}

	/** @return the regions as they are sent: their committed ranges. Null for no region. */
	public synchronized ArrayList<HashMap<Integer,long[]>> snapshot( Set<Integer> regionHandles )
	{
		if( regionHandles == null || regionHandles.isEmpty() )
			return null;
		
		ArrayList<HashMap<Integer,long[]>> snapshot = new ArrayList<>();
		for( int handle : regionHandles )
		{
			Region region = regions.get( handle );
			if( region != null )
				snapshot.add( copy(region.committed) );
		}
		
		return snapshot.isEmpty() ? null : snapshot;
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Attribute updates  ///////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** From now on, updates of these attributes of the object go out with these regions too */
	public synchronized void associateForUpdates( int object, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		add( updateRegions, object, attributes, regionHandles );
	}

	public synchronized void unassociateForUpdates( int object, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		remove( updateRegions, object, attributes, regionHandles );
	}

	/** The object is gone, or not ours to care about any more */
	public synchronized void objectRemoved( int object )
	{
		updateRegions.remove( object );
	}

	/**
	 * @return what an update of these attributes has to carry: for each attribute that is
	 *         updated with regions, those regions. Null if none of them is.
	 */
	public synchronized HashMap<Integer,ArrayList<HashMap<Integer,long[]>>> regionsForUpdate( int object,
	                                                                                           Set<Integer> attributes )
	{
		Map<Integer,Set<Integer>> byAttribute = updateRegions.get( object );
		if( byAttribute == null )
			return null;
		
		HashMap<Integer,ArrayList<HashMap<Integer,long[]>>> result = null;
		for( int attribute : attributes )
		{
			ArrayList<HashMap<Integer,long[]>> snapshot = snapshot( byAttribute.get(attribute) );
			if( snapshot == null )
				continue;

			if( result == null )
				result = new HashMap<>();
			result.put( attribute, snapshot );
		}
		
		return result;
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Subscriptions  ///////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** The subscription to these attributes of the class is (also) for these regions */
	public synchronized void subscribeAttributes( int objectClass, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		add( attributeSubscriptions, objectClass, attributes, regionHandles );
	}

	/**
	 * The subscription to these attributes of the class is no longer for these regions.
	 * 
	 * @return the attributes that are left without any region: they are no longer subscribed
	 */
	public synchronized Set<Integer> unsubscribeAttributes( int objectClass, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		Set<Integer> before = limitedAttributes( objectClass );
		remove( attributeSubscriptions, objectClass, attributes, regionHandles );
		before.removeAll( limitedAttributes(objectClass) );
		return before;
	}

	/**
	 * The attributes have been subscribed to without region, or unsubscribed: no region
	 * limits what is received for them any more.
	 * 
	 * @param attributes the attributes, or null for all those of the class
	 */
	public synchronized void attributesUnlimited( int objectClass, Set<Integer> attributes )
	{
		Map<Integer,Set<Integer>> byAttribute = attributeSubscriptions.get( objectClass );
		if( byAttribute == null )
			return;
		
		if( attributes == null )
			byAttribute.clear();
		else
			byAttribute.keySet().removeAll( attributes );

		if( byAttribute.isEmpty() )
			attributeSubscriptions.remove( objectClass );
	}

	/** @return the attributes of the class whose subscription is limited to regions */
	public synchronized Set<Integer> limitedAttributes( int objectClass )
	{
		Map<Integer,Set<Integer>> byAttribute = attributeSubscriptions.get( objectClass );
		return byAttribute == null ? new HashSet<Integer>() : new HashSet<Integer>( byAttribute.keySet() );
	}

	/** @return the subscription limits of the class, to be given back to {@link #setAttributeLimits} */
	public synchronized Map<Integer,Set<Integer>> getAttributeLimits( int objectClass )
	{
		Map<Integer,Set<Integer>> copy = new HashMap<>();
		Map<Integer,Set<Integer>> byAttribute = attributeSubscriptions.get( objectClass );
		if( byAttribute != null )
		{
			for( Map.Entry<Integer,Set<Integer>> entry : byAttribute.entrySet() )
				copy.put( entry.getKey(), new HashSet<Integer>(entry.getValue()) );
		}
		
		return copy;
	}

	public synchronized void setAttributeLimits( int objectClass, Map<Integer,Set<Integer>> limits )
	{
		if( limits.isEmpty() )
			attributeSubscriptions.remove( objectClass );
		else
			attributeSubscriptions.put( objectClass, limits );
	}

	/**
	 * Does an update of the attribute get through the subscription to the class?
	 * 
	 * @param objectClass the class the object was discovered as
	 * @param sentWith    the regions the attribute was updated with, null for none
	 */
	public synchronized boolean isAttributeInScope( int objectClass, int attribute, List<HashMap<Integer,long[]>> sentWith )
	{
		Map<Integer,Set<Integer>> byAttribute = attributeSubscriptions.get( objectClass );
		Set<Integer> limits = byAttribute == null ? null : byAttribute.get( attribute );
		if( limits == null || limits.isEmpty() || sentWith == null )
			return true;
		
		return RegionSnapshots.overlap( snapshot(limits), sentWith );
	}

	/** The subscription to the interaction class is (also) for these regions */
	public synchronized void subscribeInteraction( int interactionClass, Set<Integer> regionHandles )
	{
		interactionSubscriptions.computeIfAbsent( interactionClass, key -> new HashSet<>() ).addAll( regionHandles );
	}

	/**
	 * The subscription to the interaction class is no longer for these regions.
	 * 
	 * @return true if no region is left: the class is no longer subscribed
	 */
	public synchronized boolean unsubscribeInteraction( int interactionClass, Set<Integer> regionHandles )
	{
		Set<Integer> limits = interactionSubscriptions.get( interactionClass );
		if( limits == null )
			return false;
		
		limits.removeAll( regionHandles );
		if( limits.isEmpty() )
		{
			interactionSubscriptions.remove( interactionClass );
			return true;
		}
		
		return false;
	}

	/** @return true if the subscription to the interaction class is limited to regions */
	public synchronized boolean isInteractionLimited( int interactionClass )
	{
		return interactionSubscriptions.containsKey( interactionClass );
	}

	/** The class has been subscribed to without region, or unsubscribed */
	public synchronized void interactionUnlimited( int interactionClass )
	{
		interactionSubscriptions.remove( interactionClass );
	}

	/**
	 * Does an interaction get through the subscription to the class?
	 * 
	 * @param interactionClass the class the federate is subscribed to
	 * @param sentWith         the regions the interaction was sent with, null for none
	 */
	public synchronized boolean isInteractionInScope( int interactionClass, List<HashMap<Integer,long[]>> sentWith )
	{
		Set<Integer> limits = interactionSubscriptions.get( interactionClass );
		if( limits == null || limits.isEmpty() || sentWith == null )
			return true;
		
		return RegionSnapshots.overlap( snapshot(limits), sentWith );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Save and Restore  ////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/** @return what a federation save has to keep of the regions and their uses */
	public synchronized Object[] saveState()
	{
		return new Object[]{ lastRegionHandle, regions, updateRegions, attributeSubscriptions, interactionSubscriptions };
	}

	/** Put back what {@link #saveState()} returned */
	@SuppressWarnings("unchecked")
	public synchronized void restoreState( Object[] state )
	{
		// never hand out again a handle that has been used since the save
		this.lastRegionHandle = Math.max( lastRegionHandle, (Integer)state[0] );
		this.regions = (Map<Integer,Region>)state[1];
		this.updateRegions = (Map<Integer,Map<Integer,Set<Integer>>>)state[2];
		this.attributeSubscriptions = (Map<Integer,Map<Integer,Set<Integer>>>)state[3];
		this.interactionSubscriptions = (Map<Integer,Set<Integer>>)state[4];
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Helpers  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private void add( Map<Integer,Map<Integer,Set<Integer>>> uses, int key, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		Map<Integer,Set<Integer>> byAttribute = uses.computeIfAbsent( key, k -> new HashMap<>() );
		for( int attribute : attributes )
			byAttribute.computeIfAbsent( attribute, k -> new HashSet<>() ).addAll( regionHandles );
	}

	private void remove( Map<Integer,Map<Integer,Set<Integer>>> uses, int key, Set<Integer> attributes, Set<Integer> regionHandles )
	{
		Map<Integer,Set<Integer>> byAttribute = uses.get( key );
		if( byAttribute == null )
			return;
		
		for( int attribute : attributes )
		{
			Set<Integer> used = byAttribute.get( attribute );
			if( used == null )
				continue;

			used.removeAll( regionHandles );
			if( used.isEmpty() )
				byAttribute.remove( attribute );
		}
		
		if( byAttribute.isEmpty() )
			uses.remove( key );
	}

	private HashMap<Integer,long[]> copy( Map<Integer,long[]> ranges )
	{
		HashMap<Integer,long[]> copy = new HashMap<>();
		for( Map.Entry<Integer,long[]> range : ranges.entrySet() )
			copy.put( range.getKey(), range.getValue().clone() );
		return copy;
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                      INNER CLASSES
	//----------------------------------------------------------
	/** A region: for each of its dimensions, the lower bound and the upper bound (excluded) */
	private static class Region implements java.io.Serializable
	{
		private static final long serialVersionUID = 1L;
		/** The bounds as last set */
		HashMap<Integer,long[]> working = new HashMap<>();
		/** The bounds as last committed: those that count */
		HashMap<Integer,long[]> committed = new HashMap<>();
	}
}
