@REM Maven Wrapper batch script for Windows
@ECHO OFF
SET "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
IF NOT EXIST "%JAVA_EXE%" SET "JAVA_EXE=java.exe"
SET "MAVEN_WRAPPER_JAR=%~dp0.mvn\wrapper\maven-wrapper.jar"
"%JAVA_EXE%" "-Dmaven.multiModuleProjectDirectory=%~dp0." -cp "%MAVEN_WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
