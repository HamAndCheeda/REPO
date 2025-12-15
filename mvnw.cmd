@echo off
setlocal
set MAVEN_PROJECT_BASEDIR=%~dp0
set MAVEN_WRAPPER_DIR=%MAVEN_PROJECT_BASEDIR%.mvn\wrapper
if not exist "%MAVEN_WRAPPER_DIR%\maven-wrapper.jar" (
  echo maven-wrapper.jar not found in %MAVEN_WRAPPER_DIR%
  echo Run ".mvn\wrapper\download-wrapper.ps1" to fetch the jar, or download it manually.
  exit /b 1
)

"%JAVA_HOME%\bin\java" -jar "%MAVEN_WRAPPER_DIR%\maven-wrapper.jar" %*
if %ERRORLEVEL% neq 0 exit /b %ERRORLEVEL%
