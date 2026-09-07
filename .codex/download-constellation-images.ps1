$ErrorActionPreference = "Stop"

$apiUrl = "http://34.229.81.205:8080/api/astronomy/constellations"
$outputDir = Join-Path $PSScriptRoot "..\frontend\public\constellations"

$codeToLatin = @{
  AND = "Andromeda"
  ANT = "Antlia"
  APS = "Apus"
  AQL = "Aquila"
  AQR = "Aquarius"
  ARA = "Ara"
  ARI = "Aries"
  AUR = "Auriga"
  BOO = "Bootes"
  CAE = "Caelum"
  CAM = "Camelopardalis"
  CAP = "Capricornus"
  CAR = "Carina"
  CAS = "Cassiopeia"
  CEN = "Centaurus"
  CEP = "Cepheus"
  CET = "Cetus"
  CHA = "Chamaeleon"
  CIR = "Circinus"
  CMA = "CanisMajor"
  CMI = "CanisMinor"
  CNC = "Cancer"
  COL = "Columba"
  COM = "ComaBerenices"
  CRA = "CoronaAustralis"
  CRB = "CoronaBorealis"
  CRT = "Crater"
  CRU = "Crux"
  CRV = "Corvus"
  CVN = "CanesVenatici"
  CYG = "Cygnus"
  DEL = "Delphinus"
  DOR = "Dorado"
  DRA = "Draco"
  EQU = "Equuleus"
  ERI = "Eridanus"
  FOR = "Fornax"
  GEM = "Gemini"
  GRU = "Grus"
  HER = "Hercules"
  HOR = "Horologium"
  HYA = "Hydra"
  HYI = "Hydrus"
  IND = "Indus"
  LAC = "Lacerta"
  LEO = "Leo"
  LEP = "Lepus"
  LIB = "Libra"
  LMI = "LeoMinor"
  LUP = "Lupus"
  LYN = "Lynx"
  LYR = "Lyra"
  MEN = "Mensa"
  MIC = "Microscopium"
  MON = "Monoceros"
  MUS = "Musca"
  NOR = "Norma"
  OCT = "Octans"
  OPH = "Ophiuchus"
  ORI = "Orion"
  PAV = "Pavo"
  PEG = "Pegasus"
  PER = "Perseus"
  PHE = "Phoenix"
  PIC = "Pictor"
  PSA = "PiscisAustrinus"
  PSC = "Pisces"
  PUP = "Puppis"
  PYX = "Pyxis"
  RET = "Reticulum"
  SCL = "Sculptor"
  SCO = "Scorpius"
  SCT = "Scutum"
  SER = "Serpens"
  SEX = "Sextans"
  SGE = "Sagitta"
  SGR = "Sagittarius"
  TAU = "Taurus"
  TEL = "Telescopium"
  TRA = "TriangulumAustrale"
  TRI = "Triangulum"
  TUC = "Tucana"
  UMA = "UrsaMajor"
  UMI = "UrsaMinor"
  VEL = "Vela"
  VIR = "Virgo"
  VOL = "Volans"
  VUL = "Vulpecula"
}

function Invoke-CommonsQuery($query) {
  $pairs = @()
  foreach ($key in $query.Keys) {
    $pairs += "$([uri]::EscapeDataString($key))=$([uri]::EscapeDataString([string]$query[$key]))"
  }

  $uri = "https://commons.wikimedia.org/w/api.php?" + ($pairs -join "&")
  Invoke-RestMethod -Uri $uri -Headers @{ "User-Agent" = "starry-camping-asset-downloader/1.0" }
}

function Get-CommonsImageInfo($title) {
  $response = Invoke-CommonsQuery @{
    action = "query"
    format = "json"
    prop = "imageinfo"
    iiprop = "url|mime|extmetadata"
    titles = $title
  }

  $page = $response.query.pages.PSObject.Properties.Value | Select-Object -First 1
  if ($page.missing -or -not $page.imageinfo) {
    return $null
  }

  return @{
    title = $page.title
    imageinfo = $page.imageinfo[0]
  }
}

function Find-CommonsImageInfo($latinName) {
  $searchResponse = Invoke-CommonsQuery @{
    action = "query"
    format = "json"
    list = "search"
    srnamespace = "6"
    srlimit = "5"
    srsearch = "Constellation $latinName svg"
  }

  foreach ($result in $searchResponse.query.search) {
    $info = Get-CommonsImageInfo $result.title
    if ($info -and $info.imageinfo.mime -eq "image/svg+xml") {
      return $info
    }
  }

  return $null
}

function Save-ImageWithRetry($url, $targetPath) {
  $cleanUrl = ([uri]$url).GetLeftPart([System.UriPartial]::Path)

  for ($attempt = 1; $attempt -le 5; $attempt++) {
    try {
      & curl.exe -L -f -sS -A "starry-camping-asset-downloader/1.0" -o $targetPath $cleanUrl
      if ($LASTEXITCODE -ne 0) {
        throw "curl failed with exit code $LASTEXITCODE"
      }
      return
    } catch {
      if ($attempt -eq 5) {
        throw
      }

      $delaySeconds = 10 * $attempt
      Write-Warning "Download failed, retrying in $delaySeconds seconds: $cleanUrl"
      Start-Sleep -Seconds $delaySeconds
    }
  }
}

New-Item -ItemType Directory -Force -Path $outputDir | Out-Null

$apiResponse = Invoke-RestMethod -Uri $apiUrl
$items = $apiResponse.data
$credits = @()

foreach ($item in $items) {
  $code = [string]$item.code
  $latinName = $codeToLatin[$code]

  if (-not $latinName) {
    Write-Warning "No Latin name mapping for $code"
    continue
  }

  $expectedTitle = "File:Constellation$latinName.svg"
  $image = Get-CommonsImageInfo $expectedTitle

  if (-not $image) {
    $image = Find-CommonsImageInfo $latinName
  }

  if (-not $image) {
    Write-Warning "No Wikimedia Commons image found for $code ($latinName)"
    continue
  }

  $targetPath = Join-Path $outputDir "$($code.ToLowerInvariant()).svg"
  Save-ImageWithRetry $image.imageinfo.url $targetPath

  $metadata = $image.imageinfo.extmetadata
  $credits += [pscustomobject]@{
    code = $code
    koreanName = $item.koreanName
    englishName = $item.englishName
    latinName = $latinName
    file = "constellations/$($code.ToLowerInvariant()).svg"
    sourceTitle = $image.title
    sourceUrl = "https://commons.wikimedia.org/wiki/$([uri]::EscapeDataString(($image.title -replace ' ', '_')))"
    artist = $metadata.Artist.value
    license = $metadata.LicenseShortName.value
    licenseUrl = $metadata.LicenseUrl.value
  }

  Write-Host "Downloaded $code from $($image.title)"
  Start-Sleep -Milliseconds 1500
}

$credits |
  ConvertTo-Json -Depth 6 |
  Set-Content -Path (Join-Path $outputDir "credits.json") -Encoding UTF8

Write-Host "Saved $($credits.Count) constellation images to $outputDir"
