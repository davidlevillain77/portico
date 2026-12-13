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
package org.portico2.common.services.saverestore.msg;

import java.util.Map;

import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.MessageType;

/**
 * Anything the RTI tells a federate about a federation save or restore. Always addressed to
 * one federate.
 */
public class SaveRestoreNotice extends PorticoMessage
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final long serialVersionUID = 98121116105109L;

	public enum Kind
	{
		INITIATE_SAVE, FEDERATION_SAVED, FEDERATION_NOT_SAVED, SAVE_STATUS,
		RESTORE_REQUEST_SUCCEEDED, RESTORE_REQUEST_FAILED, RESTORE_BEGUN, INITIATE_RESTORE,
		FEDERATION_RESTORED, FEDERATION_NOT_RESTORED, RESTORE_STATUS;
	}

	/** Why a save or a restore did not complete */
	public enum Failure
	{
		FEDERATE_REPORTED_FAILURE, FEDERATE_RESIGNED, RTI_UNABLE, ABORTED, TIME_CANNOT_BE_HONORED;
	}

	/** Where a federate stands in a save or a restore, as reported to a status query */
	public enum Status
	{
		NONE, INSTRUCTED, SAVING, RESTORING, WAITING_FOR_FEDERATION;
	}

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private Kind kind;
	private String label;
	private Double time;
	private Failure failure;
	private Map<Integer,Status> status;
	private String federateName;
	private int federateHandle;
	private byte[] state;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public SaveRestoreNotice( Kind kind, String label )
	{
		this.kind = kind;
		this.label = label;
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public MessageType getType()
	{
		return MessageType.SaveInitiate;
	}

	public Kind getKind()                { return this.kind; }
	public String getLabel()             { return this.label; }
	public Double getTime()              { return this.time; }
	public void setTime( Double time )   { this.time = time; }
	public Failure getFailure()          { return this.failure; }
	public void setFailure( Failure failure ) { this.failure = failure; }
	public Map<Integer,Status> getStatus()    { return this.status; }
	public void setStatus( Map<Integer,Status> status ) { this.status = status; }
	public String getFederateName()      { return this.federateName; }
	public int getFederateHandle()       { return this.federateHandle; }
	public byte[] getState()             { return this.state; }

	/** For INITIATE_RESTORE: who the federate is from now on, and what its LRC knew */
	public void setRestoredFederate( String name, int handle, byte[] state )
	{
		this.federateName = name;
		this.federateHandle = handle;
		this.state = state;
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
