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
package org.portico2.common.services.ownership.msg;

import java.util.Set;

import org.portico.utils.messaging.PorticoMessage;
import org.portico2.common.messaging.MessageType;

/**
 * The RTI has changed the owner of attributes without any of the ownership exchanges, as the
 * MOM interaction <code>HLAmodifyAttributeState</code> asks for. Every LRC that knows the
 * object takes note; no federate is called back.
 */
public class OwnershipChanged extends PorticoMessage
{
	//----------------------------------------------------------
	//                    STATIC VARIABLES
	//----------------------------------------------------------
	private static final long serialVersionUID = 1L;

	//----------------------------------------------------------
	//                   INSTANCE VARIABLES
	//----------------------------------------------------------
	private int objectHandle;
	private Set<Integer> attributeHandles;
	private int owner;

	//----------------------------------------------------------
	//                      CONSTRUCTORS
	//----------------------------------------------------------
	/**
	 * @param owner the new owner, or <code>PorticoConstants.NULL_HANDLE</code> for no owner
	 */
	public OwnershipChanged( int objectHandle, Set<Integer> attributeHandles, int owner )
	{
		super();
		this.objectHandle = objectHandle;
		this.attributeHandles = attributeHandles;
		this.owner = owner;
	}

	//----------------------------------------------------------
	//                    INSTANCE METHODS
	//----------------------------------------------------------
	@Override
	public MessageType getType()
	{
		return MessageType.OwnershipChanged;
	}

	public int getObjectHandle()
	{
		return this.objectHandle;
	}

	public Set<Integer> getAttributeHandles()
	{
		return this.attributeHandles;
	}

	public int getOwner()
	{
		return this.owner;
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
