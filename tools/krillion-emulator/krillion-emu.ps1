<#
.SYNOPSIS
    Bancada de emulação e testes locais dos aplicativos Krillion no PC.

.DESCRIPTION
    Wrapper didático em PowerShell sobre avdmanager, emulator e adb para:
    - criar e otimizar um AVD local (krillion_api36) usando o Android SDK instalado;
    - iniciar/parar o emulador;
    - instalar, abrir, alternar tema escuro/claro, tirar screenshots e ler logcat;
    - executar smoke test nos 19 apps e auditar o pipeline de áudio via dumpsys.
#>
[CmdletBinding()]
param(
    [ValidateSet("menu", "setup", "start", "stop", "install", "launch", "theme", "screenshot", "logcat", "audio-audit", "smoke")]
    [string]$Action = "menu",

    [string]$App = "all",

    [ValidateSet("dark", "light")]
    [string]$Theme = "dark",

    [switch]$ColdBoot
)

$ErrorActionPreference = "Stop"

# Diretórios principais do repositório.
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = Resolve-Path (Join-Path $ScriptDir "..\..")
$ApksDir = Join-Path $RepoRoot "apks\debug"
$ScreenshotsDir = Join-Path $ScriptDir "screenshots"

# Configuração padrão do AVD local usando a imagem android-36 já instalada.
$AvdName = "krillion_api36"
$SystemImage = "system-images;android-36;google_apis_playstore;x86_64"
$DeviceProfile = "pixel_6"

# Catálogo dos 19 aplicativos da suíte Krillion.
$KrillionApps = @(
    "appmanager", "calculator", "calendar", "camera", "clock",
    "contacts", "email", "files", "freezer", "gallery",
    "manager", "messages", "music", "notes", "phone",
    "sysinfo", "tasks", "video", "weather"
)

function Resolve-AndroidSdk {
    $candidates = @(
        $env:ANDROID_HOME,
        $env:ANDROID_SDK_ROOT,
        (Join-Path $env:LOCALAPPDATA "Android\Sdk")
    ) | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }

    foreach ($dir in $candidates) {
        if (Test-Path (Join-Path $dir "platform-tools\adb.exe")) {
            return $dir
        }
    }
    throw "Android SDK não encontrado. Defina ANDROID_HOME ou instale via Android Studio."
}

function Resolve-JavaHome {
    $candidates = @(
        $env:JAVA_HOME,
        "D:\Android Studio stuff\android studio\jbr",
        "C:\Program Files\Android\Android Studio\jbr"
    ) | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }

    foreach ($dir in $candidates) {
        if (Test-Path (Join-Path $dir "bin\java.exe")) {
            return $dir
        }
    }
    return $null
}

$SdkRoot = Resolve-AndroidSdk
$AdbExe = Join-Path $SdkRoot "platform-tools\adb.exe"
$EmulatorExe = Join-Path $SdkRoot "emulator\emulator.exe"
$AvdManagerBat = Join-Path $SdkRoot "cmdline-tools\latest\bin\avdmanager.bat"

$JavaHomeDir = Resolve-JavaHome
if ($JavaHomeDir) {
    $env:JAVA_HOME = $JavaHomeDir
    $env:PATH = "$JavaHomeDir\bin;$env:PATH"
}

function Get-ExistingAvds {
    if (-not (Test-Path $EmulatorExe)) { return @() }
    $out = & $EmulatorExe -list-avds 2>$null
    return @($out | Where-Object { -not [string]::IsNullOrWhiteSpace($_) })
}

function Get-SelectedApps {
    param([string]$Target)
    if ([string]::IsNullOrWhiteSpace($Target) -or $Target -eq "all") {
        return $KrillionApps
    }
    $clean = $Target.Trim().ToLowerInvariant()
    if ($KrillionApps -notcontains $clean) {
        throw "App inválido: '$Target'. Opções: all, $($KrillionApps -join ', ')"
    }
    return @($clean)
}

function Get-OnlineEmulatorSerial {
    $lines = & $AdbExe devices 2>$null
    foreach ($line in $lines) {
        if ($line -match '^(emulator-\d+)\s+device$') {
            return $Matches[1]
        }
    }
    foreach ($line in $lines) {
        if ($line -match '^(\S+)\s+device$') {
            return $Matches[1]
        }
    }
    return $null
}

function Wait-ForBoot {
    param([int]$TimeoutSeconds = 180)
    Write-Host "Aguardando boot do Android no emulador..." -ForegroundColor Cyan
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $serial = Get-OnlineEmulatorSerial
        if ($serial) {
            $boot = (& $AdbExe -s $serial shell getprop sys.boot_completed 2>$null | Out-String).Trim()
            if ($boot -eq "1") {
                Write-Host "Dispositivo pronto: $serial" -ForegroundColor Green
                return $serial
            }
        }
        Start-Sleep -Seconds 2
    }
    throw "Tempo esgotado aguardando boot do emulador ($TimeoutSeconds s)."
}

function Tune-AvdConfig {
    $avdHome = if ($env:ANDROID_AVD_HOME) { $env:ANDROID_AVD_HOME } else { Join-Path $env:USERPROFILE ".android\avd" }
    $configPath = Join-Path $avdHome "$AvdName.avd\config.ini"
    if (-not (Test-Path $configPath)) {
        Write-Warning "Arquivo config.ini não encontrado em $configPath"
        return
    }

    # Ajustes para inicialização rápida, memória equilibrada e suporte ao teclado do PC.
    $desired = [ordered]@{
        "hw.ramSize" = "4096"
        "vm.heapSize" = "512"
        "hw.cpu.ncore" = "4"
        "hw.keyboard" = "yes"
        "hw.gpu.enabled" = "yes"
        "hw.gpu.mode" = "swiftshader_indirect"
        "hw.lcd.width" = "720"
        "hw.lcd.height" = "1600"
        "hw.lcd.density" = "320"
        "fastboot.forceFastBoot" = "yes"
    }

    $content = Get-Content $configPath -ErrorAction Stop
    $map = [System.Collections.Generic.List[string]]::new()
    $seen = @{}

    foreach ($line in $content) {
        if ($line -match '^\s*([^=]+?)\s*=') {
            $key = $Matches[1]
            if ($desired.Contains($key)) {
                $map.Add("$key=$($desired[$key])")
                $seen[$key] = $true
                continue
            }
        }
        $map.Add($line)
    }

    foreach ($k in $desired.Keys) {
        if (-not $seen.ContainsKey($k)) {
            $map.Add("$k=$($desired[$k])")
        }
    }

    [System.IO.File]::WriteAllLines($configPath, $map, (New-Object System.Text.UTF8Encoding($false)))
    Write-Host "Perfil otimizado salvo em: $configPath" -ForegroundColor Green
}

function Invoke-Setup {
    if (-not (Test-Path $AvdManagerBat)) {
        throw "avdmanager.bat não encontrado em $AvdManagerBat"
    }

    $existing = Get-ExistingAvds
    if ($existing -contains $AvdName) {
        Write-Host "AVD '$AvdName' já existe. Reaplicando ajustes de desempenho..." -ForegroundColor Yellow
        Tune-AvdConfig
        return
    }

    Write-Host "Criando AVD '$AvdName' com imagem '$SystemImage'..." -ForegroundColor Cyan
    # Envia "no" para responder ao prompt de perfil customizado de hardware do avdmanager.
    $argsList = @("create", "avd", "-n", $AvdName, "-k", $SystemImage, "-d", $DeviceProfile, "--force")
    $output = "no" | & $AvdManagerBat @argsList 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Perfil '$DeviceProfile' falhou. Tentando perfil padrão..."
        $fallbackArgs = @("create", "avd", "-n", $AvdName, "-k", $SystemImage, "--force")
        $output = "no" | & $AvdManagerBat @fallbackArgs 2>&1
        if ($LASTEXITCODE -ne 0) {
            $output | ForEach-Object { Write-Host $_ }
            throw "Falha ao criar o AVD '$AvdName'."
        }
    }

    Tune-AvdConfig
    Write-Host "AVD '$AvdName' criado com sucesso!" -ForegroundColor Green
}

function Invoke-Start {
    $existing = Get-ExistingAvds
    if ($existing -notcontains $AvdName) {
        Invoke-Setup
    }

    $running = Get-OnlineEmulatorSerial
    if ($running -and $running -like "emulator-*") {
        Write-Host "Emulador já está em execução: $running" -ForegroundColor Green
        return
    }

    $emuArgs = @("-avd", $AvdName, "-gpu", "swiftshader_indirect", "-no-boot-anim", "-no-metrics")
    if ($ColdBoot) {
        $emuArgs += "-no-snapshot-load"
    }

    Write-Host "Iniciando janela do emulador ($AvdName)..." -ForegroundColor Cyan
    Start-Process -FilePath $EmulatorExe -ArgumentList $emuArgs | Out-Null
    $null = Wait-ForBoot
}

function Invoke-Stop {
    $serial = Get-OnlineEmulatorSerial
    if (-not $serial -or $serial -notlike "emulator-*") {
        Write-Host "Nenhum emulador ativo encontrado." -ForegroundColor Yellow
        return
    }
    Write-Host "Encerrando $serial..." -ForegroundColor Cyan
    & $AdbExe -s $serial emu kill | Out-Null
}

function Ensure-Device {
    $serial = Get-OnlineEmulatorSerial
    if (-not $serial) {
        throw "Nenhum emulador ou celular conectado via ADB. Execute '-Action start' primeiro."
    }
    return $serial
}

function Invoke-Install {
    param([string]$TargetApp)
    $serial = Ensure-Device
    $apps = Get-SelectedApps -Target $TargetApp
    foreach ($name in $apps) {
        $apkPath = Join-Path $ApksDir "krillion-$name-debug.apk"
        if (-not (Test-Path $apkPath)) {
            Write-Warning "APK ausente: $apkPath (compile com .\gradlew.bat :apps:$name:assembleDebug)"
            continue
        }
        Write-Host "Instalando krillion-$name-debug.apk..." -ForegroundColor Cyan
        & $AdbExe -s $serial install -r $apkPath
    }
}

function Invoke-Launch {
    param([string]$TargetApp)
    $serial = Ensure-Device
    if ($TargetApp -eq "all") {
        $TargetApp = "manager"
    }
    $apps = Get-SelectedApps -Target $TargetApp
    $name = $apps[0]
    $pkg = "com.krillion.$name"
    Write-Host "Abrindo $pkg..." -ForegroundColor Cyan
    & $AdbExe -s $serial shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 | Out-Null
}

function Invoke-Theme {
    param([string]$TargetTheme)
    $serial = Ensure-Device
    $mode = if ($TargetTheme -eq "dark") { "yes" } else { "no" }
    Write-Host "Definindo tema do sistema para: $TargetTheme ($mode)..." -ForegroundColor Cyan
    & $AdbExe -s $serial shell cmd uimode night $mode
}

function Invoke-Screenshot {
    param([string]$TargetApp)
    $serial = Ensure-Device
    if (-not (Test-Path $ScreenshotsDir)) {
        New-Item -ItemType Directory -Path $ScreenshotsDir | Out-Null
    }
    $stamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $label = if ([string]::IsNullOrWhiteSpace($TargetApp)) { "screen" } else { $TargetApp }
    $outPath = Join-Path $ScreenshotsDir "${stamp}_${label}.png"
    # Usa cmd.exe para redirecionar stdout binário puro do PNG sem conversão de texto do PowerShell.
    cmd /c "`"$AdbExe`" -s $serial exec-out screencap -p > `"$outPath`""
    if (Test-Path $outPath) {
        Write-Host "Screenshot salva em: $outPath" -ForegroundColor Green
    } else {
        Write-Warning "Falha ao salvar screenshot em $outPath"
    }
}

function Invoke-Logcat {
    param([string]$TargetApp)
    $serial = Ensure-Device
    Write-Host "Últimos erros/exceções (AndroidRuntime / FATAL)..." -ForegroundColor Cyan
    if ($TargetApp -ne "all") {
        $pkg = "com.krillion.$TargetApp"
        & $AdbExe -s $serial logcat -d -v time | Select-String -Pattern "$pkg|FATAL EXCEPTION|AndroidRuntime" | Select-Object -Last 60
    } else {
        & $AdbExe -s $serial logcat -d -v time "*:E" | Select-Object -Last 60
    }
}

function Invoke-AudioAudit {
    $serial = Ensure-Device
    Write-Host "Auditoria de áudio (dumpsys media.audio_flinger)..." -ForegroundColor Cyan
    $dump = & $AdbExe -s $serial shell dumpsys media.audio_flinger
    $hits = $dump | Select-String -Pattern "com\.krillion\.music|Sample rate|Format:|HAL|DIRECT|BIT_PERFECT|PCM_FLOAT|PCM_16|PCM_24|PCM_32|Tracks of which|active"
    if ($hits) {
        $hits | Select-Object -Last 60 | ForEach-Object { $_.Line }
    } else {
        Write-Host "Nenhuma trilha de áudio ativa encontrada. Inicie uma música no Krillion Music primeiro." -ForegroundColor Yellow
    }
}

function Invoke-SmokeTest {
    param([string]$TargetApp)
    $serial = Ensure-Device
    $apps = Get-SelectedApps -Target $TargetApp
    if (-not (Test-Path $ScreenshotsDir)) {
        New-Item -ItemType Directory -Path $ScreenshotsDir | Out-Null
    }

    $results = @()
    foreach ($name in $apps) {
        $pkg = "com.krillion.$name"
        $apkPath = Join-Path $ApksDir "krillion-$name-debug.apk"
        if (-not (Test-Path $apkPath)) {
            $results += [PSCustomObject]@{ App = $name; Status = "SKIP (APK ausente)" }
            continue
        }

        Write-Host "Smoke test: $name..." -ForegroundColor Cyan
        & $AdbExe -s $serial logcat -c
        & $AdbExe -s $serial install -r $apkPath | Out-Null
        & $AdbExe -s $serial shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 | Out-Null
        Start-Sleep -Milliseconds 2500

        $fatal = & $AdbExe -s $serial logcat -d | Select-String -Pattern "FATAL EXCEPTION"
        $shotPath = Join-Path $ScreenshotsDir "smoke_$name.png"
        cmd /c "`"$AdbExe`" -s $serial exec-out screencap -p > `"$shotPath`""

        if ($fatal) {
            $results += [PSCustomObject]@{ App = $name; Status = "FAIL (FATAL EXCEPTION)" }
        } else {
            $results += [PSCustomObject]@{ App = $name; Status = "PASS" }
        }
    }

    Write-Host "`nResumo do Smoke Test:" -ForegroundColor Green
    $results | Format-Table -AutoSize
}

function Invoke-Menu {
    while ($true) {
        Clear-Host
        $serial = Get-OnlineEmulatorSerial
        $statusText = if ($serial) { "ONLINE ($serial)" } else { "DESLIGADO" }
        Write-Host "===============================================" -ForegroundColor DarkYellow
        Write-Host "  Krillion Emulator Lab (AVD: $AvdName)" -ForegroundColor Yellow
        Write-Host "  Status: $statusText" -ForegroundColor Cyan
        Write-Host "===============================================" -ForegroundColor DarkYellow
        Write-Host "1) Criar / otimizar AVD ($AvdName)"
        Write-Host "2) Iniciar emulador"
        Write-Host "3) Iniciar emulador (Cold Boot)"
        Write-Host "4) Instalar TODOS os 19 APKs"
        Write-Host "5) Instalar 1 app específico"
        Write-Host "6) Abrir um app"
        Write-Host "7) Alternar tema escuro / claro"
        Write-Host "8) Capturar screenshot"
        Write-Host "9) Ver últimos erros no logcat"
        Write-Host "10) Auditar áudio (Krillion Music / audio_flinger)"
        Write-Host "11) Executar Smoke Test (instala, abre, valida crashes)"
        Write-Host "12) Desligar emulador"
        Write-Host "0) Sair"
        Write-Host ""
        $choice = Read-Host "Escolha uma opção"

        try {
            switch ($choice) {
                "1" { Invoke-Setup }
                "2" { Invoke-Start }
                "3" { $script:ColdBoot = $true; Invoke-Start; $script:ColdBoot = $false }
                "4" { Invoke-Install -TargetApp "all" }
                "5" {
                    $chosen = Read-Host "Nome do app ($($KrillionApps -join ', '))"
                    Invoke-Install -TargetApp $chosen
                }
                "6" {
                    $chosen = Read-Host "Nome do app ($($KrillionApps -join ', '))"
                    Invoke-Launch -TargetApp $chosen
                }
                "7" {
                    $t = Read-Host "Tema (dark/light)"
                    Invoke-Theme -TargetTheme $t
                }
                "8" {
                    $chosen = Read-Host "Rótulo da screenshot (ex: music)"
                    Invoke-Screenshot -TargetApp $chosen
                }
                "9" {
                    $chosen = Read-Host "Filtrar por app ou 'all'"
                    Invoke-Logcat -TargetApp $chosen
                }
                "10" { Invoke-AudioAudit }
                "11" {
                    $chosen = Read-Host "App específico ou 'all'"
                    Invoke-SmokeTest -TargetApp $chosen
                }
                "12" { Invoke-Stop }
                "0" { return }
                default { Write-Host "Opção inválida." -ForegroundColor Red }
            }
        } catch {
            Write-Host "Erro: $($_.Exception.Message)" -ForegroundColor Red
        }
        Write-Host ""
        $null = Read-Host "Pressione Enter para continuar"
    }
}

switch ($Action) {
    "setup"       { Invoke-Setup }
    "start"       { Invoke-Start }
    "stop"        { Invoke-Stop }
    "install"     { Invoke-Install -TargetApp $App }
    "launch"      { Invoke-Launch -TargetApp $App }
    "theme"       { Invoke-Theme -TargetTheme $Theme }
    "screenshot"  { Invoke-Screenshot -TargetApp $App }
    "logcat"      { Invoke-Logcat -TargetApp $App }
    "audio-audit" { Invoke-AudioAudit }
    "smoke"       { Invoke-SmokeTest -TargetApp $App }
    default       { Invoke-Menu }
}
