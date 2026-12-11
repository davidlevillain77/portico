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
// NOTE: this file deliberately includes none of the binding's own headers, so that the
//       platform headers it needs cannot clash with them.
#ifdef _WIN32
	#ifndef WIN32_LEAN_AND_MEAN
	#define WIN32_LEAN_AND_MEAN
	#endif
	#ifndef NOMINMAX
	#define NOMINMAX
	#endif
	#include <windows.h>
#else
	#include <dlfcn.h>
#endif

#include <cstring>
#include "jni/TimeLibrary.h"

namespace portico1516e
{

typedef std::auto_ptr<rti1516e::LogicalTimeFactory> (*FactoryMaker)( const std::wstring& );

#ifdef _WIN32
/*
 * Find rti1516e::LogicalTimeFactoryFactory::makeLogicalTimeFactory among the exports of the
 * given module. The exports are searched by the readable part of the decorated name, which
 * spares us from depending on the exact decoration a given compiler version produces.
 */
static FactoryMaker findMakerIn( HMODULE module )
{
	const unsigned char* base = (const unsigned char*)module;
	const IMAGE_DOS_HEADER* dos = (const IMAGE_DOS_HEADER*)base;
	if( dos->e_magic != IMAGE_DOS_SIGNATURE )
		return NULL;

	const IMAGE_NT_HEADERS* nt = (const IMAGE_NT_HEADERS*)(base + dos->e_lfanew);
	if( nt->Signature != IMAGE_NT_SIGNATURE )
		return NULL;

	const IMAGE_DATA_DIRECTORY& entry =
		nt->OptionalHeader.DataDirectory[IMAGE_DIRECTORY_ENTRY_EXPORT];
	if( entry.VirtualAddress == 0 || entry.Size == 0 )
		return NULL;

	const IMAGE_EXPORT_DIRECTORY* exports =
		(const IMAGE_EXPORT_DIRECTORY*)(base + entry.VirtualAddress);
	const DWORD* names = (const DWORD*)(base + exports->AddressOfNames);
	for( DWORD i = 0; i < exports->NumberOfNames; i++ )
	{
		const char* symbol = (const char*)(base + names[i]);
		if( strstr(symbol,"makeLogicalTimeFactory@LogicalTimeFactoryFactory@rti1516e@@") != NULL )
			return (FactoryMaker)GetProcAddress( module, symbol );
	}

	return NULL;
}
#endif

static FactoryMaker findMaker()
{
#ifdef _WIN32
	const char* libraries[] = { "libfedtime1516e64.dll", "libfedtime1516e64d.dll",
	                            "libfedtime1516e.dll",   "libfedtime1516ed.dll" };
	for( int i = 0; i < 4; i++ )
	{
		HMODULE module = GetModuleHandleA( libraries[i] );
		if( module == NULL )
			continue;

		FactoryMaker maker = findMakerIn( module );
		if( maker != NULL )
			return maker;
	}

	return NULL;
#else
	return (FactoryMaker)dlsym( RTLD_DEFAULT,
	    "_ZN8rti1516e25LogicalTimeFactoryFactory22makeLogicalTimeFactoryERKNSt7__cxx11"
	    "12basic_stringIwSt11char_traitsIwESaIwEEE" );
#endif
}

std::auto_ptr<rti1516e::LogicalTimeFactory>
makeFactoryFromTimeLibrary( const std::wstring& implementationName )
{
	FactoryMaker maker = findMaker();
	if( maker == NULL )
		return std::auto_ptr<rti1516e::LogicalTimeFactory>();

	return maker( implementationName );
}

}
