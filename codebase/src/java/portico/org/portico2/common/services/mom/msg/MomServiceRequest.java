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
package org.portico2.common.services.mom.msg;

import java.util.HashMap;

import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.MessageType;

/**
 * The MOM lets a federate have the RTI invoke a service on behalf of another federate, with
 * the interactions of <code>HLAmanager.HLAfederate.HLAservice</code>. The RTI sends this
 * message to the LRC of the federate concerned, which invokes the service as if its own
 * federate had called it.
 * <p/>
 * The same message comes back from the LRC, with {@link #getFailure()} set, when the service
 * could not be invoked; the RTI then reports it with <code>HLAreportMOMexception</code>.
 */
public class MomServiceRequest extends PorticoMessage
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final long serialVersionUID = 1L;

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private String service;
	private HashMap<String,Object> parameters;
	private int requester;
	private String failure;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	/**
	 * @param service    the name of the interaction class, such as <code>HLAtimeAdvanceRequest</code>
	 * @param parameters the decoded parameters of the interaction, by canonical name
	 * @param requester  the federate that sent the interaction
	 */
	public MomServiceRequest( String service, HashMap<String,Object> parameters, int requester )
	{
		super();
		this.service = service;
		this.parameters = parameters;
		this.requester = requester;
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public MessageType getType()
	{
		return MessageType.MomServiceRequest;
	}

	public String getService()
	{
		return this.service;
	}

	public HashMap<String,Object> getParameters()
	{
		return this.parameters;
	}

	public int getRequester()
	{
		return this.requester;
	}

	/** @return why the service could not be invoked, or null in a request */
	public String getFailure()
	{
		return this.failure;
	}

	public void setFailure( String failure )
	{
		this.failure = failure;
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
