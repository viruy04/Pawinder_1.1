param(
    [Parameter(Mandatory)][string]$InputDirectory,
    [Parameter(Mandatory)][string]$OutputDirectory,
    [Parameter(Mandatory)][string]$Revision
)
$ErrorActionPreference = 'Stop'
if ($Revision -notmatch '^[0-9a-f]{40}$') { throw 'Expected full Git commit SHA' }
$metadataPath = Join-Path $InputDirectory 'output-metadata.json'
$metadata = Get-Content -LiteralPath $metadataPath -Raw | ConvertFrom-Json
$items = @($metadata.elements)
if ($metadata.variantName -ne 'debug' -or $items.Count -ne 1) { throw 'Expected one debug APK' }
$entry = $items[0]
if ($entry.outputFile -ne [IO.Path]::GetFileName($entry.outputFile) -or $entry.outputFile -notmatch '\.apk$') { throw 'Invalid APK filename' }
$apk = Join-Path $InputDirectory $entry.outputFile
if (-not (Test-Path -LiteralPath $apk -PathType Leaf)) { throw 'APK not found' }
if (Test-Path -LiteralPath $OutputDirectory) { throw 'Output directory must not exist' }
$bundle = Join-Path $OutputDirectory 'bundle'
New-Item -ItemType Directory -Path $bundle -Force | Out-Null
Copy-Item -LiteralPath $apk -Destination $bundle
Copy-Item -LiteralPath $metadataPath -Destination $bundle
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'INSTALL-debug.md') -Destination $bundle
$sha = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
$utf8 = [Text.UTF8Encoding]::new($false)
[IO.File]::WriteAllText((Join-Path $bundle 'SHA256SUMS'), "$sha  $($entry.outputFile)" + [Environment]::NewLine, $utf8)
$manifest = [ordered]@{
    revision = $Revision
    applicationId = $metadata.applicationId
    versionName = $entry.versionName
    versionCode = $entry.versionCode
    minSdk = $metadata.minSdkVersionForDexing
    variant = $metadata.variantName
    apk = $entry.outputFile
    sha256 = $sha
}
[IO.File]::WriteAllText((Join-Path $bundle 'package.json'), ($manifest | ConvertTo-Json), $utf8)
$zip = Join-Path $OutputDirectory 'Pawinder-debug-package.zip'
Compress-Archive -Path (Join-Path $bundle '*') -DestinationPath $zip
"PACKAGE=$zip"
$manifest | ConvertTo-Json
