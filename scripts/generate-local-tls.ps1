param(
    [string]$OutputDirectory = ".tls",
    [string]$Password = "changeit",
    [int]$ValidityInYears = 2,
    [switch]$TrustCertificate
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
$resolvedOutputDirectory = if ([System.IO.Path]::IsPathRooted($OutputDirectory)) {
    $OutputDirectory
} else {
    Join-Path $repoRoot $OutputDirectory
}

New-Item -ItemType Directory -Path $resolvedOutputDirectory -Force | Out-Null

$certificate = New-SelfSignedCertificate `
    -Subject "CN=localhost" `
    -DnsName "localhost" `
    -FriendlyName "I Love Shopping Local TLS" `
    -KeyAlgorithm RSA `
    -KeyLength 2048 `
    -HashAlgorithm SHA256 `
    -KeyExportPolicy Exportable `
    -NotAfter (Get-Date).AddYears($ValidityInYears) `
    -CertStoreLocation "Cert:\CurrentUser\My"

$securePassword = ConvertTo-SecureString -String $Password -AsPlainText -Force
$pfxPath = Join-Path $resolvedOutputDirectory "localhost.pfx"
$cerPath = Join-Path $resolvedOutputDirectory "localhost.cer"

Export-PfxCertificate -Cert $certificate -FilePath $pfxPath -Password $securePassword | Out-Null
Export-Certificate -Cert $certificate -FilePath $cerPath | Out-Null

$keytoolCommand = Get-Command keytool -ErrorAction SilentlyContinue
if ($null -ne $keytoolCommand) {
    $keytoolListOutput = & $keytoolCommand.Source -list -storetype PKCS12 -keystore $pfxPath -storepass $Password 2>&1
    if ($LASTEXITCODE -eq 0) {
        $currentAlias = $keytoolListOutput |
            Select-String -Pattern '^\s*([^,\r\n]+),\s+\d{1,2}\s' |
            Select-Object -First 1 |
            ForEach-Object { $_.Matches[0].Groups[1].Value.Trim() }

        if ($currentAlias -and $currentAlias -ne "localhost") {
            & $keytoolCommand.Source `
                -changealias `
                -alias $currentAlias `
                -destalias localhost `
                -keystore $pfxPath `
                -storetype PKCS12 `
                -storepass $Password `
                -keypass $Password `
                -noprompt | Out-Null
        }
    }
}

if ($TrustCertificate) {
    & certutil.exe -user -f -addstore Root $cerPath | Out-Null
}

Write-Host "Created local TLS certificate files:"
Write-Host "  PFX: $pfxPath"
Write-Host "  CER: $cerPath"
Write-Host ""
Write-Host "Use these values for local development:"
Write-Host "  SERVER_SSL_ENABLED=true"
Write-Host "  SERVER_PORT=8443"
Write-Host "  SERVER_SSL_KEY_STORE=file:../.tls/localhost.pfx"
Write-Host "  SERVER_SSL_KEY_STORE_PASSWORD=$Password"
Write-Host "  SERVER_SSL_KEY_STORE_TYPE=PKCS12"
Write-Host "  SERVER_SSL_KEY_ALIAS=localhost"
Write-Host "  SERVER_SSL_KEY_PASSWORD=$Password"
Write-Host "  COOKIE_SECURE=true"
Write-Host "  FRONTEND_URL=https://localhost:5173"
Write-Host "  GOOGLE_REDIRECT_URI=https://localhost:8443/login/oauth2/code/google"
Write-Host "  VITE_BACKEND_URL=https://localhost:8443"
Write-Host "  VITE_DEV_SERVER_HTTPS=true"
Write-Host "  VITE_DEV_SERVER_PFX_PATH=../.tls/localhost.pfx"
Write-Host "  VITE_DEV_SERVER_PFX_PASSPHRASE=$Password"
