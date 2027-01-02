<#
.SYNOPSIS
    Gera releases-index.json na raiz do repositorio com as releases publicadas do GitHub (sem rate limit para o Krillion Manager).
#>
[CmdletBinding()]
param(
    [string]$Repo = "pongitV/KrillionApps",
    [string]$OutFile = "releases-index.json",
    [int]$MaxPages = 2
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
    "User-Agent"  = "KrillionReleaseIndexer"
}

$all = New-Object System.Collections.Generic.List[object]
for ($page = 1; $page -le $MaxPages; $page++) {
    $uri = "https://api.github.com/repos/$Repo/releases?per_page=100&page=$page"
    $rawBatch = Invoke-RestMethod -Method Get -Uri $uri -Headers $headers
    $batch = if ($rawBatch -is [System.Array]) { $rawBatch } else { @($rawBatch) }
    if ($null -eq $rawBatch -or $batch.Count -eq 0) { break }
    foreach ($rel in $batch) {
        if ($rel.draft -eq $true) { continue }
        $apkAssets = @()
        foreach ($asset in @($rel.assets)) {
            if ($asset.name -and $asset.name.ToString().ToLowerInvariant().EndsWith(".apk")) {
                $apkAssets += [ordered]@{
                    name                 = [string]$asset.name
                    browser_download_url = [string]$asset.browser_download_url
                    size                 = [long]$asset.size
                }
            }
        }
        $bodyText = if ($null -ne $rel.body) { $rel.body.ToString().Trim() } else { "" }
        if ($bodyText.Length -gt 600) { $bodyText = $bodyText.Substring(0, 600) }
        $all.Add([ordered]@{
            tag_name     = [string]$rel.tag_name
            name         = if ($rel.name) { [string]$rel.name } else { [string]$rel.tag_name }
            published_at = if ($rel.published_at) { ([DateTimeOffset]$rel.published_at).UtcDateTime.ToString("yyyy-MM-dd'T'HH:mm:ss'Z'", [Globalization.CultureInfo]::InvariantCulture) } else { "" }
            html_url     = if ($rel.html_url) { [string]$rel.html_url } else { "" }
            prerelease   = [bool]$rel.prerelease
            body         = $bodyText
            assets       = $apkAssets
        })
    }
    if ($batch.Count -lt 100) { break }
}

$json = ConvertTo-Json -InputObject @($all.ToArray() | Sort-Object { $_.published_at } -Descending) -Depth 5
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText((Join-Path (Get-Location) $OutFile), $json, $utf8NoBom)
Write-Host "releases-index.json atualizado com $($all.Count) releases." -ForegroundColor Green
