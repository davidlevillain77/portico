@echo off
rem ---------------------------------------------------------------------------
rem  compile-run.bat
rem  Fetches the latest sources, builds everything (Java and C++) and starts
rem  the RTI. Any arguments are passed on to the RTI (e.g. --http-port 9000).
rem ---------------------------------------------------------------------------
setlocal
cd /d "%~dp0"

rem --- 1. Java 21 -------------------------------------------------------------
rem Ant compiles with the JDK it runs on, so JAVA_HOME has to be a JDK 21.
call :checkjava
if not errorlevel 1 goto javaok
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-21*") do set "JAVA_HOME=%%D"
call :checkjava
if not errorlevel 1 goto javaok
echo [ERROR] No JDK 21 found. Set JAVA_HOME to a JDK 21 and run this again.
goto failed
:javaok
echo Using JDK: %JAVA_HOME%

rem --- 2. Visual Studio 2022 --------------------------------------------------
rem The build finds Visual Studio through VS170COMNTOOLS. Ask vswhere when it
rem has not been set (it is only set in a Developer Command Prompt).
if defined VS170COMNTOOLS goto vsok
set "VSWHERE=%ProgramFiles(x86)%\Microsoft Visual Studio\Installer\vswhere.exe"
if not exist "%VSWHERE%" goto novs
for /f "usebackq delims=" %%I in (`"%VSWHERE%" -version [17.0^,18.0^) -products * -latest -property installationPath`) do set "VS170COMNTOOLS=%%I\Common7\Tools\"
rem No Visual Studio 2022: a Visual Studio 2026 (v18) builds the same libraries.
if defined VS170COMNTOOLS goto vsok
for /f "usebackq delims=" %%I in (`"%VSWHERE%" -version [18.0^,19.0^) -products * -latest -property installationPath`) do set "VS170COMNTOOLS=%%I\Common7\Tools\"
:vsok
if defined VS170COMNTOOLS echo Using Visual Studio tools: %VS170COMNTOOLS%
if defined VS170COMNTOOLS goto pull
:novs
echo [WARNING] Visual Studio 2022 or 2026 was not found: the C++ libraries will be skipped.

rem --- 3. Latest sources ------------------------------------------------------
:pull
echo.
echo === git pull ===
git pull
if errorlevel 1 (
	echo [ERROR] git pull failed. Fix the problem above and run this again.
	goto failed
)

rem --- 4. Build ---------------------------------------------------------------
echo.
echo === Build ===
rem The C++ build does not notice header changes, so always rebuild it from scratch
if exist build\cpp rmdir /s /q build\cpp
call ant.bat sandbox
if errorlevel 1 (
	echo [ERROR] The build failed. The RTI was not started.
	goto failed
)

rem --- 5. Start the RTI -------------------------------------------------------
rem The RTI is started from inside its own directory, so that it picks up the
rem RTI.rid that sits there and writes its logs there.
set "RTIDIR="
for /d %%D in ("dist\hla-hub-*") do if exist "%%D\bin\rtiexec.bat" set "RTIDIR=%%D"
if not defined RTIDIR (
	echo [ERROR] Could not find dist\hla-hub-*\bin\rtiexec.bat after the build.
	goto failed
)
cd /d "%RTIDIR%"
echo.
echo === Starting the RTI from %CD% ===
call bin\rtiexec.bat %*
endlocal
exit /b %errorlevel%

:failed
endlocal
exit /b 1

rem Succeeds (errorlevel 0) when JAVA_HOME points at a JDK 21
:checkjava
if not defined JAVA_HOME exit /b 1
if not exist "%JAVA_HOME%\bin\javac.exe" exit /b 1
"%JAVA_HOME%\bin\javac.exe" -version 2>&1 | findstr /b /c:"javac 21" >nul
exit /b %errorlevel%
