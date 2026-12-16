# Run locally on Windows. Requires JDK 17+ and authenticated GitHub CLI with repository admin rights.
# Never share the keystore or password. Keep encrypted backups.
$ErrorActionPreference = 'Stop'
$repo = 'ZielonyUczen/Treasure-Quest-OS'
Get-Command gh,keytool -ErrorAction Stop | Out-Null
function Check-Exit([string]$step) {
    if ($LASTEXITCODE -ne 0) { throw "Failed: $step" }
}
gh auth status
Check-Exit 'gh auth'
$variables = gh variable list --repo $repo --json name,value
Check-Exit 'read repository variables'
$existing = ($variables | ConvertFrom-Json | Where-Object { $_.name -eq 'TQ_ANDROID_CERT_SHA256' }).value
$secrets = gh secret list --repo $repo --json name
Check-Exit 'read repository secret names'
$existingSecrets = @($secrets | ConvertFrom-Json | Where-Object { $_.name -in @('TQ_ANDROID_KEYSTORE_B64','TQ_ANDROID_KEYSTORE_PASSWORD') })
$dir = Join-Path $env:LOCALAPPDATA 'TreasureQuestOS\signing'
$store = Join-Path $dir 'treasurequest.p12'
if (($existing -or $existingSecrets.Count -gt 0) -and -not (Test-Path -LiteralPath $store)) {
    throw 'Existing signing configuration detected. Restore the original keystore; do not create a replacement.'
}
if (-not $existing -and $existingSecrets.Count -gt 0) { throw 'Existing secrets without certificate pin. Verify ownership and recover the original configuration before continuing.' }
New-Item -ItemType Directory -Path $dir -Force | Out-Null
$secure = Read-Host 'Enter existing password or choose a new password (minimum 16 printable ASCII characters). Keep it in a password manager' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
$cert = $null
try {
    $env:TQ_ANDROID_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    if ($env:TQ_ANDROID_KEYSTORE_PASSWORD -cnotmatch '^[\x21-\x7E]{16,}$') { throw 'Password must contain at least 16 printable ASCII characters without spaces.' }
    if (-not (Test-Path -LiteralPath $store)) {
        keytool -genkeypair -storetype PKCS12 -keystore $store -alias treasurequest -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Treasure Quest OS' -storepass:env TQ_ANDROID_KEYSTORE_PASSWORD -keypass:env TQ_ANDROID_KEYSTORE_PASSWORD
        Check-Exit 'generate keystore'
    }
    $cert = [IO.Path]::GetTempFileName()
    keytool -exportcert -storetype PKCS12 -keystore $store -alias treasurequest -storepass:env TQ_ANDROID_KEYSTORE_PASSWORD -file $cert
    Check-Exit 'export public certificate'
    $pin = (Get-FileHash -LiteralPath $cert -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($existing -and $existing.ToLowerInvariant() -ne $pin) { throw 'Local keystore differs from the pinned signer. Stop; restore original key.' }
    gh variable set TQ_ANDROID_CERT_SHA256 --repo $repo --body $pin
    Check-Exit 'pin certificate'
    [Convert]::ToBase64String([IO.File]::ReadAllBytes($store)) | gh secret set TQ_ANDROID_KEYSTORE_B64 --repo $repo
    Check-Exit 'upload encrypted repository secret'
    $env:TQ_ANDROID_KEYSTORE_PASSWORD | gh secret set TQ_ANDROID_KEYSTORE_PASSWORD --repo $repo
    Check-Exit 'upload password secret'
    Write-Host "Certificate pinned: $pin"
    Write-Host "Back up the keystore securely: $store"
    Write-Host 'Trigger the Android workflow on p7/adventure-ui after the code is pushed.'
} finally {
    if ($cert) { Remove-Item -LiteralPath $cert -Force -ErrorAction SilentlyContinue }
    Remove-Item Env:TQ_ANDROID_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}
