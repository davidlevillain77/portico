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
package org.portico2.common.services.ddm.data;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What travels with an attribute update or an interaction about the regions it was sent
 * with (IEEE 1516-2010 data distribution management), and the overlap rule.
 * <p/>
 * A region is carried as its ranges at the time of sending: for each of its dimensions, the
 * lower bound and the upper bound, which is excluded. The handle of the region stays with
 * the federate that created it: nobody else has any use for it.
 */
public class RegionSnapshots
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
	private RegionSnapshots()
	{
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
	/**
	 * Two regions overlap if they have at least one dimension in common and their ranges
	 * overlap on every dimension they have in common (IEEE 1516.1-2010, 9.1).
	 */
	public static boolean overlap( Map<Integer,long[]> one, Map<Integer,long[]> other )
	{
		boolean common = false;
		for( Map.Entry<Integer,long[]> entry : one.entrySet() )
		{
			long[] otherRange = other.get( entry.getKey() );
			if( otherRange == null )
				continue;

			common = true;
			long[] range = entry.getValue();
			if( range[0] >= otherRange[1] || otherRange[0] >= range[1] )
				return false;
		}
		
		return common;
	}

	/** @return true if a region of the first set overlaps a region of the second */
	public static boolean overlap( List<? extends Map<Integer,long[]>> some,
	                               List<? extends Map<Integer,long[]>> others )
	{
		for( Map<Integer,long[]> one : some )
		{
			for( Map<Integer,long[]> other : others )
			{
				if( overlap(one,other) )
					return true;
			}
		}
		
		return false;
	}

	/** Write a set of regions; null is written as none. */
	public static void write( ObjectOutput buffer, List<HashMap<Integer,long[]>> regions )
		throws IOException
	{
		if( regions == null )
		{
			buffer.writeInt( 0 );
			return;
		}
		
		buffer.writeInt( regions.size() );
		for( Map<Integer,long[]> region : regions )
		{
			buffer.writeInt( region.size() );
			for( Map.Entry<Integer,long[]> range : region.entrySet() )
			{
				buffer.writeInt( range.getKey() );
				buffer.writeLong( range.getValue()[0] );
				buffer.writeLong( range.getValue()[1] );
			}
		}
	}

	/** @return the set of regions written by write(), null if there was none */
	public static ArrayList<HashMap<Integer,long[]>> read( ObjectInput buffer ) throws IOException
	{
		int count = buffer.readInt();
		if( count == 0 )
			return null;
		
		ArrayList<HashMap<Integer,long[]>> regions = new ArrayList<>( count );
		for( int i = 0; i < count; i++ )
		{
			int dimensions = buffer.readInt();
			HashMap<Integer,long[]> region = new HashMap<>();
			for( int j = 0; j < dimensions; j++ )
			{
				int dimension = buffer.readInt();
				long lower = buffer.readLong();
				long upper = buffer.readLong();
				region.put( dimension, new long[]{lower,upper} );
			}
			regions.add( region );
		}
		
		return regions;
	}
}
