param([switch]$Install)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Run-Native([string]$Exe, [string[]]$Arguments) {
    & $Exe @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $Exe $Arguments" }
}
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) { throw 'Set JAVA_HOME to JDK 17.' }
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$javac = Join-Path $env:JAVA_HOME 'bin\javac.exe'
$version = & $javac -version 2>&1
if ("$version" -notmatch 'javac 17(\.|$)') { throw "JDK 17 required; found $version" }
$sdk = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk") | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
if (-not $sdk) { throw 'Install Android SDK in Android Studio.' }
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
foreach ($f in @('platforms\android-35\android.jar','build-tools\34.0.0\apksigner.bat','platform-tools\adb.exe')) {
    if (-not (Test-Path (Join-Path $sdk $f))) { throw "Missing SDK component: $f. Install using SDK Manager." }
}
$gradleHome = Join-Path $env:LOCALAPPDATA 'TreasureQuest\tools'
$gradle = Join-Path $gradleHome 'gradle-8.9\bin\gradle.bat'
if (-not (Test-Path $gradle)) {
    New-Item -ItemType Directory -Force $gradleHome | Out-Null
    $url = 'https://services.gradle.org/distributions/gradle-8.9-bin.zip'
    $zip = Join-Path $gradleHome 'gradle-8.9-bin.zip'
    Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $zip
    $expected = (Invoke-RestMethod -Uri "$url.sha256").Trim().ToLowerInvariant()
    if ($expected -notmatch '^[a-f0-9]{64}$' -or (Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Gradle checksum mismatch.' }
    Expand-Archive -Path $zip -DestinationPath $gradleHome -Force
}
New-Item -ItemType Directory -Force build-test | Out-Null
Run-Native $javac @('-d','build-test','app/src/main/java/pl/treasurequest/player/GpsGate.java','tests/GpsGateTest.java')
Run-Native $java @('-cp','build-test','pl.treasurequest.player.GpsGateTest')
if (Get-Command node -ErrorAction SilentlyContinue) { Run-Native 'node' @('tests/gps-gate.test.cjs') }
Run-Native $gradle @('--no-daemon',':app:assembleDebug',':app:lintDebug')
New-Item -ItemType Directory -Force dist | Out-Null
$apk = Join-Path $PSScriptRoot 'dist\Treasure-Quest-P4.2-debug.apk'
Copy-Item 'app/build/outputs/apk/debug/app-debug.apk' $apk -Force
Run-Native (Join-Path $sdk 'build-tools\34.0.0\apksigner.bat') @('verify','--verbose','--print-certs',$apk)
"$((Get-FileHash $apk -Algorithm SHA256).Hash.ToLowerInvariant())  Treasure-Quest-P4.2-debug.apk" | Set-Content -Encoding ascii 'dist/SHA256SUMS.txt'
Write-Host "APK: $apk"
if ($Install) {
    $adb = Join-Path $sdk 'platform-tools\adb.exe'
    Run-Native $adb @('devices','-l')
    Run-Native $adb @('install','-r',$apk)
    Run-Native $adb @('shell','am','start','-n','pl.treasurequest.player/.MainActivity')
}
