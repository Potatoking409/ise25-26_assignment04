@echo off
setlocal

rem Maven Wrapper Script for Windows

set MAVEN_HOME=%~dp0\.mvn\wrapper
set MAVEN_WRAPPER_JAR=%MAVEN_HOME%\maven-wrapper.jar

if not exist "%MAVEN_WRAPPER_JAR%" (
    echo Maven wrapper jar not found. Please run mvnw to download it.
    exit /b 1
)

java -cp "%MAVEN_WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*