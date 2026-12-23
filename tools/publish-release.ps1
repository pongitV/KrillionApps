<#
.SYNOPSIS
    Publica APKs compilados localmente diretamente no GitHub Releases (sem build na nuvem).

.DESCRIPTION
    Usa GITHUB_TOKEN (se definido) ou a credencial autenticada do Git (git credential fill)
    apenas em memoria, cria ou reutiliza a release da tag informada, substitui assets com
    o mesmo nome e envia os arquivos APK via Invoke-RestMethod.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Tag,

    [Parameter(Mandatory = $true)]
    [string[]]$Files,

    [string]$Repo = "pongitV/KrillionApps",

    [string]$Title = ""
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

$token = Get-GitHubToken
$headers = @{
    Authorization = "Bearer $token"
    Accept        = "application/vnd.github+json"
    "User-Agent"  = "KrillionReleaseUploader"
}

$releaseName = if ([string]::IsNullOrWhiteSpace($Title)) { "KrillionApps $Tag" } else { $Title }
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
    $assetName = $item.Name

    $existingAsset = @($release.assets) | Where-Object { $_.name -eq $assetName } | Select-Object -First 1
    if ($existingAsset) {
        Write-Host "Removendo asset anterior: $assetName (id=$($existingAsset.id))" -ForegroundColor Yellow
        Invoke-RestMethod -Method Delete -Uri "https://api.github.com/repos/$Repo/releases/assets/$($existingAsset.id)" -Headers $headers | Out-Null
    }

    $encodedName = [System.Uri]::EscapeDataString($assetName)
    $uploadUri = "https://uploads.github.com/repos/$Repo/releases/$($release.id)/assets?name=$encodedName"
    Write-Host "Enviando $assetName ($($item.Length) bytes)..." -ForegroundColor Cyan
    $uploaded = Invoke-RestMethod -Method Post -Uri $uploadUri -Headers $headers -ContentType "application/vnd.android.package-archive" -InFile $item.FullName
    Write-Host "Upload concluido: $($uploaded.name) ($($uploaded.size) bytes)" -ForegroundColor Green
}

Write-Host "Release publicada: $($release.html_url)" -ForegroundColor Green
