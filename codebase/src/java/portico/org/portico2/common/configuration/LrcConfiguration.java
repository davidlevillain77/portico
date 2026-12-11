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

import java.util.concurrent.TimeUnit;

import org.portico.lrc.compat.JConfigurationException;
import org.portico2.common.PorticoConstants;
import org.portico2.common.network.configuration.ConnectionConfiguration;
import org.portico2.common.network.configuration.transport.TcpConfiguration;
import org.portico2.common.network.transport.TransportType;
import org.portico2.common.utils.XmlUtils;
import org.w3c.dom.Element;

public class LrcConfiguration
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private ConnectionConfiguration connectionConfiguration;
	
	// Tick Processing
	// Timeout to wait when calling tick() is no callbacks to process. Stores in ns.
	private long tickTimeout;
	
	// Number of messages in queue before the LRC starts issuing warnings about not ticking enough.
	private int queueWarningCountSize;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	protected LrcConfiguration()
	{
		this.connectionConfiguration = null; // set in parseProperties()
		this.tickTimeout = TimeUnit.MILLISECONDS.toNanos( 5 );
		this.queueWarningCountSize = 500;
		
		// defaults
		this.connectionConfiguration = new ConnectionConfiguration( "lrc" );
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------

	////////////////////////////////////////////////////////////////////////////////////////
	///  Accessors and Mutators   //////////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	public ConnectionConfiguration getConnectionConfiguration()
	{
		return this.connectionConfiguration;
	}

	public void setConnectionConfiguration( ConnectionConfiguration connectionConfiguration )
	{
		this.connectionConfiguration = connectionConfiguration;
	}

	/**
	 * @return Nanos the LRC should wait for messages if there are none ready when the
	 *         tick() methods are called. 
	 */
	public long getTickTimeoutNanos()
	{
		return this.tickTimeout;
	}

	/**
	 * Set the number of millis that the LRC should wait for messages if there are none
	 * to process when federate code calls the tick() method.
	 * 
	 * @param tickTimeout Timeout period in millis
	 */
	public void setTickTimeoutMs( long tickTimeout )
	{
		this.tickTimeout = TimeUnit.MILLISECONDS.toNanos( tickTimeout );
	}

	/**
	 * Set the number of nanos that the LRC should wait for messages if there are none
	 * to process when federate code calls the tick() method.
	 * 
	 * @param tickTimeout Timeout period in nanos
	 */
	public void setTickTimeoutNanos( long tickTimeout )
	{
		this.tickTimeout = tickTimeout;
	}

	/**
	 * @return The maximum size the queue can get to before we start emitting warnings about
	 *         starvation and not ticking too much. Default: 500.
	 */
	public int getQueueSizeWarningLimit()
	{
		return this.queueWarningCountSize;
	}

	/**
	 * Set the max number of messages allowed in the queue before we start issuing starvation
	 * log message and asking someone to just call tick() dammit!
	 * 
	 * @param queueSize Max queue size before warnings are issues
	 */
	public void setQueueSizeWarningLimit( int queueSize )
	{
		this.queueWarningCountSize = queueSize;
	}

	////////////////////////////////////////////////////////////////////////////////////////
	/// Configuration Parsing Methods   ////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * Install the connection used when there is no RID file. By default a federate connects
	 * to an RTI over TCP on the local machine and default port. The transport can be changed
	 * with the system property <code>portico.connection</code> (tcp, jvm or multicast) or
	 * with {@link PorticoConstants#OVERRIDE_CONNECTION} (used by the unit tests).
	 */
	protected void applyDefaults()
	{
		String requested = System.getProperty( "portico.connection", PorticoConstants.OVERRIDE_CONNECTION );
		TransportType transport = TransportType.TcpClient;
		if( requested != null )
		{
			requested = requested.trim().toLowerCase();
			if( requested.equals("jvm") )
				transport = TransportType.JVM;
			else if( requested.equals("multicast") )
				transport = TransportType.Multicast;
			else if( requested.equals("tcp") || requested.equals("tcp-client") || requested.equals("unicast") )
				transport = TransportType.TcpClient;
			else
				throw new JConfigurationException( "Unknown connection type (expected tcp, jvm or multicast): "+requested );
		}

		this.connectionConfiguration = new ConnectionConfiguration( "lrc", transport );
	}

	/**
	 * Point the LRC at an RTI over TCP, replacing whatever connection was configured.
	 *
	 * @param address Host name, IP address or symbolic name of the RTI (null to leave as is)
	 * @param port    Port the RTI is listening on (0 or less to leave as is)
	 */
	public void useTcpConnection( String address, int port ) throws JConfigurationException
	{
		TcpConfiguration tcp = null;
		if( connectionConfiguration != null &&
			connectionConfiguration.getTransportConfiguration() instanceof TcpConfiguration &&
			connectionConfiguration.getTransportConfiguration().getTransportType() == TransportType.TcpClient )
		{
			tcp = (TcpConfiguration)connectionConfiguration.getTransportConfiguration();
		}
		else
		{
			this.connectionConfiguration = new ConnectionConfiguration( "lrc", TransportType.TcpClient );
			tcp = (TcpConfiguration)connectionConfiguration.getTransportConfiguration();
		}

		try
		{
			if( address != null && address.trim().isEmpty() == false )
				tcp.setAddress( address.trim() );
			if( port > 0 )
				tcp.setPort( port );
		}
		catch( JConfigurationException jce )
		{
			throw jce;
		}
		catch( Exception e )
		{
			throw new JConfigurationException( "Invalid RTI address ["+address+":"+port+"]: "+e.getMessage(), e );
		}
	}

	/**
	 * Replace the LRC connection with a default one of the given type (jvm or multicast).
	 */
	public void useConnectionOfType( TransportType type )
	{
		if( connectionConfiguration != null &&
			connectionConfiguration.getTransportConfiguration() != null &&
			connectionConfiguration.getTransportConfiguration().getTransportType() == type )
			return;

		this.connectionConfiguration = new ConnectionConfiguration( "lrc", type );
	}

	protected void parseConfiguration( RID rid, Element lrcElement ) throws JConfigurationException
	{
		// Fetch the Network Properties
		Element networkElement = XmlUtils.getChild( lrcElement, "network", true );
		Element connectionElement = XmlUtils.getChild( networkElement, "connection", true );
		
		this.connectionConfiguration.parseConfiguration( rid, connectionElement );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
