# TAVU: creates the release keystore of NotallyXCustom and stores it as GitHub Actions secrets.
#
# Run it yourself, once, in PowerShell:
#   powershell -ExecutionPolicy Bypass -File scripts\tavu-setup-signing.ps1
#
# - The password is read from notallyxsigning.txt in your OneDrive folder (first line).
# - The keystore is written next to it as notallyx-tavu.keystore (never overwritten).
# - The secrets ANDROID_KEYSTORE_B64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS and
#   ANDROID_KEY_PASSWORD are set on TalipV/NotallyXCustom through the GitHub CLI.
# - Prints only the certificate's SHA-256 fingerprint (public), never the password.
#
# Keep a backup of the keystore and the password: without them no update can be installed over
# an installed build.

$ErrorActionPreference = 'Stop'

$repo = 'TalipV/NotallyXCustom'
$alias = 'notallyx-tavu'

$oneDrive = $env:OneDrive
if (-not $oneDrive -or -not (Test-Path $oneDrive)) { throw 'OneDrive folder not found ($env:OneDrive).' }

$passwordFile = Join-Path $oneDrive 'notallyxsigning.txt'
$keystoreFile = Join-Path $oneDrive 'notallyx-tavu.keystore'

if (-not (Test-Path $passwordFile)) { throw "Password file not found: $passwordFile" }
if (Test-Path $keystoreFile) { throw "Keystore exists already, not overwriting: $keystoreFile" }

$password = (Get-Content -Path $passwordFile -TotalCount 1 -Encoding UTF8).Trim()
if ($password.Length -lt 6) { throw 'The password in notallyxsigning.txt must have at least 6 characters.' }

$keytool = @(
    "$env:JAVA_HOME\bin\keytool.exe",
    'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe',
    'C:\Program Files (x86)\Android\openjdk\jdk-17.0.12\bin\keytool.exe'
) | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
if (-not $keytool) { throw 'keytool.exe not found (JAVA_HOME, Android Studio or the VS Android JDK).' }

$null = Get-Command gh -ErrorAction Stop
gh auth status *> $null
if ($LASTEXITCODE -ne 0) { throw 'GitHub CLI is not logged in; run "gh auth login" first.' }

# PKCS12 keystores use the store password for the key as well
$env:TAVU_SIGNING_PASSWORD = $password
try {
    # keytool writes its status to stderr; Stop would turn that into a terminating error, so relax it for this call
    $prevEap = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    & $keytool -genkeypair -v -keystore $keystoreFile -storetype PKCS12 -alias $alias `
        -keyalg RSA -keysize 4096 -validity 36500 -dname 'CN=NotallyX TAVU' `
        -storepass:env TAVU_SIGNING_PASSWORD -keypass:env TAVU_SIGNING_PASSWORD 2>$null | Out-Null
    $ErrorActionPreference = $prevEap
    if ($LASTEXITCODE -ne 0) { throw 'keytool could not create the keystore.' }

    $base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystoreFile))
    $base64 | gh secret set ANDROID_KEYSTORE_B64 -R $repo
    if ($LASTEXITCODE -ne 0) { throw 'Could not set ANDROID_KEYSTORE_B64.' }
    # --body: piping would append a line break to the password (only the keystore is piped)
    gh secret set ANDROID_KEYSTORE_PASSWORD -R $repo --body $password
    if ($LASTEXITCODE -ne 0) { throw 'Could not set ANDROID_KEYSTORE_PASSWORD.' }
    gh secret set ANDROID_KEY_PASSWORD -R $repo --body $password
    if ($LASTEXITCODE -ne 0) { throw 'Could not set ANDROID_KEY_PASSWORD.' }
    gh secret set ANDROID_KEY_ALIAS -R $repo --body $alias
    if ($LASTEXITCODE -ne 0) { throw 'Could not set ANDROID_KEY_ALIAS.' }

    $fingerprint = & $keytool -list -v -keystore $keystoreFile -alias $alias -storepass:env TAVU_SIGNING_PASSWORD |
        Select-String 'SHA256:' | Select-Object -First 1
    Write-Host "Keystore: $keystoreFile"
    Write-Host "Secrets set on $repo."
    Write-Host "Certificate $($fingerprint.Line.Trim())"
}
finally {
    Remove-Item Env:\TAVU_SIGNING_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
}
