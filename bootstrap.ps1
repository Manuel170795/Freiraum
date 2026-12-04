$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$root = $PSScriptRoot
$tools = Join-Path $root '.tools'
New-Item -ItemType Directory -Force -Path $tools | Out-Null
function Fetch($url, $name) {
    $target = Join-Path $tools $name
    if (!(Test-Path -LiteralPath $target)) {
        Write-Host "Downloading $name"
        Invoke-WebRequest -Uri $url -OutFile $target
    }
    return $target
}
if (!(Test-Path "$tools/jdk")) {
    $zip = Fetch 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' 'jdk.zip'
    Expand-Archive -LiteralPath $zip -DestinationPath "$tools/java-unpack" -Force
    $jdk = Get-ChildItem "$tools/java-unpack" -Directory | Select-Object -First 1
    Move-Item -LiteralPath $jdk.FullName -Destination "$tools/jdk"
}
if (!(Test-Path "$tools/gradle-8.13")) {
    $zip = Fetch 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' 'gradle.zip'
    Expand-Archive -LiteralPath $zip -DestinationPath $tools -Force
}
if (!(Test-Path "$tools/android-sdk/cmdline-tools/latest/bin/sdkmanager.bat")) {
    $zip = Fetch 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' 'android-tools.zip'
    Expand-Archive -LiteralPath $zip -DestinationPath "$tools/android-unpack" -Force
    New-Item -ItemType Directory -Force -Path "$tools/android-sdk/cmdline-tools" | Out-Null
    Move-Item -LiteralPath "$tools/android-unpack/cmdline-tools" -Destination "$tools/android-sdk/cmdline-tools/latest"
}
$env:JAVA_HOME = "$tools/jdk"
$env:ANDROID_HOME = "$tools/android-sdk"
$env:GRADLE_USER_HOME = "$tools/gradle-home"
1..20 | ForEach-Object { 'y' } | & "$tools/android-sdk/cmdline-tools/latest/bin/sdkmanager.bat" --sdk_root="$tools/android-sdk" --licenses | Out-Null
& "$tools/android-sdk/cmdline-tools/latest/bin/sdkmanager.bat" --sdk_root="$tools/android-sdk" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
if ($LASTEXITCODE -ne 0) { throw 'SDK installation failed' }
Invoke-RestMethod 'https://api.github.com/repos/TeamNewPipe/NewPipeExtractor/releases/latest' | ConvertTo-Json -Depth 10 | Set-Content "$tools/extractor-release.json"
Write-Output 'Android toolchain ready'
