# Verificação automatizada de higiene do monorepo KrillionApps.
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
$failures = 0

try {
    # 1. Imports duplicados exatos (case-sensitive) em arquivos Kotlin
    $dupCount = 0
    Get-ChildItem "apps", "core" -Recurse -Filter "*.kt" | ForEach-Object {
        $f = $_.FullName
        $dups = Get-Content $f | Where-Object { $_ -match '^import ' } | Group-Object -CaseSensitive | Where-Object { $_.Count -gt 1 }
        foreach ($d in $dups) {
            Write-Host ("FAIL DUP_IMPORT: " + $f.Replace("$repoRoot\", "") + " -> " + $d.Name)
            $dupCount++
        }
    }
    if ($dupCount -gt 0) { $failures += $dupCount } else { Write-Host "OK DUP_IMPORTS=0" }

    # 2. Higiene tipográfica em Markdown e strings.xml
    $docFiles = @()
    $docFiles += Get-ChildItem -Filter "README*.md" -File
    if (Test-Path "docs") { $docFiles += Get-ChildItem "docs" -Recurse -Filter "*.md" -File }
    $strFiles = Get-ChildItem "apps\*\src\main\res\values*\strings.xml" -File -ErrorAction SilentlyContinue
    $hygCount = 0
    foreach ($f in ($docFiles + $strFiles)) {
        $raw = Get-Content $f.FullName -Raw
        if ($raw -match '\u2014|\u2013| -- |100% offline') {
            Write-Host ("FAIL HYGIENE: " + $f.FullName.Replace("$repoRoot\", ""))
            $hygCount++
        }
    }
    if ($hygCount -gt 0) { $failures += $hygCount } else { Write-Host "OK TEXT_HYGIENE=0" }

    # 3. Paridade EN / PT-BR nos 20 apps
    $parityCount = 0
    foreach ($dir in (Get-ChildItem "apps" -Directory)) {
        $enF = Join-Path $dir.FullName "src\main\res\values\strings.xml"
        $ptF = Join-Path $dir.FullName "src\main\res\values-pt-rBR\strings.xml"
        if ((Test-Path $enF) -and (Test-Path $ptF)) {
            [xml]$ex = Get-Content $enF -Raw
            [xml]$px = Get-Content $ptF -Raw
            $ek = @($ex.resources.string | ForEach-Object { $_.name })
            $pk = @($px.resources.string | ForEach-Object { $_.name })
            $missPt = @($ek | Where-Object { $_ -notin $pk })
            $missEn = @($pk | Where-Object { $_ -notin $ek })
            if ($missPt.Count -gt 0 -or $missEn.Count -gt 0) {
                Write-Host ("FAIL PARITY: $($dir.Name) missPt=$($missPt -join ',') missEn=$($missEn -join ',')")
                $parityCount++
            }
        }
    }
    if ($parityCount -gt 0) { $failures += $parityCount } else { Write-Host "OK STRING_PARITY=0" }

    # 4. Manifestos Android (allowBackup=false e enableOnBackInvokedCallback=true)
    $manifestFiles = Get-ChildItem "apps\*\src\main\AndroidManifest.xml"
    $manifestCount = ($manifestFiles | Measure-Object).Count
    $allowTrue = ($manifestFiles | Select-String 'android:allowBackup="true"' | Measure-Object).Count
    $onBackTrue = ($manifestFiles | Select-String 'android:enableOnBackInvokedCallback="true"' | Measure-Object).Count
    if ($allowTrue -ne 0 -or $onBackTrue -ne $manifestCount) {
        Write-Host "FAIL MANIFEST: allowBackupTrue=$allowTrue onBackTrue=$onBackTrue (expected 0 and $manifestCount)"
        $failures++
    } else {
        Write-Host "OK MANIFESTS allowBackupTrue=0 onBackTrue=$manifestCount"
    }

    # 5. Sobras legadas de apps/contacts e links mortos
    $legacyIssues = 0
    if (Test-Path "apps\contacts") { Write-Host "FAIL LEGACY: apps/contacts exists"; $legacyIssues++ }
    if (Test-Path "assets\icons\contacts.svg") { Write-Host "FAIL LEGACY: assets/icons/contacts.svg exists"; $legacyIssues++ }
    $activeDocs = @()
    $activeDocs += Get-ChildItem -Filter "README*.md" -File
    if (Test-Path "docs") { $activeDocs += Get-ChildItem "docs" -Filter "*.md" -File }
    foreach ($f in $activeDocs) {
        $hits = Select-String -Path $f.FullName -Pattern '\]\(apps/contacts/'
        if ($hits) {
            Write-Host ("FAIL DEAD_LINK: " + $f.FullName.Replace("$repoRoot\", ""))
            $legacyIssues++
        }
    }
    if ($legacyIssues -gt 0) { $failures += $legacyIssues } else { Write-Host "OK LEGACY_CLEAN=0" }

    if ($failures -gt 0) {
        Write-Host "HYGIENE_FAILED total=$failures"
        exit 1
    }
    Write-Host "HYGIENE_PASSED"
} finally {
    Pop-Location
}
