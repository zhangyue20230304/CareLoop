# Android development setup

This repository is already an Android Gradle project. Open the folder `D:\pet (2)` in Android Studio, then let Gradle sync.

## Required tools

- Android Studio with bundled JDK 17, or any local JDK 17.
- Android SDK platform API 34 for the current project settings.
- Android SDK Build Tools.
- A phone with USB debugging enabled, or an Android emulator.

## Current local configuration

`local.properties` is configured for this Windows user:

```properties
sdk.dir=C\:\\Users\\zyue\\AppData\\Local\\Android\\Sdk
```

If Android Studio is installed elsewhere, keep this SDK path or regenerate `local.properties` by opening the project in Android Studio.

## Build from PowerShell

If Android Studio is installed in the default location:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat assembleDebug
```

If you use a standalone JDK 17, set `JAVA_HOME` to that JDK folder instead.

## Install and launch on a phone

```powershell
adb devices
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.pet.desktop/.ui.main.MainActivity
```

On the phone, grant overlay, notification, microphone, and camera permissions when prompted. The floating pet feature needs the overlay permission.

## Notes for this machine

At the time this setup file was created, Gradle could not run because no `java.exe` was available in `PATH` and `JAVA_HOME` was not set. The installed SDK also showed only `android-36.1`; because the project uses `compileSdk = 34`, install Android SDK Platform 34 in Android Studio SDK Manager before building.
