@echo off
setlocal
set "BASE=%~dp0"
set "JAR=%BASE%.mvn\wrapper\maven-wrapper.jar"
if not exist "%JAR%" (
  echo Baixando Maven Wrapper na primeira execucao...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.4/maven-wrapper-3.3.4.jar' -OutFile '%JAR%'"
  if errorlevel 1 exit /b 1
)
if defined JAVA_HOME (
  set "JAVA=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA=java"
)
"%JAVA%" %MAVEN_OPTS% -Dmaven.multiModuleProjectDirectory="%BASE%" -classpath "%JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
