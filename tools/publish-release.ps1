<#
.SYNOPSIS
    Publica APKs compilados localmente diretamente no GitHub Releases (sem build na nuvem).

.DESCRIPTION
    Usa GITHUB_TOKEN (se definido) ou a credencial autenticada do Git (git credential fill)
    apenas em memoria, cria ou reutiliza a release da tag informada, protege assets com
    o mesmo nome e envia os arquivos APK via Invoke-RestMethod.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Tag,

    [Parameter(Mandatory = $true)]
    [string[]]$Files,

    [string]$Repo = "pongitV/KrillionApps",

    [string]$Title = "",

    [switch]$ValidateOnly
)

$ErrorActionPreference = "Stop"

function Get-GitHubToken {
    if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_TOKEN)) {
        return $env:GITHUB_TOKEN.Trim()
    }
    $credInput = "protocol=https`nhost=github.com`n`n"
    $credOutput = $credInput | git credential fill 2>$null
    foreach ($line in $credOutput) {
        if ($line -match '^password=(.+)$') {
            return $Matches[1].Trim()
        }
    }
    throw "Token GitHub nao encontrado. Defina GITHUB_TOKEN ou autentique via Git Credential Manager."
}

if ($Tag -cnotmatch '^v[0-9]+\.[0-9]+\.[0-9]+(?:-([A-Z]+)-[0-9]+)?$') {
    throw "Tag inválida: $Tag"
}
$targetApp = $Matches[1]
$version = $Tag.Substring(1)
$active = Get-Content (Join-Path $PSScriptRoot 'active-apps.txt')
$expectedNames = @{}
$sdk = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA/Android/Sdk") |
    Where-Object { $_ -and (Test-Path -LiteralPath "$_/build-tools") } | Select-Object -First 1
if (!$sdk) { throw "Defina ANDROID_HOME com o caminho do SDK Android." }
$buildTools = Get-ChildItem -Directory "$sdk/build-tools" |
    Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
    Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
if (!$buildTools) { throw "Instale o Android SDK Build-Tools." }
$signer = Join-Path $buildTools.FullName 'apksigner.bat'
$aapt = Join-Path $buildTools.FullName 'aapt.exe'
$expectedSigner = $env:KRILLION_SIGNER_SHA256
if (!$expectedSigner) {
    # Certificado dos APKs publicados na série 0.3.5.
    $expectedSigner = '1a32a9d8839e9793e333d586d0776b21da9f1f37f376134a5c737f2a4a26f6d7'
}
foreach ($filePath in $Files) {
    $item = Get-Item -LiteralPath $filePath
    if ($item.Name -cnotmatch '^(?:krillion-)?([a-z]+)-release\.apk$' -or $Matches[1] -notin $active) {
        throw "APK fora da lista de distribuição: $($item.Name)"
    }
    $appId = $Matches[1]
    if ($targetApp -and $targetApp -ine $appId) {
        throw "A tag $Tag não corresponde ao app $appId"
    }
    if ($expectedNames.ContainsKey($appId)) { throw "APK duplicado: $appId" }
    $badging = & $aapt dump badging $item.FullName
    if ($LASTEXITCODE -or $badging[0] -cnotmatch "^package: name='com\.krillion\.$appId' .* versionName='$([regex]::Escape($version))'") {
        throw "Pacote ou versão incompatível com $Tag para $appId"
    }
    if ($badging -match '^application-debuggable') { throw "APK depurável: $appId" }
    $certs = & $signer verify --print-certs $item.FullName
    if ($LASTEXITCODE -or $certs -notcontains "Signer #1 certificate SHA-256 digest: $expectedSigner") {
        throw "Assinatura inválida ou diferente da esperada para $appId"
    }
    $expectedNames[$appId] = "$appId-release.apk"
}
$releaseName = "KrillionApps $Tag"
if ($targetApp) {
    $resources = Join-Path $PSScriptRoot '../apps/manager/src/main/res/values/strings.xml'
    $names = ([xml](Get-Content -LiteralPath $resources -Raw -Encoding UTF8)).resources.string
    $display = ($names | Where-Object { $_.name -eq "app_${targetApp}_name" }).'#text'
    if (!$display) { throw "Nome ausente no Manager para $targetApp" }
    $releaseName = "Krillion $($display -replace '^Krillion ', '') $version"
}
if (![string]::IsNullOrWhiteSpace($Title)) { $releaseName = $Title }

if ($ValidateOnly) {
    Write-Host "Validação local concluída para $releaseName ($($expectedNames.Count) APKs)."
    return
}

$token = Get-GitHubToken
$headers = @{
    Authorization = "Bearer $token"
    Accept        = "application/vnd.github+json"
    "User-Agent"  = "KrillionReleaseUploader"
}

$release = $null

try {
    $release = Invoke-RestMethod -Method Get -Uri "https://api.github.com/repos/$Repo/releases/tags/$Tag" -Headers $headers
    Write-Host "Release existente encontrada: $($release.tag_name) (id=$($release.id))" -ForegroundColor Cyan
} catch {
    $statusCode = $null
    if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
        $statusCode = [int]$_.Exception.Response.StatusCode
    }
    if ($statusCode -eq 404) {
        $payload = @{
            tag_name               = $Tag
            name                   = $releaseName
            generate_release_notes = $true
        } | ConvertTo-Json
        $release = Invoke-RestMethod -Method Post -Uri "https://api.github.com/repos/$Repo/releases" -Headers $headers -ContentType "application/json" -Body $payload
        Write-Host "Release criada: $($release.tag_name) (id=$($release.id))" -ForegroundColor Green
    } else {
        throw
    }
}

foreach ($filePath in $Files) {
    if (-not (Test-Path -LiteralPath $filePath)) {
        throw "Arquivo nao encontrado: $filePath"
    }
    $item = Get-Item -LiteralPath $filePath
    $assetName = $item.Name -creplace "^krillion-", ""
    $digest = "sha256:" + (Get-FileHash -LiteralPath $item.FullName -Algorithm SHA256).Hash.ToLowerInvariant()

    $existingAsset = @($release.assets) | Where-Object { $_.name -eq $assetName } | Select-Object -First 1
    if ($existingAsset) {
        if ($existingAsset.digest -eq $digest) { continue }
        throw "Já existe um APK diferente para $assetName. Use uma nova tag."
    }

    $encodedName = [System.Uri]::EscapeDataString($assetName)
    $uploadUri = "https://uploads.github.com/repos/$Repo/releases/$($release.id)/assets?name=$encodedName"
    Write-Host "Enviando $assetName ($($item.Length) bytes)..." -ForegroundColor Cyan
    $uploaded = Invoke-RestMethod -Method Post -Uri $uploadUri -Headers $headers -ContentType "application/vnd.android.package-archive" -InFile $item.FullName
    if ($uploaded.digest -ne $digest) { throw "SHA-256 divergente para $assetName" }
    Write-Host "Upload concluido: $($uploaded.name) ($($uploaded.size) bytes)" -ForegroundColor Green
}

Write-Host "Release publicada: $($release.html_url)" -ForegroundColor Green

Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    & (Join-Path $PSScriptRoot 'sync-releases-index.ps1') -Repo $Repo
} finally {
    Pop-Location
}
