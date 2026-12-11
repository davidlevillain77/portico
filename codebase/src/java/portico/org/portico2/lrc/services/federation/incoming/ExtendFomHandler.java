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
package org.portico2.lrc.services.federation.incoming;

import java.util.List;
import java.util.Map;

import org.portico.lrc.compat.JConfigurationException;
import org.portico.lrc.compat.JException;
import org.portico.lrc.model.ModelMerger;
import org.portico.lrc.model.ObjectModel;
import org.portico2.common.messaging.MessageContext;
import org.portico2.common.services.federation.msg.ExtendFom;
import org.portico2.lrc.LRCMessageHandler;

/**
 * Merges the FOM modules another federate brought to the federation when it joined into the
 * local copy of the object model.
 */
public class ExtendFomHandler extends LRCMessageHandler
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
		ExtendFom notice = context.getRequest( ExtendFom.class, this );
		ObjectModel fom = lrcState.getFOM();
		if( fom == null )
			return; // not joined (any more), nothing to extend

		// The RTI has already accepted these modules against the same model, so the dry run
		// is only a guard against leaving our copy half merged should that ever not hold.
		List<ObjectModel> modules = notice.getModules();
		ModelMerger.mergeDryRun( fom, modules );
		ModelMerger.merge( fom, modules );
		logger.debug( "FOM extended with %d module(s) brought by a joining federate",
		              modules.size() );
	}

	//----------------------------------------------------------
	//                     STATIC METHODS
	//----------------------------------------------------------
}
