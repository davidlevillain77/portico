/*
 *   Copyright 2012 The Portico Project
 *
 *   This file is part of portico.
 *
 *   portico is free software; you can redistribute it and/or modify
 *   it under the terms of the Common Developer and Distribution License(CDDL)
 *   as published by Sun Microsystems. For more information see the LICENSE file.
 *
 *   Use of this software is strictly AT YOUR OWN RISK!!!
 *   If something bad happens you do not have permission to come crying to me.
 *  (that goes for your lawyer as well)
 *
 */
#include <cstring>
#include "common.h"
#include "types/time/TimeImplementations.h"

IEEE1516E_NS_START

//------------------------------------------------------------------------------------------
//                                       CONSTRUCTORS                                       
//------------------------------------------------------------------------------------------
HLAinteger64Interval::HLAinteger64Interval()
	: LogicalTimeInterval()
{
	this->_impl = new HLAinteger64IntervalImpl();
	this->_impl->time = 0;
}

HLAinteger64Interval::HLAinteger64Interval( Integer64 value )
{
	this->_impl = new HLAinteger64IntervalImpl();
	this->_impl->time = value;
}

HLAinteger64Interval::HLAinteger64Interval( const LogicalTimeInterval& rhs )
	: LogicalTimeInterval(rhs)
{
	this->_impl = new HLAinteger64IntervalImpl();
	this->_impl->time = ((HLAinteger64Interval)rhs)._impl->time;
}

HLAinteger64Interval::HLAinteger64Interval( const HLAinteger64Interval& rhs )
{
	this->_impl = new HLAinteger64IntervalImpl();
	this->_impl->time = rhs._impl->time;
}

// Destructor
HLAinteger64Interval::~HLAinteger64Interval() throw()
{
	delete this->_impl;
}

//------------------------------------------------------------------------------------------
//                                     INSTANCE METHODS
//------------------------------------------------------------------------------------------
Integer64 HLAinteger64Interval::getInterval() const
{
	return this->_impl->time;
}

void HLAinteger64Interval::setInterval( Integer64 value )
{
	this->_impl->time = value;
}

HLAinteger64Interval& HLAinteger64Interval::operator=( const HLAinteger64Interval& value )
	throw( InvalidLogicalTimeInterval )
{
	this->_impl->time = value._impl->time;
	return *this;
}

HLAinteger64Interval::operator Integer64() const
{
	return this->_impl->time;
}

////////////////////////////////////////////////////////////
//////////////// Inherited from LogicalTime //////////////// 
////////////////////////////////////////////////////////////
// Basic accessors/mutators
void HLAinteger64Interval::setZero()
{
	this->setInterval( 0 );
}

bool HLAinteger64Interval::isZero() const
{
	return this->getInterval() == 0;
}

void HLAinteger64Interval::setEpsilon()
{
	this->setInterval( HLA_TIME_INTEGER_MIN );
}

bool HLAinteger64Interval::isEpsilon() const
{
	return this->getInterval() == HLA_TIME_INTEGER_MIN;
}

// Generates an encoded value that can be used to send
// LogicalTimeIntervals to other federates in updates or interactions
VariableLengthData HLAinteger64Interval::encode() const
{
	char buffer[8];
	encode( buffer, 8 );
	return VariableLengthData( buffer, 8 );
}

// Alternate encode for directly filling a buffer
// Return the length of encoded data
size_t HLAinteger64Interval::encode( void* buffer, size_t bufferSize ) const
	throw( CouldNotEncode )
{
	// the standard encoding: 8 bytes, most significant first
	if( buffer == NULL || bufferSize < 8 )
		throw CouldNotEncode( L"Buffer too small to encode a 64 bit time" );

	unsigned long long bits = (unsigned long long)getInterval();
	unsigned char* bytes = (unsigned char*)buffer;
	for( int i = 7; i >= 0; i-- )
	{
		bytes[i] = (unsigned char)(bits & 0xFF);
		bits >>= 8;
	}

	return 8;
}

// The length of the encoded data
size_t HLAinteger64Interval::encodedLength() const
{
	return 8;
}

// Decode encodedValue into self
void HLAinteger64Interval::decode( const VariableLengthData& encoded )
	throw( InternalError, CouldNotDecode )
{
	decode( (void*)encoded.data(), encoded.size() );
}

// Decode encodedValue into self
// Alternate decode that reads directly from a buffer
void HLAinteger64Interval::decode( void* buffer, size_t bufferSize )
	throw( InternalError, CouldNotDecode )
{
	if( buffer == NULL || bufferSize < 8 )
		throw CouldNotDecode( L"Expected the 8 bytes of a 64 bit time" );

	const unsigned char* bytes = (const unsigned char*)buffer;
	unsigned long long bits = 0;
	for( int i = 0; i < 8; i++ )
		bits = (bits << 8) | bytes[i];

	setInterval( (Integer64)bits );
}

// Diagnostic string representation of time
std::wstring HLAinteger64Interval::toString() const
{
	std::wstringstream wss;
	wss << this->getInterval();
	return wss.str();
}

// Return the name of the Implementation, as needed by
// createFederationExecution.
std::wstring HLAinteger64Interval::implementationName() const
{
	return L"HLAinteger64Interval";
}

//------------------------------------------------------------------------------------------
//                                     OPERATOR OVERLOADS
//------------------------------------------------------------------------------------------
// Operators
LogicalTimeInterval& HLAinteger64Interval::operator= ( const LogicalTimeInterval& value )
	throw( InvalidLogicalTimeInterval )
{
	this->_impl->time = ((HLAinteger64Interval)value).getInterval();
	return *this;
}

LogicalTimeInterval& HLAinteger64Interval::operator+= ( const LogicalTimeInterval& addend )
	throw( IllegalTimeArithmetic, InvalidLogicalTimeInterval )
{
	this->_impl->time += ((HLAinteger64Interval)addend).getInterval();
	return *this;
}

LogicalTimeInterval& HLAinteger64Interval::operator-= ( const LogicalTimeInterval& subtrahend )
	throw( IllegalTimeArithmetic, InvalidLogicalTimeInterval )
{
	this->_impl->time -= ((HLAinteger64Interval)subtrahend).getInterval();
	return *this;
}

bool HLAinteger64Interval::operator> ( const LogicalTimeInterval& value ) const
	throw( InvalidLogicalTimeInterval )
{
	return _impl->time > ((HLAinteger64Interval)value).getInterval();
}

bool HLAinteger64Interval::operator< ( const LogicalTimeInterval& value ) const
	throw( InvalidLogicalTimeInterval )
{
	return _impl->time < ((HLAinteger64Interval)value).getInterval();
}

bool HLAinteger64Interval::operator==( const LogicalTimeInterval& value ) const
	throw( InvalidLogicalTimeInterval )
{
	return _impl->time == ((HLAinteger64Interval)value).getInterval();
}

bool HLAinteger64Interval::operator>=( const LogicalTimeInterval& value ) const
	throw( InvalidLogicalTimeInterval )
{
	return _impl->time >= ((HLAinteger64Interval)value).getInterval();
}

bool HLAinteger64Interval::operator<=( const LogicalTimeInterval& value ) const
	throw( InvalidLogicalTimeInterval )
{
	return _impl->time <= ((HLAinteger64Interval)value).getInterval();
}

// Set self to the difference between two LogicalTimes
void HLAinteger64Interval::setToDifference( const LogicalTime& minuend,
                                            const LogicalTime& subtrahend )
	throw( IllegalTimeArithmetic, InvalidLogicalTime )
{
	Integer64 one = ((HLAinteger64Time)minuend).getTime();
	Integer64 two = ((HLAinteger64Time)subtrahend).getTime();
	this->_impl->time = (two - one);
}

//------------------------------------------------------------------------------------------
//                                      STATIC METHODS
//------------------------------------------------------------------------------------------

IEEE1516E_NS_END


