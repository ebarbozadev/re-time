$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    $jar = Join-Path $root "gradle/wrapper/gradle-wrapper.jar"
    $expected = "ad16bca46cb71bb5887c546860d93992aeee35c1fdaf4a242b0a612375d937e0"
    if ((Get-FileHash -Algorithm SHA256 $jar).Hash.ToLowerInvariant() -ne $expected) {
        throw "Gradle Wrapper JAR checksum mismatch."
    }
    & .\gradlew.bat --version
    if ($LASTEXITCODE -ne 0) { throw "Gradle Wrapper failed." }
    & .\gradlew.bat --no-daemon :androidApp:assembleDebug :shared:testDebugUnitTest
    if ($LASTEXITCODE -ne 0) { throw "Android build or tests failed." }
    $apk = Join-Path $root "androidApp/build/outputs/apk/debug/androidApp-debug.apk"
    if (!(Test-Path $apk)) { throw "Expected debug APK not found." }
    Write-Host "Build and test tasks completed. APK: $apk"
    Write-Host "Physical device and iOS validation remain separate."
} finally {
    Pop-Location
}
