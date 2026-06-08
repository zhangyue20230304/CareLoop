@echo off
setlocal

cd /d "%~dp0"

if not defined JAVA_HOME (
  if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
)

if not defined JAVA_HOME (
  if exist "D:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=D:\Program Files\Android\Android Studio\jbr"
)

if not defined JAVA_HOME (
  if exist "%ProgramFiles%\Java\jdk-17\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Java\jdk-17"
)

if not defined JAVA_HOME (
  echo JAVA_HOME is not set and no default Android Studio JBR/JDK 17 was found.
  echo Install Android Studio or JDK 17, then set JAVA_HOME and run this script again.
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"
call gradlew.bat assembleDebug
