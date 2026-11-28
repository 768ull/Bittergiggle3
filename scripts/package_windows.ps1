$ErrorActionPreference = "Stop"

$root = (Resolve-Path ".").Path
$dist = Join-Path $root "dist\Bittergiggle"
$packages = Join-Path $root "dist-packages\windows"
New-Item -ItemType Directory -Force -Path $packages | Out-Null
if (!(Test-Path (Join-Path $dist "Bittergiggle.exe"))) { throw "PyInstaller desktop app was not found" }

$pf86 = [Environment]::GetEnvironmentVariable("ProgramFiles(x86)")
$pf64 = [Environment]::GetFolderPath("ProgramFiles")
$isccCandidates = @(
    (Join-Path $pf86 "Inno Setup 6\ISCC.exe"),
    (Join-Path $pf64 "Inno Setup 6\ISCC.exe")
)
$isccPath = $isccCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (!$isccPath) {
    choco install innosetup --yes --no-progress
    if ($LASTEXITCODE -ne 0) { throw "Chocolatey failed to install Inno Setup" }
    $isccPath = $isccCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (!$isccPath) { throw "Inno Setup compiler ISCC.exe was not found" }

$wixCandidates = @(
    (Join-Path $pf86 "WiX Toolset v3.14\bin\heat.exe"),
    (Join-Path $pf86 "WiX Toolset v3.11\bin\heat.exe"),
    (Join-Path $pf64 "WiX Toolset v3.14\bin\heat.exe"),
    (Join-Path $pf64 "WiX Toolset v3.11\bin\heat.exe")
)
$heatPath = $wixCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (!$heatPath) {
    choco install wixtoolset --yes --no-progress
    if ($LASTEXITCODE -ne 0) { throw "Chocolatey failed to install WiX Toolset" }
    $heatPath = $wixCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (!$heatPath) { throw "WiX heat.exe was not found" }
$wixBin = Split-Path $heatPath -Parent
$candle = Join-Path $wixBin "candle.exe"
$light = Join-Path $wixBin "light.exe"
if (!(Test-Path $candle) -or !(Test-Path $light)) { throw "WiX candle/light tools were not found" }

$env:APP_SOURCE = $dist
& $isccPath (Join-Path $root "desktop\windows_installer.iss")
if ($LASTEXITCODE -ne 0) { throw "Inno Setup compilation failed" }

$temp = Join-Path $env:RUNNER_TEMP "bittergiggle-wix"
New-Item -ItemType Directory -Force -Path $temp | Out-Null
Push-Location $temp
try {
    & $heatPath dir $dist -cg AppFiles -gg -sfrag -srd -dr INSTALLFOLDER -var var.SourceDir -out Files.wxs
    if ($LASTEXITCODE -ne 0) { throw "WiX heat failed" }
    Copy-Item (Join-Path $root "desktop\windows_product.wxs") "Product.wxs"
    & $candle -nologo -arch x64 "-dSourceDir=$dist" Product.wxs Files.wxs
    if ($LASTEXITCODE -ne 0) { throw "WiX candle failed" }
    $msi = Join-Path $packages "Bittergiggle-for-the-Windows-x64.msi"
    & $light -nologo -out $msi Product.wixobj Files.wixobj
    if ($LASTEXITCODE -ne 0) { throw "WiX light failed" }
} finally { Pop-Location }

Compress-Archive -Path (Join-Path $dist "*") -DestinationPath (Join-Path $packages "Bittergiggle-for-the-Windows-Portable-x64.zip") -CompressionLevel Optimal -Force
$expected = @("Bittergiggle-for-the-Windows-Setup.exe", "Bittergiggle-for-the-Windows-x64.msi", "Bittergiggle-for-the-Windows-Portable-x64.zip")
foreach ($name in $expected) {
    $file = Join-Path $packages $name
    if (!(Test-Path $file)) { throw "Expected Windows package was not created: $name" }
    $size = (Get-Item $file).Length
    if ($size -lt 100000) { throw "Windows package is unexpectedly small: $name ($size bytes)" }
    Write-Host "$name : $size bytes"
}

# Smoke-test the actual installer and the bundled Qt/WebEngine runtime.
$smokeInstall = Join-Path $env:RUNNER_TEMP "Bittergiggle-Setup-SmokeTest"
if (Test-Path $smokeInstall) { Remove-Item -LiteralPath $smokeInstall -Recurse -Force }
$setupExe = Join-Path $packages "Bittergiggle-for-the-Windows-Setup.exe"
$setupLog = Join-Path $env:RUNNER_TEMP "Bittergiggle-Setup-SmokeTest.log"
$setupArgs = @("/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART", "/SP-", "/DIR=$smokeInstall", "/LOG=$setupLog")
$setupProcess = Start-Process -FilePath $setupExe -ArgumentList $setupArgs -Wait -PassThru -WindowStyle Hidden
if ($setupProcess.ExitCode -ne 0) {
    if (Test-Path $setupLog) { Get-Content $setupLog -Tail 100 | Write-Host }
    throw "Inno Setup smoke-test failed with exit code $($setupProcess.ExitCode)"
}
$installedExe = Join-Path $smokeInstall "Bittergiggle.exe"
if (!(Test-Path $installedExe)) { throw "Installed executable was not found in the smoke-test directory" }
if (!(Test-Path (Join-Path $smokeInstall "_internal\PySide6"))) { throw "Qt/PySide6 runtime was not included in the installer" }
if (!(Test-Path (Join-Path $smokeInstall "_internal\base_library.zip"))) { throw "Python runtime archive is missing from the installer" }
$qtSourceDll = Join-Path $dist "_internal\PySide6\Qt6ShaderTools.dll"
$qtInstalledDll = Join-Path $smokeInstall "_internal\PySide6\Qt6ShaderTools.dll"
if (!(Test-Path $qtSourceDll)) { throw "Qt6ShaderTools.dll is missing from the PyInstaller build" }
if (!(Test-Path $qtInstalledDll)) { throw "Qt6ShaderTools.dll is missing from the installed package" }
$sourceQtHash = (Get-FileHash -LiteralPath $qtSourceDll -Algorithm SHA256).Hash
$installedQtHash = (Get-FileHash -LiteralPath $qtInstalledDll -Algorithm SHA256).Hash
if ($sourceQtHash -ne $installedQtHash) { throw "Qt6ShaderTools.dll changed during installer extraction (SHA-256 mismatch)" }
Write-Host "Qt6ShaderTools.dll SHA-256 verified after installation: $installedQtHash"
$webEngineProcess = Get-ChildItem -LiteralPath (Join-Path $smokeInstall "_internal") -Filter "QtWebEngineProcess.exe" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
if (!$webEngineProcess) { throw "QtWebEngineProcess.exe was not bundled" }
$env:QT_QPA_PLATFORM = "offscreen"
$appProcess = Start-Process -FilePath $installedExe -ArgumentList "--self-test" -Wait -PassThru -WindowStyle Hidden
if ($appProcess.ExitCode -ne 0) { throw "Installed Windows application self-test failed with exit code $($appProcess.ExitCode)" }
try { Remove-Item -LiteralPath $smokeInstall -Recurse -Force -ErrorAction Stop }
catch { Write-Warning "Smoke-test folder could not be fully removed; runner will discard it: $_" }
