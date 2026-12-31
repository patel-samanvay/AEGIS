param([switch]$Initialize, [switch]$Feed, [switch]$Build)
$ErrorActionPreference="Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)
if (Test-Path .tools/sdk) {
    $env:JAVA_HOME=(Get-ChildItem .tools/jdk* -Directory | Select-Object -First 1).FullName
    $env:ANDROID_HOME="$PWD\.tools\sdk"
    $env:ANDROID_USER_HOME="$PWD\.tools\android"
    $env:GRADLE_USER_HOME="$PWD\.tools\cache"
}
$dir="$PWD\.tools\signing"
if ($Initialize) {
    if (Test-Path $dir) { throw 'Existing key directory. Refusing to replace keys.' }
    New-Item -ItemType Directory $dir | Out-Null
    foreach($alias in @("upload","feed")) {
        $raw=New-Object byte[] 36
        $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($raw)
        $rng.Dispose()
        ConvertTo-SecureString ([Convert]::ToBase64String($raw)) -AsPlainText -Force | ConvertFrom-SecureString | Set-Content "$dir\$alias.dpapi"
    }
}
function Read-LocalPassword([string]$name) {
    $value=Get-Content "$dir\$name.dpapi" | ConvertTo-SecureString
    return [Net.NetworkCredential]::new('', $value).Password
}
try {
    if ($Initialize -or $Build) {
        $env:AEGIS_UPLOAD_STORE="$dir\upload.p12"
        $env:AEGIS_UPLOAD_PASSWORD=Read-LocalPassword "upload"
        if ($Initialize) {
            & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -alias aegis-upload -keyalg RSA -keysize 3072 -validity 12000 -storetype PKCS12 -keystore $env:AEGIS_UPLOAD_STORE -storepass:env AEGIS_UPLOAD_PASSWORD -dname "CN=AEGIS Android Upload"
            if ($LASTEXITCODE) {throw "Upload key generation failed"}
        }
    }
    if ($Feed) {
        $env:AEGIS_FEED_PASSWORD=Read-LocalPassword "feed"
        python scripts/feed.py
        if ($LASTEXITCODE) { throw "Feed generation failed" }
        $env:AEGIS_FEED_PASSWORD=$null
    }
    if ($Build) {
        & .\gradlew.bat assembleRelease bundleRelease --console=plain
        if ($LASTEXITCODE) { throw "Release build failed" }
    }
} finally {
    $env:AEGIS_UPLOAD_PASSWORD=$null
    $env:AEGIS_UPLOAD_STORE=$null
    $env:AEGIS_FEED_PASSWORD=$null
}
