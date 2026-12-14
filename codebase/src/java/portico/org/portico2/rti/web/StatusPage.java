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
package org.portico2.rti.web;

/**
 * The single page served by the {@link StatusServer}. It is kept self-contained (no external
 * fonts, scripts or styles) because an RTI often runs on networks with no internet access.
 * Everything shown is written into the document as text, never as markup, as federate and
 * federation names come from whoever connects.
 */
final class StatusPage
{
	private StatusPage() {}

	// The page and the logos are resources of the jar rather than text blocks in this class:
	// text blocks need Java 15, and the jar must load in the Java 11 machines that some
	// simulations embed and that the C++ library then has to share.
	static final String HTML = resource( "status.html" );

	/**
	 * The page. Callers go through this method rather than the constant so that the compiler
	 * does not copy the text into their class, which would leave them serving a stale page
	 * when only this file is rebuilt.
	 */
	static String html()
	{
		return HTML.replace( "%LOGO%", LOGO_LIGHT+LOGO_DARK );
	}

	/** The product logo for light backgrounds (resources/branding) */
	private static final String LOGO_LIGHT = resource( "logo-light.svg" );

	/** The product logo for dark backgrounds (resources/branding) */
	private static final String LOGO_DARK = resource( "logo-dark.svg" );

	/** Read a text resource that sits next to this class in the jar. */
	private static String resource( String name )
	{
		try( java.io.InputStream in = StatusPage.class.getResourceAsStream(name) )
		{
			if( in == null )
				throw new IllegalStateException( "Missing resource: org/portico2/rti/web/"+name );

			java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int read;
			while( (read = in.read(buffer)) != -1 )
				out.write( buffer, 0, read );

			return new String( out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8 );
		}
		catch( java.io.IOException e )
		{
			throw new IllegalStateException( "Can't read resource: org/portico2/rti/web/"+name, e );
		}
	}
}
