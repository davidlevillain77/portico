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
package hlaunit.ieee1516e.ddm;

import static hlaunit.ieee1516e.common.TestFederateAmbassador.*;
import static hlaunit.ieee1516e.common.TypeFactory.*;

import hla.rti1516e.AttributeHandleValueMap;
import hla.rti1516e.AttributeRegionAssociation;
import hla.rti1516e.AttributeSetRegionSetPairList;
import hla.rti1516e.DimensionHandle;
import hla.rti1516e.DimensionHandleSet;
import hla.rti1516e.InteractionClassHandle;
import hla.rti1516e.ObjectClassHandle;
import hla.rti1516e.RangeBounds;
import hla.rti1516e.RegionHandle;
import hla.rti1516e.RegionHandleSet;
import hla.rti1516e.ResignAction;
import hla.rti1516e.exceptions.InvalidRangeBound;
import hla.rti1516e.exceptions.InvalidRegion;
import hla.rti1516e.exceptions.InvalidRegionContext;
import hla.rti1516e.exceptions.NameNotFound;
import hla.rti1516e.exceptions.RegionDoesNotContainSpecifiedDimension;
import hla.rti1516e.exceptions.RegionInUseForUpdateOrSubscription;
import hlaunit.ieee1516e.common.Abstract1516eTest;
import hlaunit.ieee1516e.common.TestFederate;
import hlaunit.ieee1516e.common.TestFederateAmbassador.SaveRestoreEvent;

import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Data distribution management (IEEE 1516.1-2010, clause 9): regions, and what gets through
 * when updates, interactions and subscriptions are made with regions.
 * <p/>
 * The default federate sends, the second federate subscribes with regions and the third one
 * subscribes without, as a witness that things are sent at all.
 */
@Test(singleThreaded=true, groups={"DdmTest", "ddm"})
public class DdmTest extends Abstract1516eTest
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private TestFederate secondFederate;
	private TestFederate thirdFederate;

	private int aa, ab, ac;
	private ObjectClassHandle classA;
	private InteractionClassHandle classX;
	private int xHandle;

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
		thirdFederate = new TestFederate( "thirdFederate", this );
	}

	@BeforeMethod(alwaysRun=true)
	public void beforeMethod() throws Exception
	{
		defaultFederate.quickCreate();
		defaultFederate.quickJoin();
		secondFederate.quickJoin();
		thirdFederate.quickJoin();

		aa = defaultFederate.quickACHandle( "ObjectRoot.A", "aa" );
		ab = defaultFederate.quickACHandle( "ObjectRoot.A", "ab" );
		ac = defaultFederate.quickACHandle( "ObjectRoot.A", "ac" );
		classA = getObjectClassHandle( defaultFederate.quickOCHandle("ObjectRoot.A") );
		xHandle = defaultFederate.quickICHandle( "InteractionRoot.X" );
		classX = getInteractionHandle( xHandle );

		defaultFederate.quickPublish( "ObjectRoot.A", "aa", "ab", "ac" );
		defaultFederate.rtiamb.publishInteractionClass( classX );
		thirdFederate.quickSubscribe( "ObjectRoot.A", "aa", "ab", "ac" );
		thirdFederate.rtiamb.subscribeInteractionClass( classX );
	}

	@AfterMethod(alwaysRun=true)
	public void afterMethod()
	{
		thirdFederate.quickResignTolerant( ResignAction.DELETE_OBJECTS_THEN_DIVEST );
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
	private DimensionHandle dimension( TestFederate federate, String name ) throws Exception
	{
		return federate.rtiamb.getDimensionHandle( name );
	}

	/** Create a region with the Sector dimension only, committed with the given bounds */
	private RegionHandle sector( TestFederate federate, long lower, long upper ) throws Exception
	{
		DimensionHandleSet dimensions = federate.rtiamb.getDimensionHandleSetFactory().create();
		dimensions.add( dimension(federate,"Sector") );
		RegionHandle region = federate.rtiamb.createRegion( dimensions );
		federate.rtiamb.setRangeBounds( region, dimension(federate,"Sector"), new RangeBounds(lower,upper) );
		federate.rtiamb.commitRegionModifications( regions(federate,region) );
		return region;
	}

	private RegionHandleSet regions( TestFederate federate, RegionHandle... regions ) throws Exception
	{
		RegionHandleSet set = federate.rtiamb.getRegionHandleSetFactory().create();
		for( RegionHandle region : regions )
			set.add( region );
		return set;
	}

	/** The given attributes, with the given region */
	private AttributeSetRegionSetPairList pairs( TestFederate federate, RegionHandle region, int... attributes )
		throws Exception
	{
		AttributeSetRegionSetPairList list = federate.rtiamb.getAttributeSetRegionSetPairListFactory().create( 1 );
		list.add( new AttributeRegionAssociation(newAttributeSet(attributes),regions(federate,region)) );
		return list;
	}

	private void update( int theObject, String value, int... attributes ) throws Exception
	{
		AttributeHandleValueMap values = newAttributeMap();
		for( int attribute : attributes )
			values.put( getAttributeHandle(attribute), value.getBytes() );
		defaultFederate.rtiamb.updateAttributeValues( getObjectHandle(theObject), values, new byte[0] );
	}

	/** Register an object whose aa and ab attributes are updated in the given Sector range */
	private int registerInSector( long lower, long upper ) throws Exception
	{
		RegionHandle region = sector( defaultFederate, lower, upper );
		return getObjectHandle( defaultFederate.rtiamb.registerObjectInstanceWithRegions(
			classA, pairs(defaultFederate,region,aa,ab)) );
	}

	private String value( TestFederate federate, int theObject, int attribute )
	{
		byte[] value = federate.fedamb.getInstances().get( theObject ).getAttributeValue( attribute );
		return value == null ? null : new String( value );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Dimensions and Regions  //////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testDimensions() throws Exception
	{
		DimensionHandle sector = defaultFederate.rtiamb.getDimensionHandle( "Sector" );
		DimensionHandle altitude = defaultFederate.rtiamb.getDimensionHandle( "Altitude" );
		Assert.assertNotEquals( sector, altitude );
		Assert.assertEquals( defaultFederate.rtiamb.getDimensionName(sector), "Sector" );
		Assert.assertEquals( defaultFederate.rtiamb.getDimensionUpperBound(sector), 100 );
		Assert.assertEquals( defaultFederate.rtiamb.getDimensionUpperBound(altitude), 1000 );

		// every federate gives a dimension the same handle
		Assert.assertEquals( secondFederate.rtiamb.getDimensionHandle("Sector"), sector );

		try
		{
			defaultFederate.rtiamb.getDimensionHandle( "NoSuchDimension" );
			Assert.fail( "Got the handle of a dimension that doesn't exist" );
		}
		catch( NameNotFound expected )
		{
		}

		// the dimensions the object model gives the attributes and the interaction classes
		DimensionHandleSet available =
			defaultFederate.rtiamb.getAvailableDimensionsForClassAttribute( classA, getAttributeHandle(aa) );
		Assert.assertEquals( available.size(), 2 );
		Assert.assertTrue( available.contains(sector) && available.contains(altitude) );

		available = defaultFederate.rtiamb.getAvailableDimensionsForClassAttribute( classA, getAttributeHandle(ab) );
		Assert.assertEquals( available.size(), 1 );
		Assert.assertTrue( available.contains(sector) );

		available = defaultFederate.rtiamb.getAvailableDimensionsForClassAttribute( classA, getAttributeHandle(ac) );
		Assert.assertTrue( available.isEmpty() );

		available = defaultFederate.rtiamb.getAvailableDimensionsForInteractionClass( classX );
		Assert.assertEquals( available.size(), 2 );
	}

	@Test
	public void testRegions() throws Exception
	{
		DimensionHandle sector = dimension( defaultFederate, "Sector" );
		DimensionHandle altitude = dimension( defaultFederate, "Altitude" );
		DimensionHandleSet dimensions = defaultFederate.rtiamb.getDimensionHandleSetFactory().create();
		dimensions.add( sector );
		RegionHandle region = defaultFederate.rtiamb.createRegion( dimensions );

		// a new region spans its dimensions entirely
		Assert.assertEquals( defaultFederate.rtiamb.getDimensionHandleSet(region).size(), 1 );
		Assert.assertEquals( defaultFederate.rtiamb.getRangeBounds(region,sector), new RangeBounds(0,100) );

		defaultFederate.rtiamb.setRangeBounds( region, sector, new RangeBounds(10,20) );
		Assert.assertEquals( defaultFederate.rtiamb.getRangeBounds(region,sector), new RangeBounds(10,20) );

		try
		{
			defaultFederate.rtiamb.setRangeBounds( region, sector, new RangeBounds(10,101) );
			Assert.fail( "Set bounds beyond the upper bound of the dimension" );
		}
		catch( InvalidRangeBound expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.setRangeBounds( region, sector, new RangeBounds(20,20) );
			Assert.fail( "Set an empty range" );
		}
		catch( InvalidRangeBound expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.getRangeBounds( region, altitude );
			Assert.fail( "Got the bounds of a dimension the region doesn't have" );
		}
		catch( RegionDoesNotContainSpecifiedDimension expected )
		{
		}

		// a region belongs to the federate that created it
		try
		{
			secondFederate.rtiamb.getRangeBounds( region, sector );
			Assert.fail( "Used the region of another federate" );
		}
		catch( InvalidRegion expected )
		{
		}

		defaultFederate.rtiamb.deleteRegion( region );
		try
		{
			defaultFederate.rtiamb.commitRegionModifications( regions(defaultFederate,region) );
			Assert.fail( "Used a deleted region" );
		}
		catch( InvalidRegion expected )
		{
		}
	}

	@Test
	public void testRegionContext() throws Exception
	{
		DimensionHandleSet dimensions = secondFederate.rtiamb.getDimensionHandleSetFactory().create();
		dimensions.add( dimension(secondFederate,"Altitude") );
		RegionHandle altitude = secondFederate.rtiamb.createRegion( dimensions );
		RegionHandle sector = sector( secondFederate, 0, 10 );

		// ab is only available in the Sector dimension, ac in none
		try
		{
			secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,altitude,ab) );
			Assert.fail( "Subscribed to an attribute with a region it can't be used with" );
		}
		catch( InvalidRegionContext expected )
		{
		}

		try
		{
			secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,sector,ac) );
			Assert.fail( "Subscribed to an attribute with a region it can't be used with" );
		}
		catch( InvalidRegionContext expected )
		{
		}

		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,altitude,aa) );
		secondFederate.rtiamb.subscribeInteractionClassWithRegions( classX, regions(secondFederate,altitude,sector) );
	}

	@Test
	public void testDeleteRegionInUse() throws Exception
	{
		RegionHandle region = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,region,aa) );
		try
		{
			secondFederate.rtiamb.deleteRegion( region );
			Assert.fail( "Deleted a region that a subscription uses" );
		}
		catch( RegionInUseForUpdateOrSubscription expected )
		{
		}

		secondFederate.rtiamb.unsubscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,region,aa) );
		secondFederate.rtiamb.deleteRegion( region );

		// the same goes for the regions of an object's updates, as long as the object exists
		RegionHandle updateRegion = sector( defaultFederate, 0, 10 );
		int theObject = getObjectHandle( defaultFederate.rtiamb.registerObjectInstanceWithRegions(
			classA, pairs(defaultFederate,updateRegion,aa)) );
		try
		{
			defaultFederate.rtiamb.deleteRegion( updateRegion );
			Assert.fail( "Deleted a region that attribute updates use" );
		}
		catch( RegionInUseForUpdateOrSubscription expected )
		{
		}

		defaultFederate.rtiamb.deleteObjectInstance( getObjectHandle(theObject), new byte[0] );
		defaultFederate.rtiamb.deleteRegion( updateRegion );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Attribute Updates  ///////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testUpdateOutsideSubscriptionRegion() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );

		int theObject = registerInSector( 0, 10 );
		secondFederate.fedamb.waitForDiscovery( theObject );
		thirdFederate.fedamb.waitForDiscovery( theObject );

		// regions don't overlap: only the federate that subscribed without region gets it
		update( theObject, "first", aa, ab );
		thirdFederate.fedamb.waitForUpdate( theObject );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );
	}

	@Test
	public void testUpdateInsideSubscriptionRegion() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );

		// [59,70) and [50,60) overlap, [60,70) and [50,60) don't: the upper bound is excluded
		int inside = registerInSector( 59, 70 );
		int outside = registerInSector( 60, 70 );
		secondFederate.fedamb.waitForDiscovery( inside );
		secondFederate.fedamb.waitForDiscovery( outside );

		update( outside, "outside", aa, ab );
		update( inside, "inside", aa, ab );
		secondFederate.fedamb.waitForUpdate( inside );
		Assert.assertEquals( value(secondFederate,inside,aa), "inside" );
		secondFederate.fedamb.waitForUpdateTimeout( outside );
	}

	@Test
	public void testRegionChangeNeedsCommit() throws Exception
	{
		DimensionHandle sector = dimension( secondFederate, "Sector" );
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );

		int theObject = registerInSector( 0, 10 );
		secondFederate.fedamb.waitForDiscovery( theObject );

		// moving the region over the object's does nothing until the change is committed
		secondFederate.rtiamb.setRangeBounds( subscription, sector, new RangeBounds(5,60) );
		update( theObject, "before", aa, ab );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );

		secondFederate.rtiamb.commitRegionModifications( regions(secondFederate,subscription) );
		update( theObject, "after", aa, ab );
		secondFederate.fedamb.waitForUpdate( theObject );
		Assert.assertEquals( value(secondFederate,theObject,aa), "after" );
	}

	@Test
	public void testRegionsApplyPerAttribute() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );

		// aa is updated in a region out of reach, ab without region: everywhere
		int theObject = defaultFederate.quickRegister( "ObjectRoot.A" );
		RegionHandle region = sector( defaultFederate, 0, 10 );
		defaultFederate.rtiamb.associateRegionsForUpdates( getObjectHandle(theObject), pairs(defaultFederate,region,aa) );
		secondFederate.fedamb.waitForDiscovery( theObject );

		update( theObject, "value", aa, ab );
		secondFederate.fedamb.waitForUpdate( theObject );
		Assert.assertEquals( value(secondFederate,theObject,ab), "value" );
		Assert.assertNull( value(secondFederate,theObject,aa) );

		// without its region, aa is updated everywhere as well
		defaultFederate.rtiamb.unassociateRegionsForUpdates( getObjectHandle(theObject), pairs(defaultFederate,region,aa) );
		update( theObject, "again", aa, ab );
		secondFederate.fedamb.waitForUpdate( theObject );
		Assert.assertEquals( value(secondFederate,theObject,aa), "again" );
	}

	@Test
	public void testSubscriptionWithoutRegionLiftsTheLimit() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );

		int theObject = registerInSector( 0, 10 );
		secondFederate.fedamb.waitForDiscovery( theObject );
		update( theObject, "limited", aa, ab );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );

		secondFederate.quickSubscribe( "ObjectRoot.A", "aa", "ab" );
		update( theObject, "unlimited", aa, ab );
		secondFederate.fedamb.waitForUpdate( theObject );
		Assert.assertEquals( value(secondFederate,theObject,aa), "unlimited" );
	}

	@Test
	public void testUnsubscribeWithRegions() throws Exception
	{
		RegionHandle near = sector( secondFederate, 0, 10 );
		RegionHandle far = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,near,aa) );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,far,aa) );

		int theObject = registerInSector( 5, 6 );
		secondFederate.fedamb.waitForDiscovery( theObject );
		update( theObject, "both", aa );
		secondFederate.fedamb.waitForUpdate( theObject );

		// with the far region alone the object is out of reach
		secondFederate.rtiamb.unsubscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,near,aa) );
		update( theObject, "far", aa );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );
		Assert.assertEquals( value(secondFederate,theObject,aa), "both" );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Interactions  ////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testInteractionWithRegions() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeInteractionClassWithRegions( classX, regions(secondFederate,subscription) );

		// out of reach
		RegionHandle far = sector( defaultFederate, 0, 10 );
		defaultFederate.rtiamb.sendInteractionWithRegions( classX, newParameterMap(), regions(defaultFederate,far), new byte[0] );
		thirdFederate.fedamb.waitForROInteraction( xHandle );
		secondFederate.fedamb.waitForROInteractionTimeout( xHandle );

		// within reach
		RegionHandle near = sector( defaultFederate, 55, 56 );
		defaultFederate.rtiamb.sendInteractionWithRegions( classX, newParameterMap(), regions(defaultFederate,near), new byte[0] );
		secondFederate.fedamb.waitForROInteraction( xHandle );
		thirdFederate.fedamb.waitForROInteraction( xHandle );

		// sent without region: everywhere
		defaultFederate.rtiamb.sendInteraction( classX, newParameterMap(), new byte[0] );
		secondFederate.fedamb.waitForROInteraction( xHandle );
		thirdFederate.fedamb.waitForROInteraction( xHandle );
	}

	@Test
	public void testInteractionRegionsOnDifferentDimensions() throws Exception
	{
		// a region that only has the Altitude dimension...
		DimensionHandleSet dimensions = secondFederate.rtiamb.getDimensionHandleSetFactory().create();
		dimensions.add( dimension(secondFederate,"Altitude") );
		RegionHandle altitude = secondFederate.rtiamb.createRegion( dimensions );
		secondFederate.rtiamb.subscribeInteractionClassWithRegions( classX, regions(secondFederate,altitude) );

		// ...has nothing in common with one that only has the Sector dimension
		RegionHandle sector = sector( defaultFederate, 0, 100 );
		defaultFederate.rtiamb.sendInteractionWithRegions( classX, newParameterMap(), regions(defaultFederate,sector), new byte[0] );
		thirdFederate.fedamb.waitForROInteraction( xHandle );
		secondFederate.fedamb.waitForROInteractionTimeout( xHandle );
	}

	@Test
	public void testUnsubscribeInteractionWithRegions() throws Exception
	{
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeInteractionClassWithRegions( classX, regions(secondFederate,subscription) );
		secondFederate.rtiamb.unsubscribeInteractionClassWithRegions( classX, regions(secondFederate,subscription) );
		secondFederate.rtiamb.deleteRegion( subscription );

		defaultFederate.rtiamb.sendInteraction( classX, newParameterMap(), new byte[0] );
		thirdFederate.fedamb.waitForROInteraction( xHandle );
		secondFederate.fedamb.waitForROInteractionTimeout( xHandle );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Save and Restore  ////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testRegionsAreSavedAndRestored() throws Exception
	{
		TestFederate[] all = new TestFederate[]{ defaultFederate, secondFederate, thirdFederate };
		DimensionHandle sector = dimension( secondFederate, "Sector" );
		RegionHandle subscription = sector( secondFederate, 50, 60 );
		secondFederate.rtiamb.subscribeObjectClassAttributesWithRegions( classA, pairs(secondFederate,subscription,aa,ab) );
		int theObject = registerInSector( 0, 10 );
		secondFederate.fedamb.waitForDiscovery( theObject );

		// save
		defaultFederate.rtiamb.requestFederationSave( "regions" );
		for( TestFederate federate : all )
		{
			federate.fedamb.waitForSaveRestore( INITIATE_SAVE );
			federate.rtiamb.federateSaveBegun();
			federate.rtiamb.federateSaveComplete();
		}
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( SAVED );

		// after the save, the subscription region is moved over the object's
		secondFederate.rtiamb.setRangeBounds( subscription, sector, new RangeBounds(0,60) );
		secondFederate.rtiamb.commitRegionModifications( regions(secondFederate,subscription) );
		update( theObject, "moved", aa, ab );
		secondFederate.fedamb.waitForUpdate( theObject );

		// restore
		defaultFederate.rtiamb.requestFederationRestore( "regions" );
		defaultFederate.fedamb.waitForSaveRestore( RESTORE_ACCEPTED );
		for( TestFederate federate : all )
		{
			federate.fedamb.waitForSaveRestore( RESTORE_BEGUN );
			SaveRestoreEvent instruction = federate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
			federate.federateHandle = instruction.federateHandle;
		}
		for( TestFederate federate : all )
			federate.rtiamb.federateRestoreComplete();
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( RESTORED );

		// the region is back where it was
		Assert.assertEquals( secondFederate.rtiamb.getRangeBounds(subscription,sector), new RangeBounds(50,60) );
		update( theObject, "restored", aa, ab );
		thirdFederate.fedamb.waitForUpdate( theObject );
		secondFederate.fedamb.waitForUpdateTimeout( theObject );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
