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
package org.portico2.common.configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico2.common.network.configuration.ConnectionConfiguration;
import org.portico2.common.network.transport.TransportType;
import org.portico2.common.utils.XmlUtils;
import org.w3c.dom.Element;

public class RtiConfiguration
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	/** Default port for the RTI status web page */
	public static final int DEFAULT_HTTP_PORT = 52296;

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private Map<String,ConnectionConfiguration> rtiConnections;
	private int httpPort;       // port of the status web page, <= 0 for none
	private String httpAddress; // address the status web page listens on, null for all
	private String httpActions; // who may act through the web page: local, all or off

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	protected RtiConfiguration()
	{
		this.rtiConnections = new HashMap<>();
		this.httpPort = DEFAULT_HTTP_PORT;
		this.httpAddress = null;
		this.httpActions = "local";
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------

	////////////////////////////////////////////////////////////////////////////////////////
	/// Network Configuration Options    ///////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	/** @return The port that the RTI status web page is served on. Zero or less means none. */
	public int getHttpPort()
	{
		return this.httpPort;
	}

	public void setHttpPort( int httpPort )
	{
		this.httpPort = httpPort;
	}

	/** @return The address the status web page listens on, or null for all addresses */
	public String getHttpAddress()
	{
		return this.httpAddress;
	}

	public void setHttpAddress( String httpAddress )
	{
		this.httpAddress = httpAddress;
	}

	/**
	 * @return Who may change things through the web page (eject a federate, destroy an empty
	 *         federation): <code>local</code> for browsers on the machine the RTI runs on,
	 *         <code>all</code> for anybody who can reach the page, <code>off</code> for nobody.
	 */
	public String getHttpActions()
	{
		return this.httpActions;
	}

	public void setHttpActions( String httpActions )
	{
		String value = httpActions == null ? "" : httpActions.trim().toLowerCase();
		if( value.equals("local") || value.equals("all") || value.equals("off") )
			this.httpActions = value;
		else
			throw new JConfigurationException( "Invalid web page actions setting (local, all or off): "+httpActions );
	}

	public ConnectionConfiguration getConnection( String name )
	{
		return rtiConnections.get( name );
	}
	
	public void addConnection( ConnectionConfiguration configuration )
	{
		String name = configuration.getName();
		if( rtiConnections.containsKey(name) )
			throw new IllegalArgumentException( "RTI already contains connection with name "+name );
		else
			rtiConnections.put( name, configuration );
	}

	/**
	 * @param name The name of the connection to remove
	 * @return The connection that was removed, or null if none could be found with that name
	 */
	public ConnectionConfiguration removeConnection( String name )
	{
		return rtiConnections.remove( name );
	}
	
	public Map<String,ConnectionConfiguration> getConnections()
	{
		return Collections.unmodifiableMap( this.rtiConnections );
	}

	/**
	 * Go through all the connections and remove any that are of the given transport type.
	 * This helps you force the use of a specific connection type. 
	 */
	public void removeConnectionsOfType( TransportType... types )
	{
		List<String> toRemove = new ArrayList<>();
		List<TransportType> alltypes = Arrays.asList( types );
		for( String name : rtiConnections.keySet() )
		{
			ConnectionConfiguration configuration = rtiConnections.get( name );
			if( alltypes.contains(configuration.getTransportConfiguration().getTransportType()) )
				toRemove.add( name );
		}
		
		for( String name : toRemove )
			rtiConnections.remove( name );
	}

	////////////////////////////////////////////////////////////////////////////////////////
	/// Configuration Parsing Methods   ////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * Install the connections used when there is no RID file: a TCP server on the default
	 * port (all interfaces) and the in-process JVM connection.
	 */
	protected void applyDefaults()
	{
		this.rtiConnections.clear();
		addConnection( new ConnectionConfiguration("tcp",TransportType.TcpServer) );
		addConnection( new ConnectionConfiguration("jvm",TransportType.JVM) );
	}

	protected void parseConfiguration( RID rid, Element rtiElement ) throws JConfigurationException
	{
		// Fetch the Network Properties
		Element network = XmlUtils.getChild( rtiElement, "network", true );
		List<Element> connections = XmlUtils.getChildren( network, "connection" );
		for( Element connectionElement : connections )
		{
			// get the name of the connection
			String name = connectionElement.getAttribute( "name" );
			if( name == null || name.trim().equals("") )
				throw new JConfigurationException( "RTI <connection> missing attribute \"name\"" );
			
			// create the configuration
			ConnectionConfiguration configuration = new ConnectionConfiguration( name );
			configuration.parseConfiguration( rid, connectionElement );
			this.rtiConnections.put( name, configuration );
		}
	}
	
	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
