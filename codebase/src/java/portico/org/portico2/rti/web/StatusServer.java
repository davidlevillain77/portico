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

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.Executors;

import org.apache.logging.log4j.Logger;
import org.portico.lrc.model.ICMetadata;
import org.portico.lrc.model.OCMetadata;
import org.portico.lrc.model.ObjectModel;
import org.portico2.common.PorticoConstants;
import org.portico2.common.services.pubsub.data.InterestManager;
import org.portico2.common.services.time.data.TimeStatus;
import org.portico2.rti.RTI;
import org.portico2.rti.federation.Federate;
import org.portico2.rti.federation.FederateMetrics;
import org.portico2.rti.federation.Federation;
import org.portico2.rti.services.mom.data.FomModule;
import org.portico2.rti.services.object.data.ROCInstance;
import org.portico2.rti.services.sync.data.SyncPoint;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A small web console for the RTI: which federations exist, which federates are connected
 * to them and what each of them is doing (time management, publications and subscriptions,
 * sync points) plus a short history of joins, resigns and lost federates.
 * <p/>
 * It serves a single self-contained page at <code>/</code> which polls the same information
 * as JSON from <code>/api/status</code>. Two things can be changed through it: a federate can
 * be ejected (<code>POST /api/eject</code>) and a federation without federates destroyed
 * (<code>POST /api/destroy</code>). Who may do so is a setting ({@link #setActionsPolicy}),
 * by default only a browser running on the same machine as the RTI.
 */
public class StatusServer
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private final RTI rti;
	private final Logger logger;
	private final long startTime;
	private HttpServer server;
	private volatile String actionsPolicy = "local"; // local, all or off

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public StatusServer( RTI rti )
	{
		this.rti = rti;
		this.logger = rti.getLogger();
		this.startTime = System.currentTimeMillis();
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	/**
	 * Start serving the status page. A failure to do so (the port being taken, for example) is
	 * only logged: the status page is a convenience and must never stop the RTI from running.
	 *
	 * @param address The address to listen on, or null/empty for all addresses
	 * @param port The port to listen on
	 * @return true if the page is now being served, false otherwise
	 */
	public synchronized boolean start( String address, int port )
	{
		if( this.server != null )
			return true;

		try
		{
			InetSocketAddress socketAddress = (address == null || address.trim().isEmpty()) ?
				new InetSocketAddress( port ) :
				new InetSocketAddress( InetAddress.getByName(address.trim()), port );

			HttpServer http = HttpServer.create( socketAddress, 0 );
			http.createContext( "/", this::handlePage );
			http.createContext( "/api/status", this::handleStatus );
			http.createContext( "/api/eject", this::handleEject );
			http.createContext( "/api/destroy", this::handleDestroy );
			http.setExecutor( Executors.newSingleThreadExecutor( runnable -> {
				Thread thread = new Thread( runnable, "RTI Status Page" );
				thread.setDaemon( true );
				return thread;
			}) );
			http.start();
			this.server = http;
			logger.info( "Status page available at http://%s:%d/",
			             socketAddress.getAddress().isAnyLocalAddress() ? "localhost" :
			                                                              socketAddress.getHostString(),
			             http.getAddress().getPort() );
			return true;
		}
		catch( Exception e )
		{
			logger.warn( "Status page is not available (port "+port+"): "+e.getMessage() );
			return false;
		}
	}

	/**
	 * @param policy Who may act through the page: <code>local</code> (browsers on this
	 *               machine), <code>all</code> or <code>off</code>
	 */
	public void setActionsPolicy( String policy )
	{
		this.actionsPolicy = policy == null ? "local" : policy.trim().toLowerCase();
	}

	public synchronized void stop()
	{
		if( this.server == null )
			return;

		this.server.stop( 0 );
		this.server = null;
	}

	/** @return The port the page is being served on, or -1 if it isn't being served */
	public synchronized int getPort()
	{
		return this.server == null ? -1 : this.server.getAddress().getPort();
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Request Handling   ///////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private void handlePage( HttpExchange exchange ) throws IOException
	{
		if( exchange.getRequestURI().getPath().equals("/") == false )
		{
			respond( exchange, "GET", 404, "text/plain; charset=utf-8", "Not found" );
			return;
		}

		respond( exchange, "GET", 200, "text/html; charset=utf-8", StatusPage.html() );
	}

	private void handleStatus( HttpExchange exchange ) throws IOException
	{
		String body;
		int code = 200;
		try
		{
			body = buildStatus( mayAct(exchange) );
		}
		catch( Exception e )
		{
			logger.warn( "Could not build status report: "+e.getMessage(), e );
			code = 500;
			body = "{\"error\":"+Json.quote(String.valueOf(e.getMessage()))+"}";
		}

		respond( exchange, "GET", code, "application/json; charset=utf-8", body );
	}

	private void handleEject( HttpExchange exchange ) throws IOException
	{
		handleAction( exchange, parameters -> {
			String federation = parameters.get( "federation" );
			String federate = parameters.get( "federate" );
			if( federation == null || federate == null )
				throw new IllegalArgumentException( "Expected a federation name and a federate handle" );

			String name = rti.getInbox().ejectFederate( federation, Integer.parseInt(federate.trim()) );
			return "Federate "+name+" ejected";
		});
	}

	private void handleDestroy( HttpExchange exchange ) throws IOException
	{
		handleAction( exchange, parameters -> {
			String federation = parameters.get( "federation" );
			if( federation == null )
				throw new IllegalArgumentException( "Expected a federation name" );

			rti.getInbox().destroyEmptyFederation( federation );
			return "Federation "+federation+" destroyed";
		});
	}

	private interface Action
	{
		String run( Map<String,String> parameters ) throws Exception;
	}

	/**
	 * Run something that changes the RTI on behalf of the page. It only goes ahead for a POST
	 * that the page itself sent (it carries a header that a form or a link on another site
	 * cannot set, and names no foreign origin) from somebody the actions policy lets act.
	 */
	private void handleAction( HttpExchange exchange, Action action ) throws IOException
	{
		int code = 200;
		String message;
		if( exchange.getRequestMethod().equalsIgnoreCase("POST") == false )
		{
			code = 405;
			message = "POST only";
		}
		else if( mayAct(exchange) == false )
		{
			code = 403;
			message = actionsPolicy.equals("off") ?
				"Actions are turned off on this RTI" :
				"Actions are only accepted from the machine the RTI runs on";
		}
		else if( isOwnRequest(exchange) == false )
		{
			code = 403;
			message = "Not a request from the RTI page";
		}
		else
		{
			try
			{
				message = action.run( parseQuery(exchange.getRequestURI().getRawQuery()) );
			}
			catch( Exception e )
			{
				code = 400;
				message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
			}
		}

		String body = "{\"ok\":"+(code == 200)+",\"message\":"+Json.quote(message)+"}";
		respond( exchange, exchange.getRequestMethod().toUpperCase(), code,
		         "application/json; charset=utf-8", body );
	}

	/** @return true if the sender of the request is allowed to change things */
	private boolean mayAct( HttpExchange exchange )
	{
		if( actionsPolicy.equals("all") )
			return true;
		else if( actionsPolicy.equals("off") )
			return false;

		InetSocketAddress remote = exchange.getRemoteAddress();
		return remote != null && remote.getAddress() != null && remote.getAddress().isLoopbackAddress();
	}

	/** @return true if the request can only have been sent by the script of our own page */
	private boolean isOwnRequest( HttpExchange exchange )
	{
		if( "1".equals(exchange.getRequestHeaders().getFirst("X-Portico-Action")) == false )
			return false;

		String origin = exchange.getRequestHeaders().getFirst( "Origin" );
		String host = exchange.getRequestHeaders().getFirst( "Host" );
		if( origin == null )
			return true;

		int scheme = origin.indexOf( "://" );
		return host != null && scheme > 0 && origin.substring( scheme+3 ).equalsIgnoreCase( host );
	}

	private Map<String,String> parseQuery( String query )
	{
		Map<String,String> parameters = new TreeMap<>();
		if( query == null )
			return parameters;

		for( String pair : query.split("&") )
		{
			int equals = pair.indexOf( '=' );
			if( equals <= 0 )
				continue;

			parameters.put( java.net.URLDecoder.decode(pair.substring(0,equals),StandardCharsets.UTF_8),
			                java.net.URLDecoder.decode(pair.substring(equals+1),StandardCharsets.UTF_8) );
		}
		return parameters;
	}

	private void respond( HttpExchange exchange, String method, int code, String type, String body )
		throws IOException
	{
		try
		{
			if( exchange.getRequestMethod().equalsIgnoreCase(method) == false )
			{
				code = 405;
				type = "text/plain; charset=utf-8";
				body = method+" only";
			}

			byte[] bytes = body.getBytes( StandardCharsets.UTF_8 );
			exchange.getResponseHeaders().set( "Content-Type", type );
			exchange.getResponseHeaders().set( "Cache-Control", "no-store" );
			exchange.getResponseHeaders().set( "X-Content-Type-Options", "nosniff" );
			exchange.getResponseHeaders().set( "X-Frame-Options", "DENY" );
			exchange.sendResponseHeaders( code, bytes.length );
			try( OutputStream out = exchange.getResponseBody() )
			{
				out.write( bytes );
			}
		}
		finally
		{
			exchange.close();
		}
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Status Report   //////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	/**
	 * @return A JSON document describing the current state of the RTI
	 */
	public String buildStatus()
	{
		return buildStatus( false );
	}

	/**
	 * @param actionsAllowed Whether whoever asks may eject federates and destroy federations
	 * @return A JSON document describing the current state of the RTI
	 */
	public String buildStatus( boolean actionsAllowed )
	{
		Json json = new Json();
		json.beginObject();
		json.field( "rtiVersion", PorticoConstants.RTI_VERSION );
		json.field( "actions", actionsAllowed );
		json.field( "host", localHostName() );
		json.field( "startedAt", startTime );
		json.field( "now", System.currentTimeMillis() );

		json.beginArray( "connections" );
		for( String description : new TreeSet<>(rti.getConnectionManager().getConnectionDescriptions()) )
			json.value( description );
		json.endArray();

		json.beginArray( "federations" );
		Map<String,Federation> federations = new TreeMap<>();
		for( Federation federation : new ArrayList<>(rti.getFederationManager().getActiveFederations()) )
			federations.put( federation.getFederationName(), federation );
		for( Federation federation : federations.values() )
		{
			// federation state is only ever touched while holding the federation
			synchronized( federation )
			{
				writeFederation( json, federation );
			}
		}
		json.endArray();

		json.beginArray( "events" );
		for( EventLog.Event event : rti.getEventLog().getEvents() )
		{
			json.beginObject();
			json.field( "time", event.time );
			json.field( "kind", event.kind );
			json.field( "federation", event.federation );
			json.field( "message", event.message );
			json.endObject();
		}
		json.endArray();

		json.endObject();
		return json.toString();
	}

	private void writeFederation( Json json, Federation federation )
	{
		ObjectModel fom = federation.getFOM();

		json.beginObject();
		json.field( "name", federation.getFederationName() );
		json.field( "handle", federation.getFederationHandle() );
		json.field( "hlaVersion", String.valueOf(federation.getHlaVersion()) );
		json.field( "lbts", federation.getTimeManager().getLBTS() );

		json.beginArray( "fomModules" );
		for( FomModule module : federation.getRawFomModules() )
			json.value( module.getDesignator() );
		json.endArray();

		// objects (leaving out the ones the RTI itself maintains for the MOM)
		Collection<ROCInstance> instances = new ArrayList<>( federation.getRepository().getAllInstances() );
		Map<String,Integer> objectsByClass = new TreeMap<>();
		Map<Integer,Integer> objectsByOwner = new TreeMap<>();
		int objectCount = 0;
		for( ROCInstance instance : instances )
		{
			String className = instance.getRegisteredType().getQualifiedName();
			if( isMom(className) )
				continue;

			objectCount++;
			objectsByClass.merge( className, 1, Integer::sum );
			objectsByOwner.merge( instance.getOwner(), 1, Integer::sum );
		}
		json.field( "objectCount", objectCount );
		json.beginArray( "objectsByClass" );
		for( Map.Entry<String,Integer> entry : objectsByClass.entrySet() )
		{
			json.beginObject();
			json.field( "name", entry.getKey() );
			json.field( "count", entry.getValue() );
			json.endObject();
		}
		json.endArray();

		// federates
		Map<Integer,Federate> federates = new TreeMap<>();
		for( Federate federate : federation.getFederates() )
			federates.put( federate.getFederateHandle(), federate );

		json.beginArray( "federates" );
		for( Federate federate : federates.values() )
			writeFederate( json, federation, fom, federate, objectsByOwner );
		json.endArray();

		// sync points
		json.beginArray( "syncPoints" );
		Map<String,SyncPoint> points = new TreeMap<>();
		for( SyncPoint point : new ArrayList<>(federation.getSyncPointManager().getAllPoints()) )
			points.put( point.getLabel(), point );
		for( SyncPoint point : points.values() )
		{
			Set<Integer> members = point.isFederationWide() ? federates.keySet() : point.getFederates();
			json.beginObject();
			json.field( "label", point.getLabel() );
			json.field( "synchronized", point.isSynchronized() );
			json.field( "federationWide", point.isFederationWide() );
			json.beginArray( "achieved" );
			for( int handle : members )
				if( federates.containsKey(handle) && point.hasFederateAchieved(handle) )
					json.value( federates.get(handle).getFederateName() );
			json.endArray();
			json.beginArray( "waiting" );
			if( point.isSynchronized() == false )
			{
				for( int handle : members )
					if( federates.containsKey(handle) && point.hasFederateAchieved(handle) == false )
						json.value( federates.get(handle).getFederateName() );
			}
			json.endArray();
			json.endObject();
		}
		json.endArray();

		json.endObject();
	}

	private void writeFederate( Json json,
	                            Federation federation,
	                            ObjectModel fom,
	                            Federate federate,
	                            Map<Integer,Integer> objectsByOwner )
	{
		int handle = federate.getFederateHandle();
		InterestManager interests = federation.getInterestManager();

		json.beginObject();
		json.field( "handle", handle );
		json.field( "name", federate.getFederateName() );
		json.field( "type", federate.getFederateType() );
		json.field( "address", describeEndpoint(federate) );
		json.field( "host", describeHost(federate) );

		// time management
		TimeStatus time = federation.getTimeManager().getTimeStatus( handle );
		if( time != null )
		{
			json.field( "regulating", String.valueOf(time.getRegulating()) );
			json.field( "constrained", String.valueOf(time.getConstrained()) );
			json.field( "asynchronousDelivery", time.isAsynchronous() );
			json.field( "time", time.getCurrentTime() );
			json.field( "lookahead", time.getLookahead() );
			json.field( "advancing", time.isInAdvancingState() );
			json.field( "requestedTime", time.getRequestedTime() );
			json.field( "lbts", time.getLbts() );
		}

		// declarations
		json.beginArray( "publishedObjectClasses" );
		for( String name : objectClassNames(fom,interests.getAllPublishedObjectClasses(handle)) )
			json.value( name );
		json.endArray();
		json.beginArray( "subscribedObjectClasses" );
		for( String name : objectClassNames(fom,interests.getAllSubscribedObjectClasses(handle)) )
			json.value( name );
		json.endArray();
		json.beginArray( "publishedInteractionClasses" );
		for( String name : interactionClassNames(fom,interests.getAllPublishedInteractionClasses(handle)) )
			json.value( name );
		json.endArray();
		json.beginArray( "subscribedInteractionClasses" );
		for( String name : interactionClassNames(fom,interests.getAllSubscribedInteractionClasses(handle)) )
			json.value( name );
		json.endArray();

		// activity
		FederateMetrics metrics = federate.getMetrics();
		json.field( "objectsOwned", objectsByOwner.getOrDefault(handle,0) );
		if( metrics != null )
		{
			json.field( "updatesSent", metrics.getTotalUpdatesSent() );
			json.field( "reflectionsReceived", metrics.getTotalReflectionsReceived() );
			json.field( "interactionsSent", metrics.getTotalInteractionsSent() );
			json.field( "interactionsReceived", metrics.getTotalInteractionsReceived() );
			json.field( "objectsRegistered", metrics.getObjectsRegistered() );
			json.field( "objectsDiscovered", metrics.getObjectsDiscovered() );
			json.field( "objectsDeleted", metrics.getObjectsDeleted() );
		}

		json.endObject();
	}

	private String localHostName()
	{
		try
		{
			return InetAddress.getLocalHost().getHostName();
		}
		catch( Exception e )
		{
			return "localhost";
		}
	}

	private String describeHost( Federate federate )
	{
		Object endpoint = federate.getEndpoint();
		if( endpoint instanceof org.portico2.common.network.transport.tcp.TcpClientProxy )
			return ((org.portico2.common.network.transport.tcp.TcpClientProxy)endpoint).getRemoteHost();
		else
			return localHostName();
	}

	private String describeEndpoint( Federate federate )
	{
		Object endpoint = federate.getEndpoint();
		String transport = federate.getConnection() == null ? "" :
			String.valueOf( federate.getConnection().getTransportType() );

		if( endpoint == null )
			return transport;

		String description = String.valueOf( endpoint );
		if( description.startsWith("/") )
			description = description.substring( 1 );

		return federate.getConnection().getTransportType().toString().toLowerCase().startsWith("tcp") ?
			description : transport;
	}

	private List<String> objectClassNames( ObjectModel fom, Set<Integer> handles )
	{
		Set<String> names = new TreeSet<>();
		for( int handle : handles )
		{
			OCMetadata metadata = fom.getObjectClass( handle );
			names.add( metadata == null ? "#"+handle : metadata.getQualifiedName() );
		}
		return new ArrayList<>( names );
	}

	private List<String> interactionClassNames( ObjectModel fom, Set<Integer> handles )
	{
		Set<String> names = new TreeSet<>();
		for( int handle : handles )
		{
			ICMetadata metadata = fom.getInteractionClass( handle );
			names.add( metadata == null ? "#"+handle : metadata.getQualifiedName() );
		}
		return new ArrayList<>( names );
	}

	private boolean isMom( String qualifiedName )
	{
		return qualifiedName != null &&
		       (qualifiedName.contains(".HLAmanager") || qualifiedName.contains(".Manager"));
	}

	//----------------------------------------------------------
	//                     INNER CLASSES
	//----------------------------------------------------------
	/**
	 * Just enough of a JSON writer for the status report.
	 */
	private static class Json
	{
		private final StringBuilder builder = new StringBuilder( 4096 );
		private boolean needsComma = false;

		private void comma()
		{
			if( needsComma )
				builder.append( ',' );
			needsComma = true;
		}

		private void name( String name )
		{
			comma();
			builder.append( quote(name) ).append( ':' );
		}

		public void beginObject()
		{
			comma();
			builder.append( '{' );
			needsComma = false;
		}

		public void endObject()
		{
			builder.append( '}' );
			needsComma = true;
		}

		public void beginArray( String name )
		{
			name( name );
			builder.append( '[' );
			needsComma = false;
		}

		public void endArray()
		{
			builder.append( ']' );
			needsComma = true;
		}

		public void field( String name, String value )
		{
			name( name );
			builder.append( value == null ? "null" : quote(value) );
		}

		public void field( String name, long value )
		{
			name( name );
			builder.append( value );
		}

		public void field( String name, boolean value )
		{
			name( name );
			builder.append( value );
		}

		public void field( String name, double value )
		{
			name( name );
			// "no limit" values (such as the LBTS when nobody is regulating) have no number
			if( Double.isNaN(value) || Double.isInfinite(value) || Math.abs(value) >= Double.MAX_VALUE/2 )
				builder.append( "null" );
			else
				builder.append( value );
		}

		public void value( String value )
		{
			comma();
			builder.append( value == null ? "null" : quote(value) );
		}

		public static String quote( String text )
		{
			StringBuilder quoted = new StringBuilder( text.length()+2 );
			quoted.append( '"' );
			for( int i = 0; i < text.length(); i++ )
			{
				char c = text.charAt( i );
				switch( c )
				{
					case '"':  quoted.append( "\\\"" ); break;
					case '\\': quoted.append( "\\\\" ); break;
					case '\n': quoted.append( "\\n" ); break;
					case '\r': quoted.append( "\\r" ); break;
					case '\t': quoted.append( "\\t" ); break;
					default:
						if( c < 0x20 || c == '<' || c == '>' || c == '&' || c == 0x2028 || c == 0x2029 )
							quoted.append( String.format("\\u%04x",(int)c) );
						else
							quoted.append( c );
				}
			}
			quoted.append( '"' );
			return quoted.toString();
		}

		@Override
		public String toString()
		{
			return builder.toString();
		}
	}
}
