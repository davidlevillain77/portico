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
package hlaunit.ieee1516e.ownership;

import static hlaunit.ieee1516e.common.TestFederateAmbassador.*;
import static hlaunit.ieee1516e.common.TypeFactory.*;

import hla.rti1516e.AttributeHandleSet;
import hla.rti1516e.AttributeHandleValueMap;
import hla.rti1516e.ObjectInstanceHandle;
import hla.rti1516e.ResignAction;
import hla.rti1516e.exceptions.AttributeAcquisitionWasNotRequested;
import hla.rti1516e.exceptions.AttributeAlreadyBeingAcquired;
import hla.rti1516e.exceptions.AttributeAlreadyBeingDivested;
import hla.rti1516e.exceptions.AttributeDivestitureWasNotRequested;
import hla.rti1516e.exceptions.AttributeNotOwned;
import hla.rti1516e.exceptions.AttributeNotPublished;
import hla.rti1516e.exceptions.FederateOwnsAttributes;
import hla.rti1516e.exceptions.NoAcquisitionPending;
import hlaunit.ieee1516e.common.Abstract1516eTest;
import hlaunit.ieee1516e.common.TestFederate;
import hlaunit.ieee1516e.common.TestFederateAmbassador.OwnershipEvent;

import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The ownership management services (IEEE 1516.1-2010, clause 7): handing attributes of an
 * object over from one federate to another, in each of the ways the standard provides.
 */
@Test(singleThreaded=true, groups={"OwnershipTest", "ownershipManagement"})
public class OwnershipTest extends Abstract1516eTest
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
	private int theObject;
	private ObjectInstanceHandle object;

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
	public void beforeMethod()
	{
		defaultFederate.quickCreate();
		defaultFederate.quickJoin();
		secondFederate.quickJoin();
		thirdFederate.quickJoin();

		aa = defaultFederate.quickACHandle( "ObjectRoot.A", "aa" );
		ab = defaultFederate.quickACHandle( "ObjectRoot.A", "ab" );
		ac = defaultFederate.quickACHandle( "ObjectRoot.A", "ac" );

		// the default federate owns the object, the second one can take it over,
		// the third one only watches
		defaultFederate.quickPublish( "ObjectRoot.A", "aa", "ab", "ac" );
		secondFederate.quickPublish( "ObjectRoot.A", "aa", "ab", "ac" );
		secondFederate.quickSubscribe( "ObjectRoot.A", "aa", "ab", "ac" );
		thirdFederate.quickSubscribe( "ObjectRoot.A", "aa", "ab", "ac" );
		
		theObject = defaultFederate.quickRegister( "ObjectRoot.A" );
		object = getObjectHandle( theObject );
		secondFederate.fedamb.waitForDiscovery( theObject );
		thirdFederate.fedamb.waitForDiscovery( theObject );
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

	private AttributeHandleSet set( int... attributes )
	{
		return newAttributeSet( attributes );
	}

	private boolean owns( TestFederate federate, int attribute ) throws Exception
	{
		return federate.rtiamb.isAttributeOwnedByFederate( object, getAttributeHandle(attribute) );
	}

	private void update( TestFederate federate, int attribute ) throws Exception
	{
		AttributeHandleValueMap values = newAttributeMap();
		values.put( getAttributeHandle(attribute), "value".getBytes() );
		federate.rtiamb.updateAttributeValues( object, values, new byte[0] );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Unconditional divestiture  ///////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testUnconditionalDivestThenAcquire() throws Exception
	{
		Assert.assertTrue( owns(defaultFederate,aa) );
		defaultFederate.rtiamb.unconditionalAttributeOwnershipDivestiture( object, set(aa) );

		// the owner lets go at once, and can't update the attribute any longer
		Assert.assertFalse( owns(defaultFederate,aa) );
		Assert.assertTrue( owns(defaultFederate,ab) );
		try
		{
			update( defaultFederate, aa );
			Assert.fail( "Updated an attribute that was divested" );
		}
		catch( AttributeNotOwned expected )
		{
		}

		// the attribute is unowned and offered to the federate that could own it
		secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, aa );
		thirdFederate.fedamb.waitForOwnershipTimeout( ASSUMPTION, theObject );
		thirdFederate.rtiamb.queryAttributeOwnership( object, getAttributeHandle(aa) );
		thirdFederate.fedamb.waitForOwnership( NOT_OWNED, theObject, aa );

		// taking an unowned attribute is immediate
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), "mine".getBytes() );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
		Assert.assertTrue( owns(secondFederate,aa) );
		
		thirdFederate.rtiamb.queryAttributeOwnership( object, getAttributeHandle(aa) );
		OwnershipEvent answer = thirdFederate.fedamb.waitForOwnership( OWNER, theObject, aa );
		Assert.assertEquals( answer.owner, secondFederate.federateHandle );

		// and the new owner's updates reach the others
		update( secondFederate, aa );
		thirdFederate.fedamb.waitForUpdate( theObject );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Acquisition from an owner  ///////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testAcquisitionReleasedWithDivestIfWanted() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), "please".getBytes() );
		
		// the owner is asked, with the tag of the federate that wants the attribute
		OwnershipEvent request = defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		Assert.assertEquals( new String(request.tag), "please" );
		Assert.assertTrue( owns(defaultFederate,aa) );
		
		// it offers two attributes; only the wanted one goes
		AttributeHandleSet divested =
			defaultFederate.rtiamb.attributeOwnershipDivestitureIfWanted( object, set(aa,ab) );
		Assert.assertEquals( divested, set(aa) );
		Assert.assertFalse( owns(defaultFederate,aa) );
		Assert.assertTrue( owns(defaultFederate,ab) );

		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
		Assert.assertTrue( owns(secondFederate,aa) );
		Assert.assertFalse( owns(secondFederate,ab) );
	}

	@Test
	public void testAcquisitionReleasedWithUnconditionalDivest() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa,ab), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa, ab );
		
		defaultFederate.rtiamb.unconditionalAttributeOwnershipDivestiture( object, set(aa,ab) );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa, ab );
		// it went straight to the federate that was waiting: nothing to offer around
		secondFederate.fedamb.waitForOwnershipTimeout( ASSUMPTION, theObject );
		Assert.assertTrue( owns(secondFederate,aa) );
		Assert.assertTrue( owns(secondFederate,ab) );
	}

	@Test
	public void testCancelAcquisition() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		
		secondFederate.rtiamb.cancelAttributeOwnershipAcquisition( object, set(aa) );
		secondFederate.fedamb.waitForOwnership( CANCELLED, theObject, aa );
		
		// nobody wants it any longer
		AttributeHandleSet divested =
			defaultFederate.rtiamb.attributeOwnershipDivestitureIfWanted( object, set(aa) );
		Assert.assertTrue( divested.isEmpty() );
		Assert.assertTrue( owns(defaultFederate,aa) );
		
		try
		{
			secondFederate.rtiamb.cancelAttributeOwnershipAcquisition( object, set(aa) );
			Assert.fail( "Cancelled an acquisition that wasn't pending" );
		}
		catch( AttributeAcquisitionWasNotRequested expected )
		{
		}
	}

	@Test
	public void testReleaseDeniedLeavesTheAcquisitionPending() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		defaultFederate.rtiamb.attributeOwnershipReleaseDenied( object, set(aa) );
		Assert.assertTrue( owns(defaultFederate,aa) );
		
		// the acquisition is still there when the owner changes its mind
		AttributeHandleSet divested =
			defaultFederate.rtiamb.attributeOwnershipDivestitureIfWanted( object, set(aa) );
		Assert.assertEquals( divested, set(aa) );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Acquisition if available  ////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testAcquisitionIfAvailable() throws Exception
	{
		// owned and not on offer: unavailable, and the owner isn't bothered
		secondFederate.rtiamb.attributeOwnershipAcquisitionIfAvailable( object, set(aa) );
		secondFederate.fedamb.waitForOwnership( UNAVAILABLE, theObject, aa );
		defaultFederate.fedamb.waitForOwnershipTimeout( RELEASE, theObject );
		Assert.assertTrue( owns(defaultFederate,aa) );
		
		// one unowned, one owned: the federate gets the first and is refused the second
		defaultFederate.rtiamb.unconditionalAttributeOwnershipDivestiture( object, set(ab) );
		secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, ab );
		secondFederate.rtiamb.attributeOwnershipAcquisitionIfAvailable( object, set(aa,ab) );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, ab );
		secondFederate.fedamb.waitForOwnership( UNAVAILABLE, theObject, aa );
		Assert.assertTrue( owns(secondFederate,ab) );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Negotiated divestiture  //////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testNegotiatedDivest() throws Exception
	{
		defaultFederate.rtiamb.negotiatedAttributeOwnershipDivestiture( object, set(aa), "take it".getBytes() );
		
		// the owner keeps the attribute while it is on offer
		Assert.assertTrue( owns(defaultFederate,aa) );
		update( defaultFederate, aa );
		OwnershipEvent offer = secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, aa );
		Assert.assertEquals( new String(offer.tag), "take it" );
		
		try
		{
			defaultFederate.rtiamb.negotiatedAttributeOwnershipDivestiture( object, set(aa), new byte[0] );
			Assert.fail( "Divested an attribute twice" );
		}
		catch( AttributeAlreadyBeingDivested expected )
		{
		}
		
		// nobody has asked for it yet
		try
		{
			defaultFederate.rtiamb.confirmDivestiture( object, set(aa), new byte[0] );
			Assert.fail( "Confirmed a divestiture nobody was waiting for" );
		}
		catch( NoAcquisitionPending expected )
		{
		}
		
		// somebody takes the offer: the owner has to confirm
		secondFederate.rtiamb.attributeOwnershipAcquisitionIfAvailable( object, set(aa) );
		defaultFederate.fedamb.waitForOwnership( CONFIRM, theObject, aa );
		Assert.assertTrue( owns(defaultFederate,aa) );
		try
		{
			secondFederate.rtiamb.attributeOwnershipAcquisitionIfAvailable( object, set(aa) );
			Assert.fail( "Acquired an attribute twice" );
		}
		catch( AttributeAlreadyBeingAcquired expected )
		{
		}
		
		defaultFederate.rtiamb.confirmDivestiture( object, set(aa), new byte[0] );
		Assert.assertFalse( owns(defaultFederate,aa) );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
		Assert.assertTrue( owns(secondFederate,aa) );
	}

	@Test
	public void testNegotiatedDivestOfAnAttributeAlreadyWanted() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		
		// offering what somebody already waits for goes straight to the confirmation
		defaultFederate.rtiamb.negotiatedAttributeOwnershipDivestiture( object, set(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( CONFIRM, theObject, aa );
		defaultFederate.rtiamb.confirmDivestiture( object, set(aa), new byte[0] );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
	}

	@Test
	public void testCancelNegotiatedDivest() throws Exception
	{
		defaultFederate.rtiamb.negotiatedAttributeOwnershipDivestiture( object, set(aa), new byte[0] );
		secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, aa );
		defaultFederate.rtiamb.cancelNegotiatedAttributeOwnershipDivestiture( object, set(aa) );
		
		// the offer is gone
		secondFederate.rtiamb.attributeOwnershipAcquisitionIfAvailable( object, set(aa) );
		secondFederate.fedamb.waitForOwnership( UNAVAILABLE, theObject, aa );
		Assert.assertTrue( owns(defaultFederate,aa) );
		
		try
		{
			defaultFederate.rtiamb.cancelNegotiatedAttributeOwnershipDivestiture( object, set(aa) );
			Assert.fail( "Cancelled a divestiture that wasn't requested" );
		}
		catch( AttributeDivestitureWasNotRequested expected )
		{
		}
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Resignation  /////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testResignHandsAttributesToTheWaitingFederate() throws Exception
	{
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		
		defaultFederate.quickResign( ResignAction.UNCONDITIONALLY_DIVEST_ATTRIBUTES );
		
		// the waiting federate gets what it asked for; the rest is unowned and offered
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
		Assert.assertTrue( owns(secondFederate,aa) );
		// (the privilege to delete the object goes the same way as any other attribute)
		int privilege = secondFederate.quickACHandle( "HLAobjectRoot", "HLAprivilegeToDeleteObject" );
		secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, ab, ac, privilege );
		thirdFederate.rtiamb.queryAttributeOwnership( object, getAttributeHandle(ab) );
		thirdFederate.fedamb.waitForOwnership( NOT_OWNED, theObject, ab );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Invalid requests  ////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testInvalidRequests() throws Exception
	{
		try
		{
			secondFederate.rtiamb.unconditionalAttributeOwnershipDivestiture( object, set(aa) );
			Assert.fail( "Divested an attribute owned by another federate" );
		}
		catch( AttributeNotOwned expected )
		{
		}

		try
		{
			secondFederate.rtiamb.attributeOwnershipDivestitureIfWanted( object, set(aa) );
			Assert.fail( "Divested an attribute owned by another federate" );
		}
		catch( AttributeNotOwned expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
			Assert.fail( "Acquired an attribute the federate already owns" );
		}
		catch( FederateOwnsAttributes expected )
		{
		}

		try
		{
			thirdFederate.rtiamb.attributeOwnershipAcquisition( object, set(aa), new byte[0] );
			Assert.fail( "Acquired an attribute the federate doesn't publish" );
		}
		catch( AttributeNotPublished | hla.rti1516e.exceptions.ObjectClassNotPublished expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.confirmDivestiture( object, set(aa), new byte[0] );
			Assert.fail( "Confirmed a divestiture that wasn't requested" );
		}
		catch( AttributeDivestitureWasNotRequested expected )
		{
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
