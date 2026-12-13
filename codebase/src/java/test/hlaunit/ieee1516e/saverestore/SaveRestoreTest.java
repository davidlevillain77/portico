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
package hlaunit.ieee1516e.saverestore;

import static hlaunit.ieee1516e.common.TestFederateAmbassador.*;
import static hlaunit.ieee1516e.common.TypeFactory.*;

import hla.rti1516e.AttributeHandleValueMap;
import hla.rti1516e.ObjectInstanceHandle;
import hla.rti1516e.ResignAction;
import hla.rti1516e.RestoreFailureReason;
import hla.rti1516e.RestoreStatus;
import hla.rti1516e.SaveFailureReason;
import hla.rti1516e.SaveStatus;
import hla.rti1516e.exceptions.FederateHasNotBegunSave;
import hla.rti1516e.exceptions.LogicalTimeAlreadyPassed;
import hla.rti1516e.exceptions.ObjectInstanceNotKnown;
import hla.rti1516e.exceptions.RestoreInProgress;
import hla.rti1516e.exceptions.RestoreNotInProgress;
import hla.rti1516e.exceptions.RestoreNotRequested;
import hla.rti1516e.exceptions.SaveInProgress;
import hla.rti1516e.exceptions.SaveNotInProgress;
import hla.rti1516e.exceptions.SaveNotInitiated;
import hlaunit.ieee1516e.common.Abstract1516eTest;
import hlaunit.ieee1516e.common.TestFederate;
import hlaunit.ieee1516e.common.TestFederateAmbassador.OwnershipEvent;
import hlaunit.ieee1516e.common.TestFederateAmbassador.SaveRestoreEvent;

import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Federation save and restore (IEEE 1516.1-2010, 4.16 to 4.32): the exchanges between the
 * federates and the RTI, and what the federation looks like once a save has been restored.
 */
@Test(singleThreaded=true, groups={"SaveRestoreTest", "saveRestore"})
public class SaveRestoreTest extends Abstract1516eTest
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private TestFederate secondFederate;
	private TestFederate thirdFederate;
	private TestFederate[] all;
	
	private int aa, ab;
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
		all = new TestFederate[]{ defaultFederate, secondFederate, thirdFederate };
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

	///////////////////////////////////////////////////////////////////////////////////////
	///  Helpers  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private void update( TestFederate federate, ObjectInstanceHandle theObject ) throws Exception
	{
		AttributeHandleValueMap values = newAttributeMap();
		values.put( getAttributeHandle(aa), "value".getBytes() );
		federate.rtiamb.updateAttributeValues( theObject, values, new byte[0] );
	}

	/** Take the whole federation through a successful save */
	private void save( String label, TestFederate... federates ) throws Exception
	{
		federates[0].rtiamb.requestFederationSave( label );
		for( TestFederate federate : federates )
		{
			Assert.assertEquals( federate.fedamb.waitForSaveRestore(INITIATE_SAVE).label, label );
			federate.rtiamb.federateSaveBegun();
			federate.rtiamb.federateSaveComplete();
		}

		for( TestFederate federate : federates )
			federate.fedamb.waitForSaveRestore( SAVED );
	}

	/** Take the whole federation through a successful restore */
	private void restore( String label, TestFederate... federates ) throws Exception
	{
		federates[0].rtiamb.requestFederationRestore( label );
		Assert.assertEquals( federates[0].fedamb.waitForSaveRestore(RESTORE_ACCEPTED).label, label );
		for( TestFederate federate : federates )
		{
			federate.fedamb.waitForSaveRestore( RESTORE_BEGUN );
			SaveRestoreEvent instruction = federate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
			Assert.assertEquals( instruction.label, label );
			federate.federateHandle = instruction.federateHandle;
		}

		for( TestFederate federate : federates )
			federate.rtiamb.federateRestoreComplete();

		for( TestFederate federate : federates )
			federate.fedamb.waitForSaveRestore( RESTORED );
	}

	private boolean knows( TestFederate federate, ObjectInstanceHandle theObject ) throws Exception
	{
		try
		{
			federate.rtiamb.getObjectInstanceName( theObject );
			return true;
		}
		catch( ObjectInstanceNotKnown unknown )
		{
			return false;
		}
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Save  ////////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testSave() throws Exception
	{
		defaultFederate.rtiamb.queryFederationSaveStatus();
		SaveRestoreEvent answer = defaultFederate.fedamb.waitForSaveRestore( SAVE_STATUS );
		Assert.assertEquals( answer.status.size(), 3 );
		Assert.assertEquals( answer.status.get(secondFederate.federateHandle), SaveStatus.NO_SAVE_IN_PROGRESS );

		// everybody is told to save, the federate that asked included
		secondFederate.rtiamb.requestFederationSave( "save" );
		for( TestFederate federate : all )
		{
			SaveRestoreEvent instruction = federate.fedamb.waitForSaveRestore( INITIATE_SAVE );
			Assert.assertEquals( instruction.label, "save" );
			Assert.assertNull( instruction.time );
		}

		// from then on the federation is frozen
		try
		{
			update( defaultFederate, object );
			Assert.fail( "Updated an object during a save" );
		}
		catch( SaveInProgress expected )
		{
		}

		try
		{
			thirdFederate.rtiamb.requestFederationSave( "another" );
			Assert.fail( "Requested a save during a save" );
		}
		catch( SaveInProgress expected )
		{
		}

		// each federate saves at its own pace
		defaultFederate.rtiamb.federateSaveBegun();
		secondFederate.rtiamb.federateSaveBegun();
		secondFederate.rtiamb.federateSaveComplete();
		thirdFederate.rtiamb.queryFederationSaveStatus();
		answer = thirdFederate.fedamb.waitForSaveRestore( SAVE_STATUS );
		Assert.assertEquals( answer.status.get(defaultFederate.federateHandle), SaveStatus.FEDERATE_SAVING );
		Assert.assertEquals( answer.status.get(secondFederate.federateHandle), SaveStatus.FEDERATE_WAITING_FOR_FEDERATION_TO_SAVE );
		Assert.assertEquals( answer.status.get(thirdFederate.federateHandle), SaveStatus.FEDERATE_INSTRUCTED_TO_SAVE );

		// the federation is saved when the last one is done
		defaultFederate.rtiamb.federateSaveComplete();
		secondFederate.fedamb.waitForSaveRestoreTimeout( SAVED );
		thirdFederate.rtiamb.federateSaveBegun();
		thirdFederate.rtiamb.federateSaveComplete();
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( SAVED );

		// and life goes on
		update( defaultFederate, object );
		secondFederate.fedamb.waitForUpdate( theObject );
		defaultFederate.rtiamb.queryFederationSaveStatus();
		answer = defaultFederate.fedamb.waitForSaveRestore( SAVE_STATUS );
		Assert.assertEquals( answer.status.get(defaultFederate.federateHandle), SaveStatus.NO_SAVE_IN_PROGRESS );
	}

	@Test
	public void testSaveCallsOutOfTurn() throws Exception
	{
		try
		{
			defaultFederate.rtiamb.federateSaveBegun();
			Assert.fail( "Began a save nobody asked for" );
		}
		catch( SaveNotInitiated expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.abortFederationSave();
			Assert.fail( "Aborted a save nobody asked for" );
		}
		catch( SaveNotInProgress expected )
		{
		}

		defaultFederate.rtiamb.requestFederationSave( "save" );
		defaultFederate.fedamb.waitForSaveRestore( INITIATE_SAVE );
		try
		{
			defaultFederate.rtiamb.federateSaveComplete();
			Assert.fail( "Completed a save that was not begun" );
		}
		catch( FederateHasNotBegunSave expected )
		{
		}

		defaultFederate.rtiamb.federateSaveBegun();
		try
		{
			defaultFederate.rtiamb.federateSaveBegun();
			Assert.fail( "Began a save twice" );
		}
		catch( SaveNotInitiated expected )
		{
		}
	}

	@Test
	public void testSaveFailsWhenAFederateCannotSave() throws Exception
	{
		defaultFederate.rtiamb.requestFederationSave( "save" );
		for( TestFederate federate : all )
		{
			federate.fedamb.waitForSaveRestore( INITIATE_SAVE );
			federate.rtiamb.federateSaveBegun();
		}

		defaultFederate.rtiamb.federateSaveComplete();
		secondFederate.rtiamb.federateSaveNotComplete();
		thirdFederate.rtiamb.federateSaveComplete();
		for( TestFederate federate : all )
		{
			SaveRestoreEvent result = federate.fedamb.waitForSaveRestore( NOT_SAVED );
			Assert.assertEquals( result.reason, SaveFailureReason.FEDERATE_REPORTED_FAILURE_DURING_SAVE );
		}

		// nothing was kept under that label
		defaultFederate.rtiamb.requestFederationRestore( "save" );
		Assert.assertEquals( defaultFederate.fedamb.waitForSaveRestore(RESTORE_REFUSED).label, "save" );
		update( defaultFederate, object );
	}

	@Test
	public void testAbortSave() throws Exception
	{
		defaultFederate.rtiamb.requestFederationSave( "save" );
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( INITIATE_SAVE );

		defaultFederate.rtiamb.federateSaveBegun();
		thirdFederate.rtiamb.abortFederationSave();
		for( TestFederate federate : all )
		{
			SaveRestoreEvent result = federate.fedamb.waitForSaveRestore( NOT_SAVED );
			Assert.assertEquals( result.reason, SaveFailureReason.SAVE_ABORTED );
		}

		update( defaultFederate, object );
	}

	@Test
	public void testFederateResignsDuringSave() throws Exception
	{
		defaultFederate.rtiamb.requestFederationSave( "save" );
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( INITIATE_SAVE );

		thirdFederate.rtiamb.resignFederationExecution( ResignAction.NO_ACTION );
		for( TestFederate federate : new TestFederate[]{defaultFederate,secondFederate} )
		{
			SaveRestoreEvent result = federate.fedamb.waitForSaveRestore( NOT_SAVED );
			Assert.assertEquals( result.reason, SaveFailureReason.FEDERATE_RESIGNED_DURING_SAVE );
		}
	}

	@Test
	public void testSaveAtALogicalTime() throws Exception
	{
		defaultFederate.quickEnableRegulating( 1.0 );
		secondFederate.quickEnableRegulating( 1.0 );
		defaultFederate.quickAdvanceRequest( 5.0 );
		secondFederate.quickAdvanceRequest( 5.0 );
		defaultFederate.fedamb.waitForTimeAdvance( 5.0 );
		secondFederate.fedamb.waitForTimeAdvance( 5.0 );
		
		try
		{
			defaultFederate.rtiamb.requestFederationSave( "late", createTime(2.0) );
			Assert.fail( "Requested a save in the past" );
		}
		catch( LogicalTimeAlreadyPassed expected )
		{
		}

		// nothing happens before the federation gets to the time of the save
		defaultFederate.rtiamb.requestFederationSave( "timed", createTime(10.0) );
		thirdFederate.fedamb.waitForSaveRestoreTimeout( INITIATE_SAVE );
		defaultFederate.quickAdvanceRequest( 10.0 );
		defaultFederate.fedamb.waitForSaveRestoreTimeout( INITIATE_SAVE );
		secondFederate.quickAdvanceRequest( 10.0 );
		defaultFederate.fedamb.waitForTimeAdvance( 10.0 );
		secondFederate.fedamb.waitForTimeAdvance( 10.0 );

		for( TestFederate federate : all )
		{
			SaveRestoreEvent instruction = federate.fedamb.waitForSaveRestore( INITIATE_SAVE );
			Assert.assertEquals( instruction.label, "timed" );
			Assert.assertEquals( instruction.time, 10.0 );
			federate.rtiamb.federateSaveBegun();
			federate.rtiamb.federateSaveComplete();
		}

		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( SAVED );
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Restore  /////////////////////////////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	@Test
	public void testRestoreBringsBackObjectsAndOwnership() throws Exception
	{
		save( "before", all );
		
		// the federation moves on: an attribute changes hands, the object goes, another comes
		defaultFederate.rtiamb.unconditionalAttributeOwnershipDivestiture( object, newAttributeSet(ab) );
		secondFederate.fedamb.waitForOwnership( ASSUMPTION, theObject, ab );
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, newAttributeSet(ab), new byte[0] );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, ab );
		
		int later = secondFederate.quickRegister( "ObjectRoot.A" );
		ObjectInstanceHandle laterObject = getObjectHandle( later );
		thirdFederate.fedamb.waitForDiscovery( later );
		
		defaultFederate.quickDelete( theObject, new byte[0] );
		secondFederate.fedamb.waitForRORemoval( theObject );
		thirdFederate.fedamb.waitForRORemoval( theObject );
		Assert.assertFalse( knows(thirdFederate,object) );
		Assert.assertTrue( knows(thirdFederate,laterObject) );

		restore( "before", all );
		
		// everybody knows the first object again, and nobody knows the second
		for( TestFederate federate : all )
		{
			Assert.assertTrue( knows(federate,object), federate.toString() );
			Assert.assertFalse( knows(federate,laterObject), federate.toString() );
		}

		// its attributes are back with their owner of the time
		Assert.assertTrue( defaultFederate.rtiamb.isAttributeOwnedByFederate(object,getAttributeHandle(ab)) );
		Assert.assertFalse( secondFederate.rtiamb.isAttributeOwnedByFederate(object,getAttributeHandle(ab)) );
		thirdFederate.rtiamb.queryAttributeOwnership( object, getAttributeHandle(ab) );
		OwnershipEvent owner = thirdFederate.fedamb.waitForOwnership( OWNER, theObject, ab );
		Assert.assertEquals( owner.owner, defaultFederate.federateHandle );

		// and its updates reach the subscribers
		update( defaultFederate, object );
		secondFederate.fedamb.waitForUpdate( theObject );
		thirdFederate.fedamb.waitForUpdate( theObject );

		// a new object doesn't get the handle of one that existed in between
		int afterwards = defaultFederate.quickRegister( "ObjectRoot.A" );
		Assert.assertTrue( afterwards > later );
	}

	@Test
	public void testRestoreBringsBackSubscriptionsAndTime() throws Exception
	{
		defaultFederate.quickEnableRegulating( 1.0 );
		secondFederate.quickEnableRegulating( 1.0 );
		secondFederate.quickEnableConstrained();
		secondFederate.quickEnableAsyncDelivery();
		defaultFederate.quickAdvanceRequest( 5.0 );
		secondFederate.quickAdvanceRequest( 5.0 );
		defaultFederate.fedamb.waitForTimeAdvance( 5.0 );
		secondFederate.fedamb.waitForTimeAdvance( 5.0 );

		save( "at five", all );

		defaultFederate.quickAdvanceRequest( 20.0 );
		secondFederate.quickAdvanceRequest( 20.0 );
		defaultFederate.fedamb.waitForTimeAdvance( 20.0 );
		secondFederate.fedamb.waitForTimeAdvance( 20.0 );
		thirdFederate.quickUnsubscribe( "ObjectRoot.A" );
		update( defaultFederate, object );
		secondFederate.fedamb.waitForUpdate( theObject );
		thirdFederate.fedamb.waitForUpdateTimeout( theObject );

		restore( "at five", all );
		
		// back at the time of the save, on both sides
		Assert.assertEquals( fromTime(defaultFederate.rtiamb.queryLogicalTime()), 5.0 );
		Assert.assertEquals( fromTime(secondFederate.rtiamb.queryLogicalTime()), 5.0 );
		defaultFederate.quickAdvanceRequest( 6.0 );
		secondFederate.quickAdvanceRequest( 6.0 );
		defaultFederate.fedamb.waitForTimeAdvance( 6.0 );
		secondFederate.fedamb.waitForTimeAdvance( 6.0 );

		// and the subscription that had been dropped is there again
		update( defaultFederate, object );
		thirdFederate.fedamb.waitForUpdate( theObject );
	}

	@Test
	public void testRestoreRefused() throws Exception
	{
		// no such save
		defaultFederate.rtiamb.requestFederationRestore( "never saved" );
		Assert.assertEquals( defaultFederate.fedamb.waitForSaveRestore(RESTORE_REFUSED).label, "never saved" );
		secondFederate.fedamb.waitForSaveRestoreTimeout( RESTORE_BEGUN );
		
		// not the federates of the save
		save( "three", all );
		thirdFederate.quickResign();
		defaultFederate.rtiamb.requestFederationRestore( "three" );
		defaultFederate.fedamb.waitForSaveRestore( RESTORE_REFUSED );
		update( defaultFederate, object );
	}

	@Test
	public void testRestoreWithFederatesThatLeftAndCameBack() throws Exception
	{
		int secondBefore = secondFederate.federateHandle;
		int thirdBefore = thirdFederate.federateHandle;
		save( "before", all );
		
		// two federates leave and come back the other way round: they get new handles
		secondFederate.quickResign();
		thirdFederate.quickResign();
		thirdFederate.quickJoin();
		secondFederate.quickJoin();
		Assert.assertNotEquals( secondFederate.federateHandle, secondBefore );
		Assert.assertNotEquals( thirdFederate.federateHandle, thirdBefore );
		
		// each one is told to be who it was
		defaultFederate.rtiamb.requestFederationRestore( "before" );
		defaultFederate.fedamb.waitForSaveRestore( RESTORE_ACCEPTED );
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( RESTORE_BEGUN );

		SaveRestoreEvent second = secondFederate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
		Assert.assertEquals( second.federateName, "secondFederate" );
		Assert.assertEquals( second.federateHandle, secondBefore );
		SaveRestoreEvent third = thirdFederate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
		Assert.assertEquals( third.federateName, "thirdFederate" );
		Assert.assertEquals( third.federateHandle, thirdBefore );
		defaultFederate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
		secondFederate.federateHandle = secondBefore;
		thirdFederate.federateHandle = thirdBefore;

		for( TestFederate federate : all )
			federate.rtiamb.federateRestoreComplete();
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( RESTORED );
		
		// and they are part of it as they were: subscriptions, objects, ownership exchanges
		Assert.assertTrue( knows(secondFederate,object) );
		update( defaultFederate, object );
		secondFederate.fedamb.waitForUpdate( theObject );
		thirdFederate.fedamb.waitForUpdate( theObject );
		secondFederate.rtiamb.attributeOwnershipAcquisition( object, newAttributeSet(aa), new byte[0] );
		defaultFederate.fedamb.waitForOwnership( RELEASE, theObject, aa );
		defaultFederate.rtiamb.attributeOwnershipDivestitureIfWanted( object, newAttributeSet(aa) );
		secondFederate.fedamb.waitForOwnership( ACQUIRED, theObject, aa );
		thirdFederate.rtiamb.queryAttributeOwnership( object, getAttributeHandle(aa) );
		Assert.assertEquals( thirdFederate.fedamb.waitForOwnership(OWNER,theObject,aa).owner, secondBefore );
	}

	@Test
	public void testRestoreExchanges() throws Exception
	{
		try
		{
			defaultFederate.rtiamb.federateRestoreComplete();
			Assert.fail( "Completed a restore nobody asked for" );
		}
		catch( RestoreNotRequested expected )
		{
		}

		try
		{
			defaultFederate.rtiamb.abortFederationRestore();
			Assert.fail( "Aborted a restore nobody asked for" );
		}
		catch( RestoreNotInProgress expected )
		{
		}

		save( "save", all );
		secondFederate.rtiamb.requestFederationRestore( "save" );
		secondFederate.fedamb.waitForSaveRestore( RESTORE_ACCEPTED );
		defaultFederate.fedamb.waitForSaveRestoreTimeout( RESTORE_ACCEPTED );
		for( TestFederate federate : all )
		{
			federate.fedamb.waitForSaveRestore( RESTORE_BEGUN );
			federate.fedamb.waitForSaveRestore( INITIATE_RESTORE );
		}

		// the federation is frozen while it restores
		try
		{
			update( defaultFederate, object );
			Assert.fail( "Updated an object during a restore" );
		}
		catch( RestoreInProgress expected )
		{
		}

		defaultFederate.rtiamb.federateRestoreComplete();
		thirdFederate.rtiamb.queryFederationRestoreStatus();
		SaveRestoreEvent answer = thirdFederate.fedamb.waitForSaveRestore( RESTORE_STATUS );
		Assert.assertEquals( answer.status.get(defaultFederate.federateHandle), RestoreStatus.FEDERATE_WAITING_FOR_FEDERATION_TO_RESTORE );
		Assert.assertEquals( answer.status.get(secondFederate.federateHandle), RestoreStatus.FEDERATE_RESTORING );

		// one federate can't restore itself: the restore fails for everybody
		secondFederate.rtiamb.federateRestoreNotComplete();
		thirdFederate.rtiamb.federateRestoreComplete();
		for( TestFederate federate : all )
		{
			SaveRestoreEvent result = federate.fedamb.waitForSaveRestore( NOT_RESTORED );
			Assert.assertEquals( result.reason, RestoreFailureReason.FEDERATE_REPORTED_FAILURE_DURING_RESTORE );
		}

		// the save can be restored again, and aborted this time
		defaultFederate.rtiamb.requestFederationRestore( "save" );
		defaultFederate.fedamb.waitForSaveRestore( RESTORE_ACCEPTED );
		for( TestFederate federate : all )
			federate.fedamb.waitForSaveRestore( INITIATE_RESTORE );

		thirdFederate.rtiamb.abortFederationRestore();
		for( TestFederate federate : all )
		{
			SaveRestoreEvent result = federate.fedamb.waitForSaveRestore( NOT_RESTORED );
			Assert.assertEquals( result.reason, RestoreFailureReason.RESTORE_ABORTED );
		}

		update( defaultFederate, object );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
