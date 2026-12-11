/*
 *   Copyright 2026 The Portico Project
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
package org.portico.configuration;

import java.util.Properties;

import org.portico.lrc.compat.JConfigurationException;
import org.portico2.common.configuration.RID;
import org.portico2.common.network.configuration.transport.TcpConfiguration;
import org.portico2.common.network.configuration.transport.TransportConfiguration;
import org.portico2.common.network.transport.TransportType;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Tests the handling of the "local settings designator" a federate can pass to connect()
 * to say where the RTI is (see {@link RID#applyLocalSettings(String)}).
 */
@Test(groups={"LocalSettingsTest","configuration"})
public class LocalSettingsTest
{
	private TransportConfiguration apply( String designator )
	{
		RID rid = RID.loadRid( new Properties() );
		rid.applyLocalSettings( designator );
		return rid.getLrcConfiguration().getConnectionConfiguration().getTransportConfiguration();
	}

	private void assertTcp( String designator, String host, int port )
	{
		TransportConfiguration transport = apply( designator );
		Assert.assertEquals( transport.getTransportType(), TransportType.TcpClient, designator );
		TcpConfiguration tcp = (TcpConfiguration)transport;
		Assert.assertEquals( tcp.getAddressString(), host, designator );
		Assert.assertEquals( tcp.getPort(), port, designator );
	}

	@Test
	public void testCrcAddressWithPort()
	{
		assertTcp( "crcAddress=127.0.0.1:9000", "127.0.0.1", 9000 );
		assertTcp( "crcAddress = localhost:9001", "localhost", 9001 );
	}

	@Test
	public void testCrcAddressWithoutPortKeepsDefaultPort()
	{
		assertTcp( "crcAddress=127.0.0.1", "127.0.0.1", TcpConfiguration.DEFAULT_PORT );
	}

	@Test
	public void testCrcHostAndPortGivenSeparately()
	{
		assertTcp( "crcHost=localhost\ncrcPort=9002", "localhost", 9002 );
		assertTcp( "crcHost=localhost;crcPort=9003", "localhost", 9003 );
	}

	@Test
	public void testTcpUrl()
	{
		assertTcp( "tcp://127.0.0.1:9004", "127.0.0.1", 9004 );
		assertTcp( "tcp://localhost", "localhost", TcpConfiguration.DEFAULT_PORT );
	}

	@Test
	public void testConnectionType()
	{
		Assert.assertEquals( apply("connection=jvm").getTransportType(), TransportType.JVM );
		Assert.assertEquals( apply("jvm://").getTransportType(), TransportType.JVM );
		Assert.assertEquals( apply("connection=tcp").getTransportType(), TransportType.TcpClient );
	}

	@Test
	public void testUnknownSettingsAreIgnored()
	{
		// designators written for other RTIs must not stop us connecting
		TransportType before = apply( null ).getTransportType();
		Assert.assertEquals( apply("").getTransportType(), before );
		Assert.assertEquals( apply("thread://").getTransportType(), before );
		Assert.assertEquals( apply("someOtherRti.setting=42").getTransportType(), before );
		Assert.assertEquals( apply("gibberish").getTransportType(), before );
	}

	@Test(expectedExceptions=JConfigurationException.class)
	public void testInvalidPort()
	{
		apply( "crcAddress=localhost:notaport" );
	}
}
