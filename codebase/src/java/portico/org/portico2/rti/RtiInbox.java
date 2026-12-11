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
package org.portico2.rti;

import org.portico.lrc.compat.JResignAction;
import java.util.ArrayList;
import org.apache.logging.log4j.Logger;
import org.portico.impl.HLAVersion;
import org.portico.lrc.compat.JFederateNameAlreadyInUse;
import org.portico.lrc.compat.JFederateNotExecutionMember;
import org.portico.lrc.compat.JFederatesCurrentlyJoined;
import org.portico.lrc.compat.JFederationExecutionAlreadyExists;
import org.portico.lrc.compat.JFederationExecutionDoesNotExist;
import org.portico.lrc.compat.JRTIinternalError;
import org.portico.lrc.model.ObjectModel;
import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.PorticoConstants;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.federation.msg.CreateFederation;
import org.portico2.common.services.federation.msg.DestroyFederation;
import org.portico2.common.services.federation.msg.JoinFederation;
import org.portico2.common.services.federation.msg.ResignFederation;
import org.portico2.rti.federation.Federate;
import org.portico2.rti.federation.Federation;
import org.portico2.rti.federation.FederationManager;

public class RtiInbox
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private Logger logger;
	private RTI rti;
	private FederationManager federationManager;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	protected RtiInbox( RTI rti )
	{
		this.rti = rti;
		this.federationManager = rti.getFederationManager();
		this.logger = rti.getLogger();
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------

	
	///////////////////////////////////////////////////////////////////////////////////////
	////////////////////////////// message receiving methods //////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	public void receiveControlMessage( MessageContext context,
	                                   RtiConnection connection ) throws JRTIinternalError
	{
		PorticoMessage request = context.getRequest();
		
		// if the message is a "federation internal" one, find the federation and route it there
		if( request.getType().isFederationMessage() )
		{
			////////////////////////////////////////////////////////////
			// Federation Message - Find federation and forward to it //
			////////////////////////////////////////////////////////////
			try
			{
				int federationHandle = request.getTargetFederation();
				Federation targetFederation = federationManager.getFederation( federationHandle );
				
				if( targetFederation != null )
				{
					// Requesting federate must be a member of the target federation to submit federation 
					// messages to it
					int sourceFederate = request.getSourceFederate();
					if( sourceFederate == PorticoConstants.RTI_HANDLE || 
						targetFederation.containsFederate(sourceFederate) )
					{
						// federation state is not thread safe and requests arrive on one
						// thread per client, so only let one in at a time
						synchronized( targetFederation )
						{
							targetFederation.getIncomingSink().process( context );
						}
					}
					else
					{
						String message = String.format( "Federate [%d] is not a member of federation [%s]", 
						                                sourceFederate,
						                                targetFederation.getFederationName() );
						context.error( new JFederateNotExecutionMember(message) );
					}
				}
				else
				{
					context.error( new JRTIinternalError("No federation with handle: "+federationHandle) );
				}
			}
			catch( Exception e )
			{
				context.error( e );
			}
		}
		else
		{
			///////////////////////////////////////////////////
			// Non-Federation Message - Process at RTI level //
			///////////////////////////////////////////////////
			try
			{
    			switch( request.getType() )
    			{
    				case Connect:
    					connect( context, connection );
    					break;
    				case Disconnect:
    					context.success();
    					break;
    				case CreateFederation:
    					createFederation( context );
    					break;
    				case DestroyFederation:
    					destroyFederation( context );
    					break;
    				case JoinFederation:
    					joinFederation( context, connection );
    					break;
    				case ResignFederation:
    					resignFederation( context ); // pass through to federation
    					break;
    				case ListFederations:
    					throw new JRTIinternalError( "Message not supported yet: "+request.getType() );
    				case RtiProbe:
    					rtiProbe( context );
    					break;
    				default:
    					throw new JRTIinternalError( "Unknown control message type: "+request.getType() );
    			}
			}
			catch( Exception e )
			{
				// store the exception as an error result in the message context
				context.error( e );
			}
		}
	}

	/**
	 * This method will first find the {@link Federation} representing the target of the data
	 * messages and it will then forward the message to all the {@link IConnection}s associated
	 * with that federation (with the exception of the source - no loopback will happen).
	 * 
	 * @param message The message that was received
	 * @param sender  The connection from which the message was received
	 * @throws JRTIinternalError If the target federation is not known
	 */
	public void receiveDataMessage( PorticoMessage message, RtiConnection sender )
		throws JRTIinternalError
	{
		// find the federation this message is for
		Federation targetFederation = federationManager.getFederation( message.getTargetFederation() );
		if( targetFederation == null )
		{
			throw new JRTIinternalError( "No federation with handle [%d] (msg=%s)",
			                             message.getTargetFederation(),
			                             message.getClass().getSimpleName() );
		}
		
		// Requesting federate must be a member of the target federation to submit federation 
		// messages to it
		int sourceFederate = message.getSourceFederate();
		if( sourceFederate == PorticoConstants.RTI_HANDLE || 
			targetFederation.containsFederate(message.getSourceFederate()) )
		{
			targetFederation.queueDataMessage( message, sender );
		}
		else
		{
			String exMessage = String.format( "Federate [%d] is not a member of federation [%s]", 
			                                  sourceFederate,
			                                  targetFederation.getFederationName() );
			throw new JFederateNotExecutionMember( exMessage );
		}
	}

	///////////////////////////////////////////////////////////////////////////////////////
	///  Federation Management Methods   //////////////////////////////////////////////////
	///////////////////////////////////////////////////////////////////////////////////////
	private void rtiProbe( MessageContext context )
	{
		logger.debug( "RTI Probe has been received; responding..." );
		context.success( "I am Spartacus!" );
	}
	
	private synchronized void connect( MessageContext context, RtiConnection connection )
	{
		logger.info( "Application has connected via network %s (type:%s)",
		             connection.getName(),
		             connection.getTransportType() );

		context.success();
	}

	private synchronized void createFederation( MessageContext context )
	{
		CreateFederation request = context.getRequest( CreateFederation.class );
		String name = request.getFederationName();
		ObjectModel fom = request.getModel();
		HLAVersion hlaVersion = request.getHlaVersion();
		
		// Check to see if the name is taken
		if( federationManager.containsFederation(name) )
		{
			context.error( new JFederationExecutionAlreadyExists("name="+name) );
			return;
		}

		// Create the federation object and store it
		logger.info( "ATTEMPT Creating federation name="+name );
		
		Federation federation = federationManager.createFederation( rti, name, fom, hlaVersion );
		federation.addRawFomModules( request.getRawFomModules() );
		
		logger.info( "SUCCESS Created federation name="+name );
		rti.getEventLog().add( "Federation created", name, "Federation created" );
		context.success( CreateFederation.KEY_FEDERATION_HANDLE, federation.getFederationHandle() );
		context.success( CreateFederation.KEY_FEDERATION_NAME, federation.getFederationName() );
		context.success( CreateFederation.KEY_FOM, federation.getFOM() );
	}

	/**
	 * Create a new {@link Federate} and have it join the {@link Federation} identified in the
	 * message. by its fedration name.
	 * 
	 * @param context The message containing the join information
	 * @param connection The connection that this request came from (so we can route calls back)
	 * @throws JFederationExecutionDoesNotExist We don't have a federation with the name listed
	 * @throws JFederateNameAlreadyInUse A joined federate is already using the requested name
	 */
	private synchronized void joinFederation( MessageContext context, RtiConnection connection )
		throws JFederationExecutionDoesNotExist, 
		       JFederateNameAlreadyInUse
	{
		try
		{
			JoinFederation request = context.getRequest( JoinFederation.class );
			Federation federation = getFederation( request.getFederationName() );
			request.setConnection( connection ); // we need the connection when joining
    		
    		// Hand the message off to the federation's incoming sink
    		synchronized( federation )
    		{
    			federation.getIncomingSink().process( context );
    		}
    		
    		if( context.isSuccessResponse() )
    		{
    			// remember which endpoint the federate lives behind so that we can
    			// clean up after it should that endpoint disappear
    			Federate federate = federation.getFederate( request.getFederateName() );
    			if( federate != null )
    				federate.setEndpoint( context.getOrigin() );

    			rti.getEventLog().add( "Federate joined", federation.getFederationName(),
    			                       request.getFederateName()+" joined" );

    			logger.info( "Federate [%s] joined federation via connection %s (type:%s)",
    			             request.getFederateName(),
    			             connection.getName(),
    			             connection.getTransportType() );
    		}
		}
		catch( Exception e )
		{
			// Set an error on the context
			context.error( e );
		}
	}
	
	private synchronized void resignFederation( MessageContext context )
	{
		try
		{
			ResignFederation request = context.getRequest( ResignFederation.class );
			Federation federation = getFederation( request.getFederationName() );
    		
    		// Hand the message off to the federation's incoming sink
    		synchronized( federation )
    		{
    			federation.getIncomingSink().process( context );
    		}

    		if( context.isSuccessResponse() )
    		{
    			rti.getEventLog().add( "Federate resigned", federation.getFederationName(),
    			                       request.getFederateName()+" resigned ("+request.getResignAction()+")" );
    		}
		}
		catch( Exception e )
		{
			// Set an error on the context
			context.error( e );
		}
	}

	/**
	 * A remote endpoint (such as a TCP client) has disconnected. Any federate that joined
	 * through it and has not resigned can no longer take part, so resign it on its behalf:
	 * its objects are deleted, its attributes released and the rest of the federation is
	 * told, so that nobody is left waiting on it for time advances or sync points.
	 */
	public void endpointDisconnected( Object endpoint )
	{
		if( endpoint == null )
			return;

		for( Federation federation : new ArrayList<>(federationManager.getActiveFederations()) )
		{
			synchronized( federation )
			{
				for( Federate federate : new ArrayList<>(federation.getFederates()) )
				{
					if( federate.getEndpoint() != endpoint )
						continue;

					logger.warn( "Connection to federate [%s] in federation [%s] was lost; resigning it",
					             federate.getFederateName(),
					             federation.getFederationName() );
					rti.getEventLog().add( "Federate lost", federation.getFederationName(),
					                       federate.getFederateName()+" was resigned by the RTI because its"+
					                       " connection ("+endpoint+") dropped" );
					forceResign( federation, federate );
				}
			}
		}
	}

	/**
	 * Resign a federate on its behalf, deleting the objects it owns, as happens when its
	 * connection drops. The caller must hold the lock of the federation.
	 *
	 * @return true if the federate is no longer a member of the federation
	 */
	private boolean forceResign( Federation federation, Federate federate )
	{
		ResignFederation resign =
			new ResignFederation( JResignAction.DELETE_OBJECTS_AND_RELEASE_ATTRIBUTES,
			                      federate.getFederateName(),
			                      federate.getFederateType(),
			                      federation.getFederationName() );
		resign.setFederateLost( true );
		resign.setSourceFederate( federate.getFederateHandle() );
		resign.setTargetFederation( federation.getFederationHandle() );
		try
		{
			MessageContext context = new MessageContext( resign );
			federation.getIncomingSink().process( context );
			if( context.isErrorResponse() )
			{
				logger.warn( "Could not resign federate [%s]: %s",
				             federate.getFederateName(),
				             context.getErrorResponseException().getMessage() );
			}
		}
		catch( Exception e )
		{
			logger.warn( "Could not resign federate ["+federate.getFederateName()+"]", e );
		}

		return federation.containsFederate( federate.getFederateHandle() ) == false;
	}

	/**
	 * Throw a federate out of its federation at the request of whoever operates the RTI. The
	 * federate is resigned (its objects are deleted) and, if nothing else uses it, its
	 * connection to the RTI is closed so that it finds out.
	 *
	 * @return The name of the federate that was ejected
	 * @throws JRTIinternalError If there is no such federation or federate, or it would not go
	 */
	public String ejectFederate( String federationName, int federateHandle ) throws JRTIinternalError
	{
		Federation federation = federationManager.getFederation( federationName );
		if( federation == null )
			throw new JRTIinternalError( "No federation named ["+federationName+"]" );

		Object endpoint;
		String name;
		synchronized( federation )
		{
			Federate federate = federation.getFederate( federateHandle );
			if( federate == null )
				throw new JRTIinternalError( "No federate with handle ["+federateHandle+"] in ["+federationName+"]" );

			name = federate.getFederateName();
			endpoint = federate.getEndpoint();
			logger.warn( "Federate [%s] ejected from federation [%s] by the operator", name, federationName );
			rti.getEventLog().add( "Federate ejected", federationName,
			                       name+" was ejected from the federation by the operator" );
			if( forceResign(federation,federate) == false )
				throw new JRTIinternalError( "Federate ["+name+"] could not be resigned, see the RTI log" );
		}

		// Close its connection unless another federate lives on it (a federate that is
		// resigned behind its back but still connected would only get errors from then on)
		if( endpoint instanceof org.portico2.common.network.transport.tcp.TcpClientProxy )
		{
			boolean shared = false;
			for( Federation other : new ArrayList<>(federationManager.getActiveFederations()) )
			{
				synchronized( other )
				{
					for( Federate federate : other.getFederates() )
						shared |= federate.getEndpoint() == endpoint;
				}
			}

			if( shared == false )
			{
				try
				{
					((org.portico2.common.network.transport.tcp.TcpClientProxy)endpoint).shutdown();
				}
				catch( Exception e )
				{
					logger.warn( "Could not close the connection of ejected federate ["+name+"]", e );
				}
			}
		}

		return name;
	}

	/**
	 * Destroy a federation that has no federates left, at the request of whoever operates
	 * the RTI (a federation whose creator went away without destroying it stays otherwise).
	 */
	public synchronized void destroyEmptyFederation( String federationName ) throws JRTIinternalError
	{
		Federation federation = federationManager.getFederation( federationName );
		if( federation == null )
			throw new JRTIinternalError( "No federation named ["+federationName+"]" );

		synchronized( federation )
		{
			if( federation.containsFederates() )
				throw new JRTIinternalError( "Federation ["+federationName+"] still has federates" );

			federationManager.destroyFederation( federation );
		}

		logger.info( "SUCCESS Destroyed federation name="+federationName+" (by the operator)" );
		rti.getEventLog().add( "Federation destroyed", federationName, "Federation destroyed by the operator" );
	}

	private synchronized void destroyFederation( MessageContext context )
	{
		DestroyFederation request = context.getRequest( DestroyFederation.class );
		String name = request.getFederationName();
		
		// Create the federation object and store it
		logger.info( "ATTEMPT Destroy federation name="+name );

		try
		{
			// Find the federation
			Federation federation = getFederation( name );

			// Check to see if it has federates
			if( federation.containsFederates() )
			{
				logger.error( "FAILURE Can't destroy federation, it has federates joined: name="+name );
				throw new JFederatesCurrentlyJoined( "Federates joined to federation ["+name+"]" );
			}

			// Remove the federation
			federationManager.destroyFederation( federation );
			logger.info( "SUCCESS Destroyed federation name=" + name );
			rti.getEventLog().add( "Federation destroyed", name, "Federation destroyed" );
			context.success();
		}
		catch( Exception e )
		{
			context.error( e );
		}
	}

	/**
	 * Fetch the federation from the manager, checking to make sure it exists and throwing an
	 * exception if it does not.
	 * 
	 * @param federationName Name of the federation
	 * @return The known/active federation from within the {@link FederationManager}
	 * @throws JFederationExecutionDoesNotExist If the federation with the name cannot be found
	 */
	private final Federation getFederation( String federationName )
		throws JFederationExecutionDoesNotExist
	{
		Federation federation = federationManager.getFederation( federationName );
		if( federation != null )
			return federation;
		else
			throw new JFederationExecutionDoesNotExist( federationName );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
