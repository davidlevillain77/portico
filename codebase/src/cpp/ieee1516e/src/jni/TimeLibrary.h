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
#ifndef TIMELIBRARY_H_
#define TIMELIBRARY_H_

#include <memory>
#include <string>
#include "RTI/LogicalTimeFactory.h"

namespace portico1516e
{
	/**
	 * Ask the logical time library that is loaded in this process (libfedtime1516e) for the
	 * factory of the named time implementation. That library is the one piece of an RTI that
	 * a federate may replace with its own, so the RTI library does not link to it: it is
	 * looked up at run time. Returns an empty pointer if no such library is loaded or it
	 * does not know the name.
	 */
	std::auto_ptr<rti1516e::LogicalTimeFactory>
	makeFactoryFromTimeLibrary( const std::wstring& implementationName );
}

#endif /* TIMELIBRARY_H_ */
