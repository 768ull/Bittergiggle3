$ErrorActionPreference = "Stop"

# Create a temporary code-signing certificate in the CI user's personal store.
# The private key stays on the ephemeral GitHub runner and is never uploaded.
$certificateOptions = @{
    Type = "CodeSigningCert"
    Subject = "CN=Bittergiggle Xbox DevMode"
    CertStoreLocation = "Cert:\CurrentUser\My"
    KeyLength = 2048
    HashAlgorithm = "SHA256"
    NotAfter = (Get-Date).AddYears(5)
    KeyExportPolicy = "NonExportable"
}
$certificate = New-SelfSignedCertificate @certificateOptions

$publicCertificate = Join-Path $env:RUNNER_TEMP "Bittergiggle-Xbox-DevMode.cer"
Export-Certificate -Cert $certificate -FilePath $publicCertificate | Out-Null

$outputDirectory = Join-Path $env:RUNNER_TEMP "BittergiggleXbox-Appx"
New-Item -ItemType Directory -Force -Path $outputDirectory | Out-Null

$buildArguments = @(
    "xbox/BittergiggleXbox.csproj",
    "/m",
    "/restore",
    "/p:Configuration=Release",
    "/p:Platform=x64",
    "/p:PlatformTarget=x64",
    "/p:GenerateAppxPackageOnBuild=true",
    "/p:AppxPackageSigningEnabled=true",
    "/p:PackageCertificateThumbprint=$($certificate.Thumbprint)",
    "/p:UapAppxPackageBuildMode=SideloadOnly",
    "/p:AppxBundle=Never",
    "/p:AppxBundlePlatforms=x64",
    "/p:AppxPackageDir=$outputDirectory\"
)
msbuild @buildArguments
if ($LASTEXITCODE -ne 0) { throw "Xbox UWP build failed." }

$appPackage = Get-ChildItem -Path $outputDirectory -Filter "*.appx" -Recurse |
    Select-Object -First 1
if (!$appPackage) { throw "The Xbox .appx package was not produced." }

$bundleDirectory = Join-Path $env:GITHUB_WORKSPACE "artifacts\xbox"
New-Item -ItemType Directory -Force -Path $bundleDirectory | Out-Null
Copy-Item $appPackage.FullName (Join-Path $bundleDirectory "Bittergiggle-Xbox-DevMode-1.0.0.appx")
Copy-Item $publicCertificate (Join-Path $bundleDirectory "Bittergiggle-Xbox-DevMode.cer")
Copy-Item "xbox/README.md" (Join-Path $bundleDirectory "LEIA-ME-XBOX.txt")

$zipPath = Join-Path $bundleDirectory "Bittergiggle-Xbox-DevMode-1.0.0.zip"
Compress-Archive -Path (Join-Path $bundleDirectory "*") -DestinationPath $zipPath -CompressionLevel Optimal -Force
