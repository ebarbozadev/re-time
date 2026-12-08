param(
    [Parameter(Mandatory = $true)]
    [ValidateRange(1, 2100000000)]
    [int]$VersionCode,
    [ValidatePattern('^[0-9A-Za-z][0-9A-Za-z.+_-]*$')]
    [string]$VersionName = "0.1.0-internal.$VersionCode"
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (!$env:JAVA_HOME) { $env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User') }
if (!$env:ANDROID_HOME) { $env:ANDROID_HOME = [Environment]::GetEnvironmentVariable('ANDROID_HOME', 'User') }
if (!$env:JAVA_HOME -or !(Test-Path "$env:JAVA_HOME/bin/java.exe")) { throw 'Configure JDK 17 / JAVA_HOME.' }

Push-Location $root
try {
    $jar = Join-Path $root 'gradle/wrapper/gradle-wrapper.jar'
    $expected = '81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f'
    if ((Get-FileHash -Algorithm SHA256 $jar).Hash.ToLowerInvariant() -ne $expected) {
        throw 'Gradle Wrapper JAR checksum mismatch.'
    }
    & ./gradlew.bat --no-daemon :shared:testDebugUnitTest :androidApp:bundleRelease :androidApp:assembleRelease "-PretimeVersionCode=$VersionCode" "-PretimeVersionName=$VersionName"
    if ($LASTEXITCODE -ne 0) { throw 'Release build or unit tests failed.' }
    foreach ($artifact in @('androidApp/build/outputs/bundle/release/androidApp-release.aab', 'androidApp/build/outputs/apk/release/androidApp-release.apk')) {
        if (!(Test-Path $artifact)) { throw "Artifact missing: $artifact" }
        Get-FileHash -Algorithm SHA256 $artifact | Select-Object Path, Hash
    }
    Write-Host "Signed release $VersionName ($VersionCode) generated. No upload or publication performed."
} finally {
    Pop-Location
}
