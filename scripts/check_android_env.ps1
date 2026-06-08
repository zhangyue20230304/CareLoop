$ErrorActionPreference = "Continue"

$javaHome = $env:JAVA_HOME
if (-not $javaHome -and (Test-Path "D:\Program Files\Android\Android Studio\jbr\bin\java.exe")) {
    $javaHome = "D:\Program Files\Android\Android Studio\jbr"
}

$sdk = $env:ANDROID_HOME
if (-not $sdk) {
    $sdk = "C:\Users\zyue\AppData\Local\Android\Sdk"
}

Write-Host "Workspace: $PWD"
Write-Host "JAVA_HOME: $javaHome"
if ($javaHome -and (Test-Path "$javaHome\bin\java.exe")) {
    & "$javaHome\bin\java.exe" -version
} else {
    Write-Warning "Java was not found. Install Android Studio or JDK 17+, then set JAVA_HOME."
}

Write-Host "ANDROID_HOME: $sdk"
if (Test-Path "$sdk\platform-tools\adb.exe") {
    & "$sdk\platform-tools\adb.exe" version
} else {
    Write-Warning "adb.exe was not found under Android SDK platform-tools."
}

$platform34 = Join-Path $sdk "platforms\android-34"
if (Test-Path $platform34) {
    Write-Host "Android SDK Platform 34: installed"
} else {
    Write-Warning "Android SDK Platform 34 is missing. Install it in Android Studio SDK Manager for compileSdk = 34."
}

Write-Host "Installed SDK platforms:"
Get-ChildItem (Join-Path $sdk "platforms") -ErrorAction SilentlyContinue | ForEach-Object {
    Write-Host " - $($_.Name)"
}

Write-Host "Recommended VSCode tasks:"
Write-Host " - Android: check environment"
Write-Host " - Android: assemble debug"
Write-Host " - Android: launch app"
