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

import java.io.File;
import java.util.Map;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.portico.lrc.compat.JConfigurationException;
import org.portico2.common.configuration.commandline.Argument;
import org.portico2.common.configuration.commandline.CommandLine;
import org.portico2.common.logging.Log4jConfiguration;
import org.portico2.common.network.transport.TransportType;
import org.portico2.common.utils.XmlUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class RID
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	public static final String DEFAULT_RID_FILE = "./RTI.rid";

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private Log4jConfiguration log4jConfiguration;
	private Logger logger;
	private CommandLine commandline;

	// File path properties
	private String ridpath;
	private File   rtihome;
	private File   rtidata;

	// Component-Specific Configurations
	private RtiConfiguration rtiConfiguration;
	private LrcConfiguration lrcConfiguration;
	private ForwarderConfiguration fwdConfiguration;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	private RID()
	{
		// Logging configuration
		this.log4jConfiguration = new Log4jConfiguration( "portico" );
		this.log4jConfiguration.setFileDir( "logs" );
		this.log4jConfiguration.setFileName( "portico.log" );
		this.logger = null; // lazy loaded

		this.commandline = null;
		
		// File path properties
		this.ridpath = DEFAULT_RID_FILE;
		this.rtihome = null;
		this.rtidata = null;
		
		// Component-Specific Configurations
		this.rtiConfiguration = new RtiConfiguration();
		this.lrcConfiguration = new LrcConfiguration();
		this.fwdConfiguration = new ForwarderConfiguration();
	}

	/**
	 * Create a new RID using all the defaults and overriding it with the values from the given
	 * configuration file, overriding those values with the ones extracted from the command line.
	 * 
	 * @param ridfile The XML file containing the configuration data
	 * @param commandline The command line to use as the final value for any specific properties
	 * @throws JConfigurationException If there is a problem parsing any of the configuraion data
	 */
	private RID( File ridfile, CommandLine commandline )
	{
		this();
		
		// Step 1. Preload
		//         Extract any important command line values that affect subsequent loading
		if( commandline != null )
			preload( commandline );
		
		// Step 2. Parse the RID file
		//         With no RID file we fall back on a default set of connections
		if( ridfile != null )
		{
			parseRid( ridfile );
		}
		else
		{
			this.rtiConfiguration.applyDefaults();
			this.lrcConfiguration.applyDefaults();
		}

		// Step 3. Override whatever we've loaded with any command line args
		if( commandline != null )
			override( commandline );
		
		// store the location of teh RID file for later read-only reference
		if( ridfile != null )
			this.ridpath = ridfile.getPath();
		// FIXME what about rtihome and rtidata???
		this.commandline = commandline;
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------

	////////////////////////////////////////////////////////////////////////////////////////
	///  Accessors and Mutators   //////////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * @return The application logger. *WARNING* This object may not be valid until the full
	 *         logging framework has been initialized.
	 */
	public Logger getLogger()
	{
		if( this.logger == null )
			this.logger = LogManager.getLogger( "portico" ); 
		
		return this.logger;
	}

	public Log4jConfiguration getLog4jConfiguration()
	{
		return this.log4jConfiguration;
	}

	public RtiConfiguration getRtiConfiguration()
	{
		return this.rtiConfiguration;
	}
	
	public LrcConfiguration getLrcConfiguration()
	{
		return this.lrcConfiguration;
	}
	
	public ForwarderConfiguration getForwarderConfiguration()
	{
		return this.fwdConfiguration;
	}

	public CommandLine getCommandLine()
	{
		return this.commandline;
	}
	
	//// Internal Only ////
	private void setRtiHome( String path ) throws JConfigurationException
	{
		File file = new File( path );
		if( file.exists() == false )
			throw new JConfigurationException( "RTI Home location does not exist: "+file.getAbsolutePath() );
		else
			this.rtihome = file;
	}
	
	private void setRtiData( String path ) throws JConfigurationException
	{
		// FIXME
		throw new JConfigurationException( "Not Yet Implemented" );
	}

	////////////////////////////////////////////////////////////////////////////////////////
	/// Path-Based Configuration Options    ////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	// Read-only
	public File getRidFile()
	{
		return new File( this.ridpath );
	}

	// Read-only
	public String getRidPath()
	{
		return this.ridpath;
	}
	
	public File getRtiHome()
	{
		return this.rtihome;
	}
	
	public void setRtiHome( File path )
	{
		this.rtihome = path;
	}
	
	public File getRtiDataDir()
	{
		return this.rtidata;
	}
	
	public void setRtiDataDir( File path )
	{
		this.rtidata = path;
	}

	////////////////////////////////////////////////////////////////////////////////////////////
	///  Override Methods   ////////////////////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * Called before the parsing is started properly to ensure we pull out important 
	 * values that has relevance throughout the loading process.
	 */
	private void preload( CommandLine commandline )
	{
		// Constructor is private and this already factored into RID.loadXxxx() methods
		//if( commandline.hasArgument(Argument.RidFile) )
		//	;

		if( commandline.hasArgument(Argument.RtiHome) )
		{
			this.rtihome = new File( commandline.get(Argument.RtiHome) );
			if( this.rtihome.exists() == false )
			{
				throw new JConfigurationException( "Specified RTI Home value doesn't exist: "+
				                                   this.rtihome.getAbsolutePath() );
			}
		}
	}

	private void override( CommandLine commandline ) throws JConfigurationException
	{
		Map<Argument,String> arguments = commandline.getArguments();
		for( Argument argument : arguments.keySet() )
			override( argument, arguments.get(argument) );
	}
	
	private void override( Properties properties ) throws JConfigurationException
	{
		for( String propertyName : properties.stringPropertyNames() )
		{
			Argument argument = Argument.getArgumentForProperty( propertyName );
			override( argument, properties.getProperty(propertyName) );
		}
	}
	
	private void override( Argument argument, String value )
	{
		switch( argument )
		{
			case RidFile: break;   // no-op - it's too late, we'll have pre-processed for this
			case RtiHome: break;   // no-op - handled in preload()
			case LogLevel: log4jConfiguration.setLevel( value ); break;
			case LogFile:  log4jConfiguration.setFilePath( value ); break;
			case HttpPort:
				try
				{
					rtiConfiguration.setHttpPort( Integer.parseInt(value.trim()) );
				}
				catch( NumberFormatException e )
				{
					throw new JConfigurationException( "Invalid status page port: "+value );
				}
				break;
			case HttpAddress: rtiConfiguration.setHttpAddress( value ); break;
			case HttpActions: rtiConfiguration.setHttpActions( value ); break;
			default: throw new JConfigurationException( "Unknown argument: "+argument );
		}
	}

	////////////////////////////////////////////////////////////////////////////////////////////
	/// Local Settings Designator   ////////////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * Apply the "local settings designator" that a federate passes to <code>connect()</code>.
	 * This lets a federate say where the RTI is without needing a RID file. The designator
	 * is a list of settings separated by new lines, semi-colons or commas. Each setting is
	 * one of:
	 * <ul>
	 *   <li><code>crcAddress=host[:port]</code> - connect over TCP to the RTI on that host</li>
	 *   <li><code>crcHost=host[:port]</code>, <code>crcPort=port</code> - same, given separately</li>
	 *   <li><code>tcp://host[:port]</code> - same again, as a URL</li>
	 *   <li><code>connection=tcp|jvm|multicast</code> (or <code>jvm://</code>,
	 *       <code>multicast://</code>) - pick the transport, with its default settings</li>
	 *   <li><code>log.level=LEVEL</code>, <code>log.dir=DIR</code> - logging overrides</li>
	 * </ul>
	 * Anything that isn't recognised is ignored (with a warning) so that designators written
	 * for other RTIs don't stop a federate from connecting.
	 * 
	 * @param designator The designator string. Null or empty is fine and changes nothing.
	 * @throws JConfigurationException If a recognised setting has an invalid value
	 */
	public void applyLocalSettings( String designator ) throws JConfigurationException
	{
		if( designator == null || designator.trim().isEmpty() )
			return;

		String host = null;
		int port = -1;
		boolean tcp = false;
		for( String token : designator.split("[\\r\\n;,]+") )
		{
			token = token.trim();
			if( token.isEmpty() )
				continue;
			
			int urlIndex = token.indexOf( "://" );
			int equalsIndex = token.indexOf( '=' );
			if( urlIndex > 0 && (equalsIndex < 0 || urlIndex < equalsIndex) )
			{
				// URL form: scheme://something
				String scheme = token.substring(0,urlIndex).trim().toLowerCase();
				String rest = token.substring(urlIndex+3).trim();
				if( scheme.equals("tcp") || scheme.equals("crc") || scheme.equals("portico") )
				{
					tcp = true;
					if( rest.isEmpty() == false )
					{
						String[] hostport = splitHostPort( rest );
						host = hostport[0];
						if( hostport[1] != null )
							port = parsePort( hostport[1] );
					}
				}
				else if( scheme.equals("jvm") )
					lrcConfiguration.useConnectionOfType( TransportType.JVM );
				else if( scheme.equals("multicast") )
					lrcConfiguration.useConnectionOfType( TransportType.Multicast );
				else
					getLogger().warn( "Ignoring unknown local setting ["+token+"]; using configured connection" );
			}
			else if( equalsIndex > 0 )
			{
				String key = token.substring(0,equalsIndex).trim();
				String value = token.substring(equalsIndex+1).trim();
				if( key.equalsIgnoreCase("crcAddress") || key.equalsIgnoreCase("rti.address") )
				{
					tcp = true;
					String[] hostport = splitHostPort( value );
					host = hostport[0];
					if( hostport[1] != null )
						port = parsePort( hostport[1] );
				}
				else if( key.equalsIgnoreCase("crcHost") )
				{
					// some federates (VBS4, for one) put the port here too: crcHost=host:port
					tcp = true;
					String[] hostport = splitHostPort( value );
					host = hostport[0];
					if( hostport[1] != null )
						port = parsePort( hostport[1] );
				}
				else if( key.equalsIgnoreCase("crcPort") || key.equalsIgnoreCase("rti.port") )
				{
					tcp = true;
					port = parsePort( value );
				}
				else if( key.equalsIgnoreCase("connection") )
				{
					if( value.equalsIgnoreCase("tcp") )
						tcp = true;
					else if( value.equalsIgnoreCase("jvm") )
						lrcConfiguration.useConnectionOfType( TransportType.JVM );
					else if( value.equalsIgnoreCase("multicast") )
						lrcConfiguration.useConnectionOfType( TransportType.Multicast );
					else
						throw new JConfigurationException( "Unknown connection type (expected tcp, jvm or multicast): "+value );
				}
				else
				{
					Argument argument = null;
					try
					{
						argument = Argument.getArgumentForProperty( key );
					}
					catch( JConfigurationException unknown )
					{
						// handled below
					}
					
					if( argument == null )
						getLogger().warn( "Ignoring unknown local setting ["+token+"]" );
					else
						override( argument, value );
				}
			}
			else
			{
				getLogger().warn( "Ignoring unknown local setting ["+token+"]" );
			}
		}
		
		if( tcp )
			lrcConfiguration.useTcpConnection( host, port );
	}
	
	/** Split "host:port" into its two parts. The port is null if there isn't one. */
	private String[] splitHostPort( String value )
	{
		value = value.trim();
		while( value.endsWith("/") )
			value = value.substring( 0, value.length()-1 );

		// bracketed IPv6: [addr] or [addr]:port
		if( value.startsWith("[") && value.contains("]") )
		{
			int close = value.indexOf( ']' );
			String host = value.substring( 1, close );
			String rest = value.substring( close+1 );
			return new String[]{ host, rest.startsWith(":") ? rest.substring(1) : null };
		}

		// exactly one colon means host:port; none (or many, a bare IPv6 address) means no port
		int colon = value.indexOf( ':' );
		if( colon < 0 || colon != value.lastIndexOf(':') )
			return new String[]{ value, null };
		else
			return new String[]{ value.substring(0,colon), value.substring(colon+1) };
	}
	
	private int parsePort( String value ) throws JConfigurationException
	{
		try
		{
			int port = Integer.parseInt( value.trim() );
			if( port < 1 || port > 65535 )
				throw new NumberFormatException();
			return port;
		}
		catch( NumberFormatException nfe )
		{
			throw new JConfigurationException( "Invalid RTI port: "+value );
		}
	}

	////////////////////////////////////////////////////////////////////////////////////////////
	/// Configuration Parsing Methods   ////////////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////////
	private void parseRid( File file ) throws JConfigurationException
	{
		if( file.exists() == false )
			throw new JConfigurationException( "RID file does not exist: "+file.getAbsolutePath() );

		// Parse the XML file into something we can work with
		Document xml = XmlUtils.parseXmlFile( file );

		// Grab the RID pieces that we handle directly
		Element portico = xml.getDocumentElement();
		if( portico.getTagName().equals("portico") == false )
			throw new JConfigurationException( "RID file must contain <portico> as document element" );

		// Get the <common> section of the RID
		Element common  = XmlUtils.getChild( portico, "common" );
		this.parseCommon( common );

		// Grab the RID pieces for major sub-components
		Element rti = XmlUtils.getChild( portico, "rti" );
		Element lrc = XmlUtils.getChild( portico, "lrc" );
		Element fwd = XmlUtils.getChild( portico, "forwarder" );
		
		// Parse the major sub-components
		this.rtiConfiguration.parseConfiguration( this, rti );
		this.lrcConfiguration.parseConfiguration( this, lrc );
		this.fwdConfiguration.parseConfiguration( this, fwd );
	}

	private void parseCommon( Element element ) throws JConfigurationException
	{
		Element rtihome = XmlUtils.getChild( element, "rtihome", false ); // optional
		Element rtidata = XmlUtils.getChild( element, "rtidata", false ); // optional
		Element logging = XmlUtils.getChild( element, "logging" );
		Element special = XmlUtils.getChild( element, "special" );
		
		if( this.rtihome == null && rtihome != null )
			this.setRtiHome( substituteSymbols(rtihome.getTextContent()) );
		
		if( this.rtidata == null && rtidata != null )
			this.setRtiData( substituteSymbols(rtidata.getTextContent()) );
		
		this.parseLogging( logging );
		this.parseSpecial( special );
	}
	
	private void parseLogging( Element element ) throws JConfigurationException
	{
		if( element.hasAttribute("logdir") )
		{
			String temp = element.getAttribute("logdir");
			this.log4jConfiguration.setFilePath( substituteSymbols(temp), "portico.log" );
		}
		
		if( element.hasAttribute("loglevel") )
			this.log4jConfiguration.setLevel( element.getAttribute("loglevel") );
		
		if( element.hasAttribute("logformat") )
			this.log4jConfiguration.setPattern( element.getAttribute("logformat") );
	}

	private void parseSpecial( Element element ) throws JConfigurationException
	{
		// FIXME Add support for setting JGroups log level
	}

	/**
	 * RID properties can use symbols for certain configuration settings such as common important
	 * paths. This method looks at the given value and substitutes any strings it finds with the
	 * approrpiate values. 
	 * 
	 * Supported symbols:
	 *  - `${user.home} `- Location of the user's home directory
	 *  - `${rti.home} ` - Location of the root RTI installation directory
	 *  - `${rti.data}`  - Location where we can write data such as log and working files
	 *  
	 * @param value The value to check for the special <code>${}</code> values in
	 * @return The string, with any symbol paths substituted
	 */
	public String substituteSymbols( String value )
	{
		if( value.contains("${user.home}") )
		{
			String path = System.getProperty("user.home").replace( "\\","\\\\" );
			value.replace( "${user.home}", path ); 
		}
		
		if( value.contains("${rti.home}") )
		{
			String path = this.rtihome.getAbsolutePath().replace( "\\","\\\\" );
			value.replace( "${rti.home}", path ); 
		}
		
		if( value.contains("${rti.data}") )
		{
			String path = this.rtidata.getAbsolutePath().replace( "\\","\\\\" );
			value.replace( "${rti.data}", path ); 
		}
		
		return value;
	}
	
	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
	/**
	 * Calls {@link #loadRid(String...)} with no command line arguments.
	 * 
	 * @return A RID object loaded from defaults.
	 * @throws JConfigurationException If there is a problem with any defualt configurations
	 * @see {@link #loadRid(String...)}
	 */
	public static RID loadDefaultRid() throws JConfigurationException
	{
		return RID.loadRid();
	}
	
	/**
	 * Create a new RID file using the given command line arguments. A RID file can be loaded
	 * from a number of locations. This method will check each of the locations below in the
	 * order given. If a location is specified, but it does not point to a valid file, an
	 * exception will be thrown.
	 * 
	 * <ol>
	 *   <li>Explicitly defined on the {@link CommandLine}</li>
	 *   <li>Value of the <code>HLAHUB_RID_FILE</code> environment variable, or of
	 *       <code>RTI_RID_FILE</code> when it is not set</li>
	 *   <li>Default location <code>./RTI.rid</code></li>
	 *   <li>No file is loaded. Defaults used.</li>
	 * </ol>
	 * 
	 * @param commandline The command line arguments to use when creating the RID
	 * @return A populated RID file, with the given command line args applied to it
	 * @throws JConfigurationException If there is a problem locating or parsing the RID file
	 */
	public static RID loadRid( String... commandline ) throws JConfigurationException
	{
		return loadRid( new CommandLine(commandline) );
	}
	
	/**
	 * Create a new RID file using the given {@link CommandLine} arguments. A RID file can be
	 * loaded from a number of locations. This method will check each of the locations below
	 * in the order given. If a location is specified, but it does not point to a valid file,
	 * an exception will be thrown.
	 * 
	 * <ol>
	 *   <li>Explicitly defined on the {@link CommandLine}</li>
	 *   <li>Value of the <code>HLAHUB_RID_FILE</code> environment variable, or of
	 *       <code>RTI_RID_FILE</code> when it is not set</li>
	 *   <li>Value of <code>./RTI.rid</code> (if file exists)</li>
	 *   <li>Value of <code>${rti.home}/RTI.rid (if RTI home is specified on command line)</li>
	 *   <li>Value of <code>$RTI_HOME/RTI.rid</code> (if RTI_HOME environment var is specified)</li>
	 *   <li>No file is loaded. Defaults and given command line used</li>
	 * </ol>
	 * 
	 * @param commandline The command line arguments to use when creating the RID
	 * @return A populated RID file, with the given command line args applied to it
	 * @throws JConfigurationException If there is a problem locating or parsing the RID file
	 */
	public static RID loadRid( CommandLine commandline ) throws JConfigurationException
	{
		//
		// Priority 1: Explicit command line arg
		//
		String ridpath = commandline.get( Argument.RidFile );
		if( ridpath != null )
		{
			File ridfile = new File( ridpath );
			if( ridfile.exists() == false )
				throw new JConfigurationException( "RID file does not exist: command line specified=%s", ridpath );
			else
				return new RID( ridfile, commandline );
		}
		
		//
		// Priority 2: HLAHUB_RID_FILE environment variable, or RTI_RID_FILE when it is not set
		//
		ridpath = org.portico2.common.PorticoConstants.getRidFileFromEnvironment();
		if( ridpath != null )
		{
			File ridfile = new File( ridpath );
			if( ridfile.exists() == false )
				throw new JConfigurationException( "RID file does not exist: environment variable %s=%s",
				                                   org.portico2.common.PorticoConstants.getRidFileVariable(), ridpath );
			else
				return new RID( ridfile, commandline );
		}

		//
		// Priority 3: ./RTI.rid
		//
		ridpath = "./RTI.rid";
		File ridfile = new File( ridpath );
		if( ridfile.exists() )
			return new RID( ridfile, commandline );
		
		//
		// Priority 4: Value of ${rti.home}/RTI.rid (if rti.home specified on command line)
		//
		String rtihome = commandline.get( Argument.RtiHome );
		if( rtihome != null )
		{
			ridfile = new File( new File(rtihome), "RTI.rid" );
			if( ridfile.exists() )
				return new RID( ridfile, commandline );
		}

		//
		// Priority 5: Value of $RTI_HOME/RTI.rid
		//
		rtihome = System.getenv( "RTI_HOME" );
		if( rtihome != null )
		{
			ridfile = new File( new File(rtihome), "RTI.rid" );
			if( ridfile.exists() )
				return new RID( ridfile, commandline );
		}

		//
		// All done - no RID file to be found
		//
		return new RID( null, commandline );
	}
	
	/**
	 * Create a new RID with its default values, but override those with the values given as
	 * an argument. This is useful for bulk overriding of settings.
	 * 
	 * @param overrides Values that should override RID defaults
	 * @return A RID with default values, except those overridden
	 * @throws JConfigurationException There was a problem parsing or loading the properties
	 */
	public static RID loadRid( Properties overrides ) throws JConfigurationException
	{
		RID rid = loadRid();
		if( overrides != null )
			rid.override( overrides );
		return rid;
	}
}
