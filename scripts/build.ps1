param([switch]$Device)
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (Test-Path .tools/sdk) {
    $env:JAVA_HOME=(Get-ChildItem .tools/jdk* -Directory | Select-Object -First 1).FullName
    $env:ANDROID_HOME="$PWD\.tools\sdk"
    $env:ANDROID_USER_HOME="$PWD\.tools\android"
    $env:ANDROID_AVD_HOME="$PWD\.tools\android\avd"
    $env:GRADLE_USER_HOME="$PWD\.tools\cache"
}
$tasks=@('assembleDebug','testDebugUnitTest','lintDebug')
if ($Device) { $tasks += 'connectedDebugAndroidTest' }
& .\gradlew.bat @tasks
exit $LASTEXITCODE
