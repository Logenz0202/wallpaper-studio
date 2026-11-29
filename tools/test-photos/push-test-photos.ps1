<#
.SYNOPSIS
  Fills a connected device or emulator's gallery with test images for Wallpaper Studio.

.DESCRIPTION
  - Test Cards: 8 framing cards drawn locally by TestCards.java (grid, centre cross, coloured
    edges, size label) in everyday and extreme shapes, plus a mock home-screen screenshot over
    black for trying the editor's "Use my home screen" overlay.
  - Test Photos: 20 stock photos from Lorem Picsum (https://picsum.photos, Unsplash photos, free
    to use), about 5 MB. Fixed photo ids, so every run gets the same images. Downloads are cached
    and skipped on later runs.

  Images go to Pictures/Test Cards and Pictures/Test Photos on the device, then the media store is
  rescanned so the system photo picker shows them straight away.

.PARAMETER Serial
  adb serial of the target device (see `adb devices`). Needed only when several are connected.

.PARAMETER CardsOnly
  Skip the stock photos (no network needed).

.PARAMETER CacheDir
  Where generated and downloaded images are kept between runs.

.EXAMPLE
  .\tools\test-photos\push-test-photos.ps1
.EXAMPLE
  .\tools\test-photos\push-test-photos.ps1 -Serial emulator-5554 -CardsOnly
#>
[CmdletBinding()]
param(
  [string]$Serial,
  [switch]$CardsOnly,
  [string]$CacheDir = (Join-Path ([IO.Path]::GetTempPath()) 'wallpaper-studio-test-photos')
)

$ErrorActionPreference = 'Stop'

function Find-Tool([string]$name, [string[]]$candidates) {
  foreach ($c in $candidates) { if ($c -and (Test-Path $c)) { return $c } }
  $cmd = Get-Command $name -ErrorAction SilentlyContinue
  if ($cmd) { return $cmd.Source }
  throw "Couldn't find $name. Install Android Studio, or put $name on PATH."
}

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Find-Tool 'adb' @((Join-Path $sdk 'platform-tools\adb.exe'))
$java = Find-Tool 'java' @(
  $(if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' }),
  (Join-Path $env:LOCALAPPDATA 'Programs\Android Studio\jbr\bin\java.exe'),
  'C:\Program Files\Android\Android Studio\jbr\bin\java.exe'
)

$adbArgs = @(if ($Serial) { '-s', $Serial })
function Invoke-Adb { & $adb @adbArgs @args; if ($LASTEXITCODE -ne 0) { throw "adb $args failed" } }

# Check exactly one device is reachable before doing any work.
$devices = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' })
if (-not $Serial -and $devices.Count -ne 1) {
  throw "Expected one connected device, found $($devices.Count). Start the emulator or pass -Serial."
}

$cards = Join-Path $CacheDir 'cards'
$photos = Join-Path $CacheDir 'photos'
New-Item -ItemType Directory -Force $cards, $photos | Out-Null

Write-Host 'Drawing test cards...'
& $java (Join-Path $PSScriptRoot 'TestCards.java') $cards | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'TestCards.java failed' }

if (-not $CardsOnly) {
  # Picsum photo ids, chosen for variety (landscapes, city, nature, objects).
  $sets = @(
    @{ Kind = 'portrait';  W = 1200; H = 1800; Ids = 10, 15, 28, 37, 54, 65, 76, 102 },
    @{ Kind = 'landscape'; W = 1800; H = 1200; Ids = 11, 16, 29, 42, 48, 84, 110 },
    @{ Kind = 'square';    W = 1500; H = 1500; Ids = 17, 64, 96, 106, 129 }
  )
  Write-Host 'Fetching stock photos (cached after the first run)...'
  $n = 1
  foreach ($set in $sets) {
    foreach ($id in $set.Ids) {
      $file = Join-Path $photos ('photo_{0:D2}_{1}.jpg' -f $n, $set.Kind)
      if (-not (Test-Path $file)) {
        $url = "https://picsum.photos/id/$id/$($set.W)/$($set.H).jpg"
        try {
          Invoke-WebRequest -Uri $url -OutFile $file -TimeoutSec 60
        } catch {
          Remove-Item $file -ErrorAction SilentlyContinue
          Write-Warning "Skipped photo $n (picsum id $id): $($_.Exception.Message)"
        }
      }
      $n++
    }
  }
}

Write-Host 'Copying to the device...'
$targets = [ordered]@{ 'Pictures/Test Cards' = $cards }
if (-not $CardsOnly) { $targets['Pictures/Test Photos'] = $photos }
foreach ($dest in $targets.Keys) {
  Invoke-Adb shell mkdir -p "'/sdcard/$dest'"
  $files = @(Get-ChildItem (Join-Path $targets[$dest] '*') -Include *.jpg, *.png)
  foreach ($f in $files) {
    # adb reports progress on stderr; keep it quiet unless the push fails.
    $out = & $adb @adbArgs push $f.FullName "/sdcard/$dest/$($f.Name)" 2>&1
    if ($LASTEXITCODE -ne 0) { throw "adb push $($f.Name) failed: $out" }
  }
  Write-Host "  $($files.Count) -> $dest"
}

# Index the new files so the photo picker sees them without a reboot.
Invoke-Adb shell content call --uri content://media --method scan_volume --arg external_primary | Out-Null

$indexed = @(& $adb @adbArgs shell content query --uri content://media/external/images/media `
    --projection relative_path | Where-Object { $_ -match 'Pictures/Test (Cards|Photos)/' })
Write-Host "Done: $($indexed.Count) test images in the device's gallery."
