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
package org.portico2.rti.web;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * A small, bounded record of the notable things that have happened in the RTI (federations
 * created and destroyed, federates joining, resigning or being lost). It exists so that the
 * status page can show recent history rather than just the current state.
 */
public class EventLog
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final int CAPACITY = 200;

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private final ArrayDeque<Event> events = new ArrayDeque<>();

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	public synchronized void add( String kind, String federation, String message )
	{
		if( events.size() >= CAPACITY )
			events.removeFirst();

		events.addLast( new Event(System.currentTimeMillis(),kind,federation,message) );
	}

	/** @return The recorded events, most recent first */
	public synchronized List<Event> getEvents()
	{
		List<Event> list = new ArrayList<>( events );
		java.util.Collections.reverse( list );
		return list;
	}

	//----------------------------------------------------------
	//                     INNER CLASSES
	//----------------------------------------------------------
	public static class Event
	{
		public final long time;
		public final String kind;
		public final String federation;
		public final String message;

		private Event( long time, String kind, String federation, String message )
		{
			this.time = time;
			this.kind = kind;
			this.federation = federation;
			this.message = message;
		}
	}
}
