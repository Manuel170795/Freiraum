param([switch]$Verify)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$env:JAVA_HOME = "$root/.tools/jdk"
$env:ANDROID_HOME = "$root/.tools/android-sdk"
$env:GRADLE_USER_HOME = "$root/.tools/gradle-home"
Set-Location -LiteralPath $root
if (!(Test-Path "$env:JAVA_HOME/bin/java.exe")) { throw 'Zuerst bootstrap.ps1 ausführen.' }
New-Item -ItemType Directory -Force -Path "$root/.signing" | Out-Null
if (!(Test-Path "$root/.signing/development.jks")) {
    & "$env:JAVA_HOME/bin/keytool.exe" -genkeypair -keystore "$root/.signing/development.jks" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Freiraum Development,O=Freiraum,C=AT'
    if ($LASTEXITCODE -ne 0) { throw 'Signing key generation failed' }
}
$sdkPath = $env:ANDROID_HOME.Replace('\','/')
Set-Content -LiteralPath "$root/local.properties" -Value "sdk.dir=$sdkPath" -Encoding ascii
$tasks = @('assembleDebug','testDebugUnitTest','lintDebug','exportDependencySources')
if ($Verify) { $tasks += 'liveCheck' }
& "$root/.tools/gradle-8.13/bin/gradle.bat" --no-daemon --console=plain @tasks
if ($LASTEXITCODE -ne 0) { throw 'Android build/checks failed' }
New-Item -ItemType Directory -Force -Path "$root/output" | Out-Null
Copy-Item -LiteralPath "$root/app/build/outputs/apk/debug/app-debug.apk" -Destination "$root/output/Freiraum-1.1.1.apk" -Force
& "$env:ANDROID_HOME/build-tools/35.0.0/apksigner.bat" verify --verbose "$root/output/Freiraum-1.1.1.apk"
if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed' }
Get-FileHash -LiteralPath "$root/output/Freiraum-1.1.1.apk" -Algorithm SHA256
& "$root/package-source.ps1"
