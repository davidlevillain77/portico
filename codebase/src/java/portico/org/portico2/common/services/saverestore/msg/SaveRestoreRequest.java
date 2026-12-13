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

import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.MessageType;

/**
 * Anything a federate asks of the RTI about a federation save or restore.
 */
public class SaveRestoreRequest extends PorticoMessage
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final long serialVersionUID = 98121116105109L;

	public enum Operation
	{
		REQUEST_SAVE, SAVE_BEGUN, SAVE_COMPLETE, SAVE_NOT_COMPLETE, ABORT_SAVE, QUERY_SAVE,
		REQUEST_RESTORE, RESTORE_COMPLETE, RESTORE_NOT_COMPLETE, ABORT_RESTORE, QUERY_RESTORE;
	}

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private Operation operation;
	private String label;
	private Double time;   // only for a save that has to happen at a given time
	private byte[] state;  // what the LRC has to get back on a restore (SAVE_COMPLETE only)

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	public SaveRestoreRequest( Operation operation )
	{
		this.operation = operation;
	}

	public SaveRestoreRequest( Operation operation, String label )
	{
		this.operation = operation;
		this.label = label;
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public MessageType getType()
	{
		return MessageType.SaveRequest;
	}
	
	public Operation getOperation()   { return this.operation; }
	public String getLabel()          { return this.label; }
	public Double getTime()           { return this.time; }
	public void setTime( Double time ){ this.time = time; }
	public byte[] getState()          { return this.state; }
	public void setState( byte[] state ) { this.state = state; }

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
