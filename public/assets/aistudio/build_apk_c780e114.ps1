# One-click Stress Reset APK Builder (Resumable & Retry-Safe)
# Skips android-cli.exe completely and downloads the 3 official Android SDK zips directly with resume support.

$ErrorActionPreference = "Stop"
$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Flutter = "D:\src\flutter\bin\flutter.bat"
if (-not (Test-Path $Flutter)) { $Flutter = "flutter" }

$SdkRoot = Join-Path $env:LOCALAPPDATA "Android\Sdk"
$TempDir = Join-Path $env:TEMP "stress_reset_sdk_dl"
New-Item -ItemType Directory -Force -Path $TempDir | Out-Null

function Download-Resumable {
    param(
        [string]$Url,
        [string]$OutFile,
        [string]$Label
    )
    $maxAttempts = 12
    for ($i = 1; $i -le $maxAttempts; $i++) {
        Write-Host "[$Label] Downloading (attempt $i/$maxAttempts)..." -ForegroundColor Cyan
        & curl.exe -fL -C - --retry 3 --retry-delay 2 --speed-time 25 --speed-limit 1024 -o $OutFile $Url
        if ($LASTEXITCODE -eq 0) {
            Write-Host "[$Label] Download complete!" -ForegroundColor Green
            return
        }
        Write-Host "[$Label] Connection dropped (exit $LASTEXITCODE). Resuming in 4s..." -ForegroundColor Yellow
        Start-Sleep -Seconds 4
    }
    throw "Failed to download $Label after $maxAttempts attempts. Check internet and run build_apk.ps1 again (progress is saved)."
}

function Install-SdkZip {
    param(
        [string]$Url,
        [string]$ZipName,
        [string]$TargetDir,
        [string]$VerifyFile,
        [string]$Label
    )
    if (Test-Path (Join-Path $TargetDir $VerifyFile)) {
        Write-Host "[$Label] Already installed at $TargetDir" -ForegroundColor Green
        return
    }
    $ZipPath = Join-Path $TempDir $ZipName
    Download-Resumable -Url $Url -OutFile $ZipPath -Label $Label

    $ExtractDir = Join-Path $TempDir ("extract_" + [IO.Path]::GetFileNameWithoutExtension($ZipName))
    if (Test-Path $ExtractDir) { Remove-Item -Recurse -Force $ExtractDir }
    Write-Host "[$Label] Extracting..." -ForegroundColor Cyan
    Expand-Archive -Path $ZipPath -DestinationPath $ExtractDir -Force

    $Inner = Get-ChildItem -Path $ExtractDir -Directory | Select-Object -First 1
    if (-not $Inner) { throw "Unexpected archive layout in $ZipName" }

    $ParentDir = Split-Path -Parent $TargetDir
    New-Item -ItemType Directory -Force -Path $ParentDir | Out-Null
    if (Test-Path $TargetDir) { Remove-Item -Recurse -Force $TargetDir }
    Move-Item -Path $Inner.FullName -Destination $TargetDir -Force

    Remove-Item -Recurse -Force $ExtractDir -ErrorAction SilentlyContinue
    Remove-Item -Force $ZipPath -ErrorAction SilentlyContinue
    Write-Host "[$Label] Installed to $TargetDir" -ForegroundColor Green
}

Write-Host "=== 1. Configuring Java 17 ===" -ForegroundColor Cyan
$JdkDir = Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $JdkDir) {
    Write-Host "Installing Microsoft OpenJDK 17 via winget..."
    winget install --id Microsoft.OpenJDK.17 --exact --silent --accept-package-agreements --accept-source-agreements
    $JdkDir = Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
}
if (-not $JdkDir) { throw "OpenJDK 17 not found under C:\Program Files\Microsoft" }

$env:JAVA_HOME = $JdkDir.FullName
$env:Path = "$($JdkDir.FullName)\bin;$env:Path"
[Environment]::SetEnvironmentVariable("JAVA_HOME", $JdkDir.FullName, "User")
Write-Host "JAVA_HOME = $env:JAVA_HOME" -ForegroundColor Green

Write-Host "=== 2. Installing Android SDK 36 (Resumable, skips android-cli.exe) ===" -ForegroundColor Cyan
New-Item -ItemType Directory -Force -Path $SdkRoot | Out-Null

Install-SdkZip `
    -Url "https://dl.google.com/android/repository/platform-tools_r37.0.4-win.zip" `
    -ZipName "platform-tools_r37.0.4-win.zip" `
    -TargetDir (Join-Path $SdkRoot "platform-tools") `
    -VerifyFile "adb.exe" `
    -Label "platform-tools (7.8 MB)"

Install-SdkZip `
    -Url "https://dl.google.com/android/repository/build-tools_r36_windows.zip" `
    -ZipName "build-tools_r36_windows.zip" `
    -TargetDir (Join-Path $SdkRoot "build-tools\36.0.0") `
    -VerifyFile "aapt2.exe" `
    -Label "build-tools;36.0.0 (56 MB)"

Install-SdkZip `
    -Url "https://dl.google.com/android/repository/platform-36_r02.zip" `
    -ZipName "platform-36_r02.zip" `
    -TargetDir (Join-Path $SdkRoot "platforms\android-36") `
    -VerifyFile "android.jar" `
    -Label "platforms;android-36 (62.8 MB)"

Write-Host "=== 3. Setting ANDROID_HOME & Accepting Licenses ===" -ForegroundColor Cyan
$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
$env:Path = "$SdkRoot\platform-tools;$SdkRoot\cmdline-tools\latest\bin;$env:Path"
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $SdkRoot, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $SdkRoot, "User")

$LicensesDir = Join-Path $SdkRoot "licenses"
New-Item -ItemType Directory -Force -Path $LicensesDir | Out-Null
$LicenseFile = Join-Path $LicensesDir "android-sdk-license"
@(
    "8933bad161af4178b1185d1a37fbf41ea5269c55",
    "d56f5187479451eabf01fb78af6dfcb131a6481e",
    "24333f8a63b6825ea9c5514f83c2829b004d1fee"
) | Set-Content -Path $LicenseFile -Encoding Ascii

& $Flutter config --android-sdk "$SdkRoot"
& $Flutter config --jdk-dir "$($JdkDir.FullName)"

# Update android/local.properties explicitly
$EscapedFlutter = (Split-Path -Parent (Split-Path -Parent $Flutter)).Replace('\', '\\')
$EscapedSdk = $SdkRoot.Replace('\', '\\')
@(
    "flutter.sdk=$EscapedFlutter",
    "sdk.dir=$EscapedSdk"
) | Set-Content -Path (Join-Path $ProjectDir "android\local.properties") -Encoding Ascii

Write-Host "=== 4. Building Release APK ===" -ForegroundColor Cyan
Set-Location $ProjectDir
& $Flutter build apk --release
if ($LASTEXITCODE -ne 0) {
    Write-Host "`nERROR: flutter build apk failed (exit code $LASTEXITCODE)." -ForegroundColor Red
    exit $LASTEXITCODE
}

$ApkPath = Join-Path $ProjectDir "build\app\outputs\flutter-apk\app-release.apk"
if (Test-Path $ApkPath) {
    $SizeMB = [math]::Round((Get-Item $ApkPath).Length / 1MB, 2)
    Write-Host "`nSUCCESS! Installable APK ready ($SizeMB MB):`n$ApkPath" -ForegroundColor Green
    explorer.exe "/select,$ApkPath"
} else {
    throw "Build reported success but APK not found at $ApkPath"
}
