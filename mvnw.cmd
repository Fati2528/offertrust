@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Batch Script for Windows
@REM ----------------------------------------------------------------------------
@IF "%DEBUG%" == "" @ECHO OFF
@SETLOCAL EnableExtensions EnableDelayedExpansion

SET "BASE_DIR=%~dp0"
SET "WRAPPER_JAR=%BASE_DIR%.mvn\wrapper\maven-wrapper.jar"

IF NOT EXIST "%WRAPPER_JAR%" (
  ECHO Error: Could not find %WRAPPER_JAR%
  EXIT /B 1
)

IF "%JAVA_HOME%" == "" (
  SET "JAVACMD=java"
) ELSE (
  SET "JAVACMD=%JAVA_HOME%\bin\java"
)

"%JAVACMD%" "-Dmaven.multiModuleProjectDirectory=%BASE_DIR%" -jar "%WRAPPER_JAR%" %*
EXIT /B %ERRORLEVEL%
