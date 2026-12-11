@echo off
rem ---------------------------------------------------------------------------
rem  package.bat
rem  Zips the distribution built by compile-run.bat (or "ant sandbox") into
rem  dist\hla-hub-<version>-win64.zip, ready to hand to a user. The user guide
rem  (Guide-de-demarrage.pdf) sits at the root of the archive.
rem ---------------------------------------------------------------------------
setlocal
cd /d "%~dp0"

set "NAME="
for /d %%D in ("dist\hla-hub-*") do if exist "%%D\bin\rtiexec.bat" set "NAME=%%~nxD"
if not defined NAME (
	echo [ERROR] No distribution found in dist\. Run compile-run.bat first.
	exit /b 1
)
if not exist "dist\%NAME%\bin\vc14_3\librti1516e64.dll" (
	echo [WARNING] The C++ libraries are missing: this package will only serve Java federates.
)

set "ZIP=dist\%NAME%-win64.zip"
if exist "%ZIP%" del "%ZIP%"
echo Creating %ZIP% ...
tar -a -c -f "%ZIP%" -C dist --exclude "%NAME%/logs" "%NAME%"
if errorlevel 1 (
	echo [ERROR] Could not create the archive.
	exit /b 1
)
echo Done: %CD%\%ZIP%
endlocal
