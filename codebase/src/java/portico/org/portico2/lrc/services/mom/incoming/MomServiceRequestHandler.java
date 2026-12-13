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
package org.portico2.lrc.services.mom.incoming;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import hla.rti1516e.ResignAction;

import org.portico.impl.hla1516e.types.HLA1516eResignAction;
import org.portico.lrc.PorticoConstants;
import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.compat.JRTIinternalError;
import org.portico.lrc.services.ownership.msg.AttributeDivest;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.ErrorResponse;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.federation.msg.ResignFederation;
import org.portico2.common.services.mom.msg.MomServiceRequest;
import org.portico2.common.services.object.msg.DeleteObject;
import org.portico2.common.services.object.msg.LocalDelete;
import org.portico2.common.services.pubsub.msg.PublishInteractionClass;
import org.portico2.common.services.pubsub.msg.PublishObjectClass;
import org.portico2.common.services.pubsub.msg.SubscribeInteractionClass;
import org.portico2.common.services.pubsub.msg.SubscribeObjectClass;
import org.portico2.common.services.pubsub.msg.UnpublishInteractionClass;
import org.portico2.common.services.pubsub.msg.UnpublishObjectClass;
import org.portico2.common.services.pubsub.msg.UnsubscribeInteractionClass;
import org.portico2.common.services.pubsub.msg.UnsubscribeObjectClass;
import org.portico2.common.services.saverestore.msg.SaveRestoreRequest;
import org.portico2.common.services.sync.msg.SyncPointAchieved;
import org.portico2.common.services.time.msg.DisableAsynchronousDelivery;
import org.portico2.common.services.time.msg.DisableTimeConstrained;
import org.portico2.common.services.time.msg.DisableTimeRegulation;
import org.portico2.common.services.time.msg.EnableAsynchronousDelivery;
import org.portico2.common.services.time.msg.EnableTimeConstrained;
import org.portico2.common.services.time.msg.EnableTimeRegulation;
import org.portico2.common.services.time.msg.FlushQueueRequest;
import org.portico2.common.services.time.msg.ModifyLookahead;
import org.portico2.common.services.time.msg.NextEventRequest;
import org.portico2.common.services.time.msg.TimeAdvanceRequest;
import org.portico2.lrc.LRCMessageHandler;

/**
 * Invokes a service on behalf of the local federate because another federate asked for it
 * through the MOM (the interactions of <code>HLAmanager.HLAfederate.HLAservice</code>).
 * <p/>
 * The service goes through the same path as if the local federate had called it, so the
 * same checks apply and the LRC ends up in the same state. The local federate gets the
 * callbacks the service leads to (a time advance grant, for instance), and none for the
 * invocation itself. If the service can't be invoked, the RTI is told, and it reports the
 * failure to the federation with <code>HLAreportMOMexception</code>.
 */
public class MomServiceRequestHandler extends LRCMessageHandler
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public void configure( Map<String,Object> properties ) throws JConfigurationException
	{
		super.configure( properties );
	}

	@Override
	public void process( MessageContext context ) throws JException
	{
		MomServiceRequest request = context.getRequest( MomServiceRequest.class );
		vetoUnlessForUs( request );

		String service = request.getService();
		if( logger.isDebugEnabled() )
			logger.debug( "MOM: asked to invoke [%s] on behalf of the federate: %s", service, request.getParameters() );

		String failure = null;
		try
		{
			PorticoMessage message = toMessage( service, request.getParameters() );
			message.setSourceFederate( federateHandle() );
			message.setTargetFederation( lrcState.getFederationHandle() );
			if( lrcState.isRegulating() == false )
				message.setTimestamp( PorticoConstants.NULL_TIME );

			MessageContext invocation = new MessageContext( message );
			lrc.getOutgoingSink().process( invocation );
			if( invocation.getResponse() instanceof ErrorResponse )
				failure = describe( ((ErrorResponse)invocation.getResponse()).getCause() );
		}
		catch( Exception e )
		{
			failure = describe( e );
		}

		if( failure != null )
		{
			logger.info( "MOM: could not invoke ["+service+"] on behalf of the federate: "+failure );
			reportFailure( request, failure );
		}

		context.success();
	}

	private String describe( Throwable problem )
	{
		if( problem == null )
			return "unknown error";

		// the compatibility exceptions are named after the HLA ones, with a J in front
		String name = problem.getClass().getSimpleName();
		if( name.startsWith("J") && name.length() > 1 && Character.isUpperCase(name.charAt(1)) )
			name = name.substring( 1 );

		return problem.getMessage() == null ? name : name + ": " + problem.getMessage();
	}

	/** Tell the RTI, which reports the failure to the federation */
	private void reportFailure( MomServiceRequest request, String failure )
	{
		try
		{
			MomServiceRequest report = new MomServiceRequest( request.getService(), null, request.getRequester() );
			report.setFailure( failure );
			report.setSourceFederate( federateHandle() );
			report.setTargetFederation( lrcState.getFederationHandle() );
			connection.sendControlRequest( new MessageContext(report) );
		}
		catch( Exception e )
		{
			logger.warn( "MOM: could not report the failure of ["+request.getService()+"] to the RTI", e );
		}
	}

	////////////////////////////////////////////////////////////////////////////////////////
	///  From MOM interaction to request   /////////////////////////////////////////////////
	////////////////////////////////////////////////////////////////////////////////////////
	/**
	 * @return the request the ambassador would have made for the service
	 */
	private PorticoMessage toMessage( String service, Map<String,Object> p ) throws Exception
	{
		switch( service )
		{
			// federation management
			case "HLAresignFederationExecution":
				return new ResignFederation( HLA1516eResignAction.fromResignAction(resignAction(integer(p,"HLAresignAction"))) );
			case "HLAsynchronizationPointAchieved":
				return new SyncPointAchieved( (String)required(p,"HLAlabel") );
			case "HLAfederateSaveBegun":
				return new SaveRestoreRequest( SaveRestoreRequest.Operation.SAVE_BEGUN );
			case "HLAfederateSaveComplete":
				return new SaveRestoreRequest( flag(p,"HLAsuccessIndicator") ? SaveRestoreRequest.Operation.SAVE_COMPLETE
				                                                             : SaveRestoreRequest.Operation.SAVE_NOT_COMPLETE );
			case "HLAfederateRestoreComplete":
				return new SaveRestoreRequest( flag(p,"HLAsuccessIndicator") ? SaveRestoreRequest.Operation.RESTORE_COMPLETE
				                                                             : SaveRestoreRequest.Operation.RESTORE_NOT_COMPLETE );

			// declaration management
			case "HLApublishObjectClassAttributes":
				return new PublishObjectClass( integer(p,"HLAobjectClass"), handles(p,"HLAattributeList") );
			case "HLAunpublishObjectClassAttributes":
				// no attribute: the whole class
				if( handles(p,"HLAattributeList").isEmpty() )
					return new UnpublishObjectClass( integer(p,"HLAobjectClass") );
				else
					return new UnpublishObjectClass( integer(p,"HLAobjectClass"), handles(p,"HLAattributeList") );
			case "HLApublishInteractionClass":
				return new PublishInteractionClass( integer(p,"HLAinteractionClass") );
			case "HLAunpublishInteractionClass":
				return new UnpublishInteractionClass( integer(p,"HLAinteractionClass") );
			case "HLAsubscribeObjectClassAttributes":
				active( p );
				return new SubscribeObjectClass( integer(p,"HLAobjectClass"), handles(p,"HLAattributeList"), true );
			case "HLAunsubscribeObjectClassAttributes":
				if( handles(p,"HLAattributeList").isEmpty() )
					return new UnsubscribeObjectClass( integer(p,"HLAobjectClass") );
				else
					return new UnsubscribeObjectClass( integer(p,"HLAobjectClass"), handles(p,"HLAattributeList") );
			case "HLAsubscribeInteractionClass":
				active( p );
				return new SubscribeInteractionClass( integer(p,"HLAinteractionClass") );
			case "HLAunsubscribeInteractionClass":
				return new UnsubscribeInteractionClass( integer(p,"HLAinteractionClass") );

			// object management
			case "HLAdeleteObjectInstance":
			{
				byte[] tag = p.get("HLAtag") == null ? new byte[0] : (byte[])p.get("HLAtag");
				if( p.get("HLAtimeStamp") == null )
					return new DeleteObject( integer(p,"HLAobjectInstance"), tag );
				else
					return new DeleteObject( integer(p,"HLAobjectInstance"), tag, time(p,"HLAtimeStamp") );
			}
			case "HLAlocalDeleteObjectInstance":
				return new LocalDelete( integer(p,"HLAobjectInstance") );

			// ownership management
			case "HLAunconditionalAttributeOwnershipDivestiture":
				return new AttributeDivest( integer(p,"HLAobjectInstance"), handles(p,"HLAattributeList"), true );

			// time management
			case "HLAenableTimeRegulation":
				return new EnableTimeRegulation( 0.0, time(p,"HLAlookahead") );
			case "HLAdisableTimeRegulation":
				return new DisableTimeRegulation();
			case "HLAenableTimeConstrained":
				return new EnableTimeConstrained();
			case "HLAdisableTimeConstrained":
				return new DisableTimeConstrained();
			case "HLAtimeAdvanceRequest":
				return new TimeAdvanceRequest( time(p,"HLAtimeStamp") );
			case "HLAtimeAdvanceRequestAvailable":
				return new TimeAdvanceRequest( time(p,"HLAtimeStamp"), true );
			case "HLAnextMessageRequest":
				return new NextEventRequest( time(p,"HLAtimeStamp") );
			case "HLAnextMessageRequestAvailable":
				return new NextEventRequest( time(p,"HLAtimeStamp"), true );
			case "HLAflushQueueRequest":
				return new FlushQueueRequest( time(p,"HLAtimeStamp") );
			case "HLAenableAsynchronousDelivery":
				return new EnableAsynchronousDelivery();
			case "HLAdisableAsynchronousDelivery":
				return new DisableAsynchronousDelivery();
			case "HLAmodifyLookahead":
				return new ModifyLookahead( time(p,"HLAlookahead") );

			default:
				throw new JRTIinternalError( "service " + service + " is not supported" );
		}
	}

	private Object required( Map<String,Object> parameters, String name ) throws JRTIinternalError
	{
		Object value = parameters == null ? null : parameters.get( name );
		if( value == null )
			throw new JRTIinternalError( "no value provided for parameter " + name );

		return value;
	}

	private int integer( Map<String,Object> parameters, String name ) throws JRTIinternalError
	{
		return (Integer)required( parameters, name );
	}

	private double time( Map<String,Object> parameters, String name ) throws JRTIinternalError
	{
		return ((Number)required(parameters,name)).doubleValue();
	}

	private boolean flag( Map<String,Object> parameters, String name ) throws JRTIinternalError
	{
		return (Boolean)required( parameters, name );
	}

	@SuppressWarnings("unchecked")
	private HashSet<Integer> handles( Map<String,Object> parameters, String name ) throws JRTIinternalError
	{
		return new HashSet<Integer>( (Set<Integer>)required(parameters,name) );
	}

	/** Passive subscriptions are not supported */
	private void active( Map<String,Object> parameters ) throws JRTIinternalError
	{
		if( flag(parameters,"HLAactive") == false )
			throw new JRTIinternalError( "passive subscriptions are not supported" );
	}

	/** The values of the HLAresignAction enumeration of the MIM */
	private ResignAction resignAction( int value ) throws JRTIinternalError
	{
		switch( value )
		{
			case 1: return ResignAction.UNCONDITIONALLY_DIVEST_ATTRIBUTES;
			case 2: return ResignAction.DELETE_OBJECTS;
			case 3: return ResignAction.CANCEL_PENDING_OWNERSHIP_ACQUISITIONS;
			case 4: return ResignAction.DELETE_OBJECTS_THEN_DIVEST;
			case 5: return ResignAction.CANCEL_THEN_DELETE_THEN_DIVEST;
			case 6: return ResignAction.NO_ACTION;
			default: throw new JRTIinternalError( "invalid resign action " + value );
		}
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
