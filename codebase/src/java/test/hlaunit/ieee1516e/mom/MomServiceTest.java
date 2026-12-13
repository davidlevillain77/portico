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
package hlaunit.ieee1516e.mom;

import static hlaunit.ieee1516e.common.TypeFactory.*;

import java.util.HashMap;
import java.util.Map;

import hla.rti1516e.AttributeHandleValueMap;
import hla.rti1516e.RtiFactoryFactory;
import hla.rti1516e.ResignAction;
import hla.rti1516e.encoding.EncoderFactory;
import hla.rti1516e.encoding.HLAinteger32BE;
import hla.rti1516e.encoding.HLAunicodeString;
import hla.rti1516e.exceptions.AttributeNotOwned;
import hla.rti1516e.exceptions.FederateNotExecutionMember;
import hlaunit.ieee1516e.common.Abstract1516eTest;
import hlaunit.ieee1516e.common.TestFederate;
import hlaunit.ieee1516e.common.TestInteraction;
import hlaunit.ieee1516e.common.TestObject;

import org.portico.impl.hla1516e.types.HLA1516eHandle;
import org.portico.impl.hla1516e.types.encoding.HLA1516eBoolean;
import org.portico.impl.hla1516e.types.time.DoubleTime;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The MOM interactions that act on a federate (IEEE 1516.1-2010, clause 11):
 * <code>HLAmanager.HLAfederate.HLAservice</code>, which has the RTI invoke a service on behalf
 * of a federate, and <code>HLAmanager.HLAfederate.HLAadjust</code>.
 * <p/>
 * The default federate is the manager: it sends the interactions. The second federate is the
 * one they are about.
 */
@Test(singleThreaded=true, groups={"MomServiceTest", "mom"})
public class MomServiceTest extends Abstract1516eTest
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final String SERVICE = "HLAmanager.HLAfederate.HLAservice.";
	private static final String ADJUST = "HLAmanager.HLAfederate.HLAadjust.";
	private static final String MOM_EXCEPTION = "HLAmanager.HLAfederate.HLAreport.HLAreportMOMexception";

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private TestFederate secondFederate;
	private EncoderFactory encoders;
	private int aa;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@BeforeClass(alwaysRun=true)
	public void beforeClass()
	{
		super.beforeClass();
		secondFederate = new TestFederate( "secondFederate", this );
		try
		{
			this.encoders = RtiFactoryFactory.getRtiFactory().getEncoderFactory();
		}
		catch( Exception e )
		{
			Assert.fail( "Could not create encoder factory " + e.getMessage(), e );
		}
	}

	@BeforeMethod(alwaysRun=true)
	public void beforeMethod()
	{
		defaultFederate.quickCreate();
		defaultFederate.quickJoin();
		secondFederate.quickJoin();
		aa = defaultFederate.quickACHandle( "ObjectRoot.A", "aa" );
		defaultFederate.quickSubscribe( MOM_EXCEPTION );
	}

	@AfterMethod(alwaysRun=true)
	public void afterMethod()
	{
		secondFederate.quickResignTolerant( ResignAction.DELETE_OBJECTS_THEN_DIVEST );
		defaultFederate.quickResignTolerant( ResignAction.DELETE_OBJECTS_THEN_DIVEST );
		defaultFederate.quickDestroy();
	}

	@AfterClass(alwaysRun=true)
	public void afterClass()
	{
		super.afterClass();
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Helpers  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private byte[] handle( int handle )
	{
		return new HLA1516eHandle( handle ).getBytes();
	}

	/** A list of handles: the count, then the handles */
	private byte[] handles( int... handles )
	{
		byte[] bytes = new byte[4 + handles.length*HLA1516eHandle.EncodedLength];
		bytes[3] = (byte)handles.length;
		for( int i = 0; i < handles.length; i++ )
			System.arraycopy( handle(handles[i]), 0, bytes, 4 + i*HLA1516eHandle.EncodedLength, HLA1516eHandle.EncodedLength );
		return bytes;
	}

	private byte[] integer( int value )
	{
		return encoders.createHLAinteger32BE( value ).toByteArray();
	}

	private byte[] flag( boolean value )
	{
		return new HLA1516eBoolean( value ).toByteArray();
	}

	private byte[] time( double value )
	{
		return new DoubleTime( value ).toByteArray();
	}

	private byte[] string( String value )
	{
		return encoders.createHLAunicodeString( value ).toByteArray();
	}

	/**
	 * Have the default federate send a MOM interaction about the second federate.
	 * 
	 * @param parameters name, value, name, value...
	 */
	private void send( String interaction, Object... parameters )
	{
		Map<String,byte[]> values = new HashMap<>();
		values.put( "HLAfederate", handle(secondFederate.federateHandle) );
		for( int i = 0; i < parameters.length; i += 2 )
			values.put( (String)parameters[i], (byte[])parameters[i+1] );

		defaultFederate.quickPublish( interaction );
		defaultFederate.quickSend( interaction, values, null );
	}

	/** Let the second federate process what the RTI sent it */
	private void letSecondFederateWork()
	{
		for( int i = 0; i < 5; i++ )
		{
			secondFederate.quickTick();
			defaultFederate.quickTick();
		}
	}

	private String text( byte[] value ) throws Exception
	{
		HLAunicodeString string = encoders.createHLAunicodeString();
		string.decode( value );
		return string.getValue();
	}

	private int number( byte[] value ) throws Exception
	{
		HLAinteger32BE integer = encoders.createHLAinteger32BE();
		integer.decode( value );
		return integer.getValue();
	}

	/** Wait for the HLAreportMOMexception the default federate should get, and check what it is about */
	private String waitForMomException( String service ) throws Exception
	{
		TestInteraction report = defaultFederate.fedamb.waitForROInteraction( MOM_EXCEPTION );
		Map<String,byte[]> parameters = report.getParametersNamed( defaultFederate.rtiamb );
		Assert.assertEquals( HLA1516eHandle.decode(parameters.get("HLAfederate")), defaultFederate.federateHandle );
		Assert.assertTrue( text(parameters.get("HLAservice")).endsWith(service), text(parameters.get("HLAservice")) );
		return text( parameters.get("HLAexception") );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  HLAservice  //////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testSubscribeAndPublishOnBehalfOfFederate() throws Exception
	{
		int classA = defaultFederate.quickOCHandle( "ObjectRoot.A" );
		int classX = defaultFederate.quickICHandle( "InteractionRoot.X" );

		// subscribed on its behalf, the second federate discovers objects and gets their updates
		send( SERVICE+"HLAsubscribeObjectClassAttributes",
		      "HLAobjectClass", handle(classA), "HLAattributeList", handles(aa), "HLAactive", flag(true) );
		letSecondFederateWork();

		defaultFederate.quickPublish( "ObjectRoot.A", "aa" );
		int theObject = defaultFederate.quickRegister( "ObjectRoot.A" );
		secondFederate.fedamb.waitForDiscovery( theObject );
		defaultFederate.quickReflect( theObject, "aa" );
		secondFederate.fedamb.waitForUpdate( theObject );

		// published on its behalf, it can send interactions
		send( SERVICE+"HLApublishInteractionClass", "HLAinteractionClass", handle(classX) );
		letSecondFederateWork();
		defaultFederate.quickSubscribe( "InteractionRoot.X" );
		secondFederate.quickSend( "InteractionRoot.X" );
		defaultFederate.fedamb.waitForROInteraction( classX );

		// and unsubscribed on its behalf, it gets nothing any more
		send( SERVICE+"HLAunsubscribeObjectClassAttributes",
		      "HLAobjectClass", handle(classA), "HLAattributeList", handles() );
		letSecondFederateWork();
		defaultFederate.quickReflect( theObject, "aa" );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );
	}

	@Test
	public void testTimeManagementOnBehalfOfFederate() throws Exception
	{
		send( SERVICE+"HLAenableTimeConstrained" );
		secondFederate.fedamb.waitForConstrainedEnabled();

		send( SERVICE+"HLAenableTimeRegulation", "HLAlookahead", time(1.0) );
		secondFederate.fedamb.waitForRegulatingEnabled();

		send( SERVICE+"HLAtimeAdvanceRequest", "HLAtimeStamp", time(10.0) );
		secondFederate.fedamb.waitForTimeAdvance( 10.0 );
		Assert.assertEquals( fromTime(secondFederate.rtiamb.queryLogicalTime()), 10.0 );

		send( SERVICE+"HLAmodifyLookahead", "HLAlookahead", time(2.0) );
		letSecondFederateWork();
		Assert.assertEquals( fromInterval(secondFederate.rtiamb.queryLookahead()), 2.0 );
	}

	@Test
	public void testSynchronizationPointAchievedOnBehalfOfFederate() throws Exception
	{
		defaultFederate.quickAnnounce( "MomSyncPoint", new byte[0] );
		secondFederate.fedamb.waitForSyncAnnounce( "MomSyncPoint" );
		defaultFederate.rtiamb.synchronizationPointAchieved( "MomSyncPoint" );
		defaultFederate.fedamb.waitForSynchronizedTimeout( "MomSyncPoint" );

		send( SERVICE+"HLAsynchronizationPointAchieved", "HLAlabel", string("MomSyncPoint") );
		letSecondFederateWork();
		defaultFederate.fedamb.waitForSynchronized( "MomSyncPoint" );
	}

	@Test
	public void testDeleteObjectInstanceOnBehalfOfFederate() throws Exception
	{
		secondFederate.quickPublish( "ObjectRoot.A", "aa" );
		defaultFederate.quickSubscribe( "ObjectRoot.A", "aa" );
		int theObject = secondFederate.quickRegister( "ObjectRoot.A" );
		defaultFederate.fedamb.waitForDiscovery( theObject );

		// neither a tag nor a time stamp has to be given
		send( SERVICE+"HLAdeleteObjectInstance", "HLAobjectInstance", handle(theObject) );
		letSecondFederateWork();
		defaultFederate.fedamb.waitForRORemoval( theObject );
	}

	@Test
	public void testResignOnBehalfOfFederate() throws Exception
	{
		send( SERVICE+"HLAresignFederationExecution", "HLAresignAction", integer(6) );
		letSecondFederateWork();

		try
		{
			secondFederate.rtiamb.queryLogicalTime();
			Assert.fail( "The federate is still joined after it was resigned through the MOM" );
		}
		catch( FederateNotExecutionMember expected )
		{
		}

		// it can join again
		secondFederate.quickJoin();
	}

	@Test
	public void testServiceFailureIsReported() throws Exception
	{
		// the federate concerned refuses: it isn't time regulating
		send( SERVICE+"HLAdisableTimeRegulation" );
		letSecondFederateWork();
		String exception = waitForMomException( "HLAdisableTimeRegulation" );
		Assert.assertTrue( exception.contains("TimeRegulation"), exception );

		// the RTI refuses: it doesn't offer the service at all
		send( SERVICE+"HLAchangeInteractionOrderType",
		      "HLAinteractionClass", handle(defaultFederate.quickICHandle("InteractionRoot.X")),
		      "HLAsendOrder", integer(0) );
		exception = waitForMomException( "HLAchangeInteractionOrderType" );
		Assert.assertTrue( exception.contains("not supported"), exception );

		// a parameter is missing
		send( SERVICE+"HLAtimeAdvanceRequest" );
		letSecondFederateWork();
		waitForMomException( "HLAtimeAdvanceRequest" );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  HLAadjust  ///////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testModifyAttributeState() throws Exception
	{
		defaultFederate.quickPublish( "ObjectRoot.A", "aa" );
		defaultFederate.quickSubscribe( "ObjectRoot.A", "aa" );
		secondFederate.quickPublish( "ObjectRoot.A", "aa" );
		int theObject = secondFederate.quickRegister( "ObjectRoot.A" );
		defaultFederate.fedamb.waitForDiscovery( theObject );

		// take the attribute away from the second federate...
		send( ADJUST+"HLAmodifyAttributeState",
		      "HLAobjectInstance", handle(theObject), "HLAattribute", handle(aa), "HLAattributeState", integer(0) );
		letSecondFederateWork();
		Assert.assertFalse( secondFederate.rtiamb.isAttributeOwnedByFederate(getObjectHandle(theObject),getAttributeHandle(aa)) );

		AttributeHandleValueMap values = newAttributeMap();
		values.put( getAttributeHandle(aa), "value".getBytes() );
		try
		{
			secondFederate.rtiamb.updateAttributeValues( getObjectHandle(theObject), values, new byte[0] );
			Assert.fail( "Updated an attribute that was taken away through the MOM" );
		}
		catch( AttributeNotOwned expected )
		{
		}

		// ...and give it back
		send( ADJUST+"HLAmodifyAttributeState",
		      "HLAobjectInstance", handle(theObject), "HLAattribute", handle(aa), "HLAattributeState", integer(1) );
		letSecondFederateWork();
		Assert.assertTrue( secondFederate.rtiamb.isAttributeOwnedByFederate(getObjectHandle(theObject),getAttributeHandle(aa)) );
		secondFederate.rtiamb.updateAttributeValues( getObjectHandle(theObject), values, new byte[0] );
		defaultFederate.fedamb.waitForUpdate( theObject );
	}

	@Test
	public void testSetTiming() throws Exception
	{
		// find the MOM object of the second federate
		int federateClass = defaultFederate.quickOCHandle( "HLAmanager.HLAfederate" );
		int handleAttribute = defaultFederate.quickACHandle( "HLAmanager.HLAfederate", "HLAfederateHandle" );
		int stateAttribute = defaultFederate.quickACHandle( "HLAmanager.HLAfederate", "HLAfederateState" );
		int timeStateAttribute = defaultFederate.quickACHandle( "HLAmanager.HLAfederate", "HLAtimeManagerState" );
		defaultFederate.quickSubscribe( federateClass, handleAttribute, stateAttribute, timeStateAttribute );
		for( int i = 0; i < 10; i++ )
			defaultFederate.quickTick();

		int theObject = -1;
		for( TestObject candidate : defaultFederate.fedamb.getInstances().values() )
		{
			byte[] value = candidate.getAttributeValue( handleAttribute );
			if( value != null && HLA1516eHandle.decode(value) == secondFederate.federateHandle )
				theObject = candidate.getHandle();
		}
		Assert.assertTrue( theObject != -1, "The MOM object of the second federate was not found" );

		// its state: active, time granted
		TestObject momObject = defaultFederate.fedamb.getInstances().get( theObject );
		Assert.assertEquals( number(momObject.getAttributeValue(stateAttribute)), 1 );
		Assert.assertEquals( number(momObject.getAttributeValue(timeStateAttribute)), 0 );

		// once what was sent at discovery has been seen, nothing more comes on its own...
		updatedWithin( theObject, 100 );
		defaultFederate.fedamb.waitForUpdateTimeout( theObject );

		// ...until periodic reports are asked for
		send( ADJUST+"HLAsetTiming", "HLAreportPeriod", integer(1) );
		Assert.assertTrue( updatedWithin(theObject,4000), "No periodic report" );
		Assert.assertTrue( updatedWithin(theObject,4000), "No second periodic report" );

		// and they stop with a period of 0
		send( ADJUST+"HLAsetTiming", "HLAreportPeriod", integer(0) );
		for( int i = 0; i < 5; i++ )
			defaultFederate.quickTick();
		updatedWithin( theObject, 100 );
		Assert.assertFalse( updatedWithin(theObject,2500), "Periodic reports went on" );
	}

	private boolean updatedWithin( int theObject, long millis )
	{
		long end = System.currentTimeMillis() + millis;
		while( System.currentTimeMillis() < end )
		{
			try
			{
				defaultFederate.fedamb.waitForUpdate( theObject );
				return true;
			}
			catch( RuntimeException timeout )
			{
				// not yet
			}
		}

		return false;
	}

	@Test
	public void testSetSwitches() throws Exception
	{
		// the switches are for things the RTI doesn't do: they can't be enabled
		send( ADJUST+"HLAsetSwitches",
		      "HLAconveyRegionDesignatorSets", integer(0), "HLAconveyProducingFederate", integer(1) );
		String exception = waitForMomException( "HLAsetSwitches" );
		Assert.assertTrue( exception.contains("HLAconveyProducingFederate"), exception );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
