<#
.SYNOPSIS
    Interface gráfica WPF (tema AMOLED escuro + laranja Krillion) para executar,
    configurar e testar os 19 apps Krillion no emulador Android local.
#>
[CmdletBinding()]
param(
    [switch]$ValidateOnly
)

$ErrorActionPreference = "Stop"

Add-Type -AssemblyName PresentationFramework
Add-Type -AssemblyName PresentationCore
Add-Type -AssemblyName WindowsBase

# Diretórios principais do repositório.
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = Resolve-Path (Join-Path $ScriptDir "..\..")
$CliScript = Join-Path $ScriptDir "krillion-emu.ps1"
$ApksDir = Join-Path $RepoRoot "apks\debug"
$ScreenshotsDir = Join-Path $ScriptDir "screenshots"
$AvdName = "krillion_api36"
$AvdHome = if ($env:ANDROID_AVD_HOME) { $env:ANDROID_AVD_HOME } else { Join-Path $env:USERPROFILE ".android\avd" }
$ConfigPath = Join-Path $AvdHome "$AvdName.avd\config.ini"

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
    return $null
}

$SdkRoot = Resolve-AndroidSdk
$AdbExe = if ($SdkRoot) { Join-Path $SdkRoot "platform-tools\adb.exe" } else { "adb" }
$EmulatorExe = if ($SdkRoot) { Join-Path $SdkRoot "emulator\emulator.exe" } else { "emulator" }
$ShellExe = if (Get-Command pwsh -ErrorAction SilentlyContinue) { "pwsh" } else { "powershell" }

# Definição XAML da janela WPF com tema AMOLED escuro e destaque laranja Krillion (#FF6D1A).
[xml]$Xaml = @"
<Window xmlns="http://schemas.microsoft.com/winfx/2006/xaml/presentation"
        xmlns:x="http://schemas.microsoft.com/winfx/2006/xaml"
        Title="Krillion Emulator Lab"
        Width="900" Height="640" MinWidth="780" MinHeight="520"
        WindowStartupLocation="CenterScreen"
        Background="#121212" Foreground="#F2F2F2"
        FontFamily="Segoe UI">
    <Window.Resources>
        <Style TargetType="Button" x:Key="PrimaryBtn">
            <Setter Property="Background" Value="#FF6D1A"/>
            <Setter Property="Foreground" Value="#121212"/>
            <Setter Property="FontWeight" Value="SemiBold"/>
            <Setter Property="Padding" Value="14,7"/>
            <Setter Property="BorderThickness" Value="0"/>
            <Setter Property="Margin" Value="0,0,8,0"/>
            <Setter Property="Cursor" Value="Hand"/>
        </Style>
        <Style TargetType="Button" x:Key="SecondaryBtn">
            <Setter Property="Background" Value="#242424"/>
            <Setter Property="Foreground" Value="#F2F2F2"/>
            <Setter Property="BorderBrush" Value="#383838"/>
            <Setter Property="BorderThickness" Value="1"/>
            <Setter Property="Padding" Value="12,7"/>
            <Setter Property="Margin" Value="0,0,8,0"/>
            <Setter Property="Cursor" Value="Hand"/>
        </Style>
        <Style TargetType="TabItem">
            <Setter Property="Foreground" Value="#D8D8D8"/>
            <Setter Property="Background" Value="#1A1A1A"/>
            <Setter Property="Padding" Value="14,8"/>
            <Setter Property="FontWeight" Value="SemiBold"/>
            <Setter Property="Template">
                <Setter.Value>
                    <ControlTemplate TargetType="TabItem">
                        <Border Name="Border" Background="#1A1A1A" BorderBrush="#2A2A2A" BorderThickness="0,0,0,2" Padding="14,8" Margin="0,0,4,0">
                            <ContentPresenter ContentSource="Header" HorizontalAlignment="Center" VerticalAlignment="Center"/>
                        </Border>
                        <ControlTemplate.Triggers>
                            <Trigger Property="IsSelected" Value="True">
                                <Setter TargetName="Border" Property="Background" Value="#241710"/>
                                <Setter TargetName="Border" Property="BorderBrush" Value="#FF6D1A"/>
                                <Setter Property="Foreground" Value="#FF6D1A"/>
                            </Trigger>
                        </ControlTemplate.Triggers>
                    </ControlTemplate>
                </Setter.Value>
            </Setter>
        </Style>
        <Style TargetType="CheckBox">
            <Setter Property="Foreground" Value="#EAEAEA"/>
            <Setter Property="Margin" Value="0,6,0,6"/>
        </Style>
    </Window.Resources>

    <Grid Margin="14">
        <Grid.RowDefinitions>
            <RowDefinition Height="Auto"/>
            <RowDefinition Height="*"/>
            <RowDefinition Height="Auto"/>
        </Grid.RowDefinitions>

        <!-- Cabeçalho -->
        <Border Grid.Row="0" Background="#1B1B1B" BorderBrush="#2A2A2A" BorderThickness="1" CornerRadius="10" Padding="14,10" Margin="0,0,0,12">
            <DockPanel>
                <StackPanel DockPanel.Dock="Left">
                    <TextBlock Text="Krillion Emulator Lab" FontSize="20" FontWeight="Bold" Foreground="#FF6D1A"/>
                    <TextBlock x:Name="TxtSubtitle" Text="AVD: krillion_api36  |  Android 16 (API 36)" FontSize="12" Foreground="#B5B5B5"/>
                </StackPanel>
                <Border DockPanel.Dock="Right" x:Name="StatusPill" Background="#2A2A2A" CornerRadius="8" Padding="12,6" VerticalAlignment="Center">
                    <TextBlock x:Name="TxtStatus" Text="DESLIGADO" FontWeight="Bold" FontSize="12" Foreground="#FFB4A2"/>
                </Border>
            </DockPanel>
        </Border>

        <!-- Abas principais -->
        <TabControl x:Name="MainTabs" Grid.Row="1" Background="#121212" BorderBrush="#2A2A2A" BorderThickness="1">

            <!-- Aba 1: Emulador & Apps -->
            <TabItem Header="Emulador &amp; Apps">
                <Grid Margin="12">
                    <Grid.RowDefinitions>
                        <RowDefinition Height="Auto"/>
                        <RowDefinition Height="Auto"/>
                        <RowDefinition Height="*"/>
                        <RowDefinition Height="Auto"/>
                    </Grid.RowDefinitions>

                    <!-- Controles do emulador -->
                    <Border Grid.Row="0" Background="#1B1B1B" BorderBrush="#2A2A2A" BorderThickness="1" CornerRadius="8" Padding="10" Margin="0,0,0,10">
                        <WrapPanel>
                            <Button x:Name="BtnStart" Content="Iniciar" Style="{StaticResource PrimaryBtn}"/>
                            <Button x:Name="BtnColdBoot" Content="Cold Boot" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnStop" Content="Desligar" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnThemeDark" Content="Tema Escuro" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnThemeLight" Content="Tema Claro" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnScreenshot" Content="Screenshot" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnAudioAuditTop" Content="Auditar Áudio" Style="{StaticResource SecondaryBtn}"/>
                        </WrapPanel>
                    </Border>

                    <TextBlock Grid.Row="1" Text="Aplicativos Krillion (19) - selecione um app abaixo:" Foreground="#BDBDBD" FontSize="12" Margin="2,0,0,6"/>

                    <!-- Lista vertical de apps -->
                    <ListBox x:Name="AppsList" Grid.Row="2" Background="#161616" BorderBrush="#2A2A2A" BorderThickness="1" Foreground="#F2F2F2">
                        <ListBox.ItemTemplate>
                            <DataTemplate>
                                <Grid Margin="4,4">
                                    <Grid.ColumnDefinitions>
                                        <ColumnDefinition Width="*"/>
                                        <ColumnDefinition Width="Auto"/>
                                    </Grid.ColumnDefinitions>
                                    <StackPanel Grid.Column="0">
                                        <TextBlock Text="{Binding DisplayName}" FontSize="14" FontWeight="SemiBold" Foreground="#F5F5F5"/>
                                        <TextBlock Text="{Binding PackageName}" FontSize="11" Foreground="#9A9A9A"/>
                                    </StackPanel>
                                    <TextBlock Grid.Column="1" Text="{Binding ApkStatus}" FontSize="11" FontWeight="SemiBold" Foreground="{Binding StatusColor}" VerticalAlignment="Center" Margin="12,0,6,0"/>
                                </Grid>
                            </DataTemplate>
                        </ListBox.ItemTemplate>
                    </ListBox>

                    <!-- Ações nos apps -->
                    <WrapPanel Grid.Row="3" Margin="0,10,0,0">
                        <Button x:Name="BtnInstallSelected" Content="Instalar Selecionado" Style="{StaticResource PrimaryBtn}"/>
                        <Button x:Name="BtnLaunchSelected" Content="Abrir Selecionado" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnInstallAll" Content="Instalar Todos (19)" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnSmokeSelected" Content="Smoke Test" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnLogcatSelected" Content="Logcat do App" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnRefreshApps" Content="Atualizar Lista" Style="{StaticResource SecondaryBtn}"/>
                    </WrapPanel>
                </Grid>
            </TabItem>

            <!-- Aba 2: Configuração do AVD -->
            <TabItem Header="Configuração AVD">
                <ScrollViewer Margin="12" VerticalScrollBarVisibility="Auto">
                    <StackPanel>
                        <Border Background="#1B1B1B" BorderBrush="#2A2A2A" BorderThickness="1" CornerRadius="8" Padding="14" Margin="0,0,0,12">
                            <Grid>
                                <Grid.ColumnDefinitions>
                                    <ColumnDefinition Width="200"/>
                                    <ColumnDefinition Width="*"/>
                                </Grid.ColumnDefinitions>
                                <Grid.RowDefinitions>
                                    <RowDefinition Height="Auto"/>
                                    <RowDefinition Height="Auto"/>
                                    <RowDefinition Height="Auto"/>
                                    <RowDefinition Height="Auto"/>
                                </Grid.RowDefinitions>

                                <TextBlock Grid.Row="0" Grid.Column="0" Text="Memória RAM (MB):" VerticalAlignment="Center" Margin="0,6"/>
                                <ComboBox x:Name="CmbRam" Grid.Row="0" Grid.Column="1" Width="180" HorizontalAlignment="Left" Margin="0,6"/>

                                <TextBlock Grid.Row="1" Grid.Column="0" Text="VM Heap Size (MB):" VerticalAlignment="Center" Margin="0,6"/>
                                <ComboBox x:Name="CmbHeap" Grid.Row="1" Grid.Column="1" Width="180" HorizontalAlignment="Left" Margin="0,6"/>

                                <TextBlock Grid.Row="2" Grid.Column="0" Text="Núcleos de CPU:" VerticalAlignment="Center" Margin="0,6"/>
                                <ComboBox x:Name="CmbCpu" Grid.Row="2" Grid.Column="1" Width="180" HorizontalAlignment="Left" Margin="0,6"/>

                                <TextBlock Grid.Row="3" Grid.Column="0" Text="Modo de GPU:" VerticalAlignment="Center" Margin="0,6"/>
                                <ComboBox x:Name="CmbGpu" Grid.Row="3" Grid.Column="1" Width="220" HorizontalAlignment="Left" Margin="0,6"/>
                            </Grid>
                        </Border>

                        <Border Background="#1B1B1B" BorderBrush="#2A2A2A" BorderThickness="1" CornerRadius="8" Padding="14" Margin="0,0,0,12">
                            <StackPanel>
                                <CheckBox x:Name="ChkKeyboard" Content="Ativar teclado físico do PC (hw.keyboard)"/>
                                <CheckBox x:Name="ChkFastBoot" Content="Ativar Fast Boot por snapshot (fastboot.forceFastBoot)"/>
                                <CheckBox x:Name="ChkAudioOutput" Content="Ativar saída de áudio no PC (hw.audioOutput)"/>
                                <CheckBox x:Name="ChkNoBootAnim" Content="Pular animação de boot (-no-boot-anim)" IsChecked="True"/>
                                <CheckBox x:Name="ChkDisableVulkan" Content="Desativar Vulkan do host (-feature -Vulkan, apenas para host/angle em GPU AMD)" IsChecked="False"/>
                                <CheckBox x:Name="ChkWipeData" Content="Limpar dados no próximo boot (-wipe-data)"/>
                            </StackPanel>
                        </Border>

                        <WrapPanel>
                            <Button x:Name="BtnSaveConfig" Content="Salvar Configuração" Style="{StaticResource PrimaryBtn}"/>
                            <Button x:Name="BtnSetupAvd" Content="Criar / Otimizar AVD" Style="{StaticResource SecondaryBtn}"/>
                            <Button x:Name="BtnOpenScreenshots" Content="Abrir Screenshots" Style="{StaticResource SecondaryBtn}"/>
                        </WrapPanel>

                        <TextBlock x:Name="TxtConfigPath" Text="" FontSize="11" Foreground="#8E8E8E" Margin="2,10,0,0"/>
                    </StackPanel>
                </ScrollViewer>
            </TabItem>

            <!-- Aba 3: Console & Logs -->
            <TabItem Header="Console &amp; Logs">
                <Grid Margin="12">
                    <Grid.RowDefinitions>
                        <RowDefinition Height="Auto"/>
                        <RowDefinition Height="*"/>
                    </Grid.RowDefinitions>
                    <WrapPanel Grid.Row="0" Margin="0,0,0,8">
                        <Button x:Name="BtnClearLog" Content="Limpar Console" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnLogcatAll" Content="Erros Logcat (Todos)" Style="{StaticResource SecondaryBtn}"/>
                        <Button x:Name="BtnAudioAudit" Content="Auditoria de Áudio" Style="{StaticResource SecondaryBtn}"/>
                    </WrapPanel>
                    <TextBox x:Name="TxtConsole" Grid.Row="1"
                             Background="#0A0A0A" Foreground="#E4E4E4"
                             BorderBrush="#2A2A2A" BorderThickness="1"
                             FontFamily="Consolas" FontSize="12"
                             IsReadOnly="True" TextWrapping="Wrap"
                             VerticalScrollBarVisibility="Auto"
                             HorizontalScrollBarVisibility="Auto"
                             Padding="8"/>
                </Grid>
            </TabItem>

        </TabControl>

        <!-- Barra inferior -->
        <DockPanel Grid.Row="2" Margin="2,8,2,0">
            <TextBlock x:Name="TxtTaskState" Text="Pronto." Foreground="#A8A8A8" FontSize="11" DockPanel.Dock="Left"/>
            <TextBlock Text="Android SDK / AVD / ADB local" Foreground="#6E6E6E" FontSize="11" HorizontalAlignment="Right"/>
        </DockPanel>
    </Grid>
</Window>
"@

$Reader = New-Object System.Xml.XmlNodeReader $Xaml
$Window = [Windows.Markup.XamlReader]::Load($Reader)

# Captura dos controles WPF por nome.
$Ctrl = @{}
foreach ($name in @(
    "TxtStatus", "StatusPill", "TxtTaskState", "TxtConfigPath", "MainTabs",
    "AppsList", "TxtConsole",
    "BtnStart", "BtnColdBoot", "BtnStop", "BtnThemeDark", "BtnThemeLight",
    "BtnScreenshot", "BtnAudioAuditTop",
    "BtnInstallSelected", "BtnLaunchSelected", "BtnInstallAll", "BtnSmokeSelected", "BtnLogcatSelected", "BtnRefreshApps",
    "CmbRam", "CmbHeap", "CmbCpu", "CmbGpu",
    "ChkKeyboard", "ChkFastBoot", "ChkAudioOutput", "ChkNoBootAnim", "ChkDisableVulkan", "ChkWipeData",
    "BtnSaveConfig", "BtnSetupAvd", "BtnOpenScreenshots",
    "BtnClearLog", "BtnLogcatAll", "BtnAudioAudit"
)) {
    $Ctrl[$name] = $Window.FindName($name)
}

# Popula opções de configuração.
@("1536", "2048", "3072", "4096") | ForEach-Object { [void]$Ctrl.CmbRam.Items.Add($_) }
@("128", "256", "512") | ForEach-Object { [void]$Ctrl.CmbHeap.Items.Add($_) }
@("2", "4", "6") | ForEach-Object { [void]$Ctrl.CmbCpu.Items.Add($_) }
@("swiftshader_indirect", "host", "angle_indirect", "auto", "off") | ForEach-Object { [void]$Ctrl.CmbGpu.Items.Add($_) }

$LogQueue = [System.Collections.Queue]::Synchronized((New-Object System.Collections.Queue))
$ActiveRunspaces = [System.Collections.ArrayList]::new()

function Append-ConsoleLine {
    param([string]$Line)
    $stamp = Get-Date -Format "HH:mm:ss"
    $Ctrl.TxtConsole.AppendText("[$stamp] $Line`r`n")
    $Ctrl.TxtConsole.ScrollToEnd()
}

function Load-AppsCatalog {
    $items = New-Object System.Collections.ObjectModel.ObservableCollection[object]
    foreach ($name in $KrillionApps) {
        $apk = Join-Path $ApksDir "krillion-$name-debug.apk"
        $exists = Test-Path $apk
        $items.Add([PSCustomObject]@{
            Id          = $name
            DisplayName = (Get-Culture).TextInfo.ToTitleCase($name)
            PackageName = "com.krillion.$name"
            ApkStatus   = if ($exists) { "APK OK" } else { "Ausente" }
            StatusColor = if ($exists) { "#7EE787" } else { "#FF9B71" }
        })
    }
    $Ctrl.AppsList.ItemsSource = $items
    if ($items.Count -gt 0 -and -not $Ctrl.AppsList.SelectedItem) {
        $musicItem = $items | Where-Object { $_.Id -eq "music" } | Select-Object -First 1
        $Ctrl.AppsList.SelectedItem = if ($musicItem) { $musicItem } else { $items[0] }
    }
}

function Read-IniMap {
    param([string]$Path)
    $map = @{}
    if (-not (Test-Path $Path)) { return $map }
    foreach ($line in Get-Content $Path) {
        if ($line -match '^\s*([^#;=]+?)\s*=\s*(.*)\s*$') {
            $map[$Matches[1].Trim()] = $Matches[2].Trim()
        }
    }
    return $map
}

function Load-AvdConfigIntoUi {
    $Ctrl.TxtConfigPath.Text = "Arquivo: $ConfigPath"
    $ini = Read-IniMap -Path $ConfigPath
    $ram = if ($ini.ContainsKey("hw.ramSize")) { $ini["hw.ramSize"] } else { "4096" }
    $heap = if ($ini.ContainsKey("vm.heapSize")) { $ini["vm.heapSize"] } else { "512" }
    $cpu = if ($ini.ContainsKey("hw.cpu.ncore")) { $ini["hw.cpu.ncore"] } else { "4" }
    $gpu = if ($ini.ContainsKey("hw.gpu.mode")) { $ini["hw.gpu.mode"] } else { "swiftshader_indirect" }

    if ($Ctrl.CmbRam.Items.Contains($ram)) { $Ctrl.CmbRam.SelectedItem = $ram } else { $Ctrl.CmbRam.SelectedItem = "4096" }
    if ($Ctrl.CmbHeap.Items.Contains($heap)) { $Ctrl.CmbHeap.SelectedItem = $heap } else { $Ctrl.CmbHeap.SelectedItem = "512" }
    if ($Ctrl.CmbCpu.Items.Contains($cpu)) { $Ctrl.CmbCpu.SelectedItem = $cpu } else { $Ctrl.CmbCpu.SelectedItem = "4" }
    if ($Ctrl.CmbGpu.Items.Contains($gpu)) { $Ctrl.CmbGpu.SelectedItem = $gpu } else { $Ctrl.CmbGpu.SelectedItem = "swiftshader_indirect" }

    $Ctrl.ChkKeyboard.IsChecked = ($ini["hw.keyboard"] -ne "no")
    $Ctrl.ChkFastBoot.IsChecked = ($ini["fastboot.forceFastBoot"] -ne "no")
    $Ctrl.ChkAudioOutput.IsChecked = ($ini["hw.audioOutput"] -ne "no")
}

function Save-UiConfigToAvd {
    if (-not (Test-Path $ConfigPath)) {
        Append-ConsoleLine "AVD '$AvdName' ainda não existe. Clique em 'Criar / Otimizar AVD' primeiro."
        return
    }
    $gpuMode = [string]$Ctrl.CmbGpu.SelectedItem
    $desired = [ordered]@{
        "hw.ramSize"             = [string]$Ctrl.CmbRam.SelectedItem
        "vm.heapSize"            = [string]$Ctrl.CmbHeap.SelectedItem
        "hw.cpu.ncore"           = [string]$Ctrl.CmbCpu.SelectedItem
        "hw.gpu.enabled"         = if ($gpuMode -eq "off") { "no" } else { "yes" }
        "hw.gpu.mode"            = $gpuMode
        "hw.keyboard"            = if ($Ctrl.ChkKeyboard.IsChecked) { "yes" } else { "no" }
        "fastboot.forceFastBoot" = if ($Ctrl.ChkFastBoot.IsChecked) { "yes" } else { "no" }
        "hw.audioOutput"         = if ($Ctrl.ChkAudioOutput.IsChecked) { "yes" } else { "no" }
    }

    $lines = Get-Content $ConfigPath
    $out = [System.Collections.Generic.List[string]]::new()
    $seen = @{}
    foreach ($line in $lines) {
        if ($line -match '^\s*([^=]+?)\s*=') {
            $k = $Matches[1].Trim()
            if ($desired.Contains($k)) {
                $out.Add("$k=$($desired[$k])")
                $seen[$k] = $true
                continue
            }
        }
        $out.Add($line)
    }
    foreach ($k in $desired.Keys) {
        if (-not $seen.ContainsKey($k)) {
            $out.Add("$k=$($desired[$k])")
        }
    }
    [System.IO.File]::WriteAllLines($ConfigPath, $out, (New-Object System.Text.UTF8Encoding($false)))
    Append-ConsoleLine "Configuração salva em config.ini (RAM=$($desired['hw.ramSize'])MB, Heap=$($desired['vm.heapSize'])MB, CPU=$($desired['hw.cpu.ncore']), GPU=$gpuMode)."
    $Ctrl.TxtTaskState.Text = "Configuração salva."
}

# Executa comandos em segundo plano usando runspace separado para não travar a interface WPF.
function Start-BackgroundCommand {
    param(
        [string]$Label,
        [string[]]$CliArgs
    )
    Append-ConsoleLine ">>> $Label"
    $Ctrl.TxtTaskState.Text = "Executando: $Label..."

    $rs = [runspacefactory]::CreateRunspace()
    $rs.Open()
    $ps = [powershell]::Create()
    $ps.Runspace = $rs

    [void]$ps.AddScript({
        param($shellExe, $scriptPath, $argsList, $queue, $taskLabel)
        try {
            & $shellExe -NoProfile -ExecutionPolicy Bypass -File $scriptPath @argsList 2>&1 | ForEach-Object {
                $queue.Enqueue($_.ToString())
            }
            $queue.Enqueue("[OK] Concluído: $taskLabel")
        } catch {
            $queue.Enqueue("[ERRO] $taskLabel -> $($_.Exception.Message)")
        }
    }).AddArgument($ShellExe).AddArgument($CliScript).AddArgument($CliArgs).AddArgument($LogQueue).AddArgument($Label)

    $async = $ps.BeginInvoke()
    [void]$ActiveRunspaces.Add([PSCustomObject]@{
        PowerShell = $ps
        Runspace   = $rs
        Async      = $async
    })
}

function Start-EmulatorDirect {
    param([switch]$ColdBoot)
    $emuArgs = @("-avd", $AvdName, "-gpu", [string]$Ctrl.CmbGpu.SelectedItem, "-no-metrics")
    if ($Ctrl.ChkDisableVulkan.IsChecked) { $emuArgs += @("-feature", "-Vulkan") }
    if ($Ctrl.ChkNoBootAnim.IsChecked) { $emuArgs += "-no-boot-anim" }
    if ($ColdBoot) { $emuArgs += "-no-snapshot-load" }
    if ($Ctrl.ChkWipeData.IsChecked) {
        $emuArgs += "-wipe-data"
        $Ctrl.ChkWipeData.IsChecked = $false
    }
    if (-not (Test-Path $EmulatorExe)) {
        Append-ConsoleLine "[ERRO] emulator.exe não encontrado no Android SDK."
        return
    }
    Append-ConsoleLine ">>> Iniciando emulador ($($emuArgs -join ' '))..."
    $Ctrl.TxtTaskState.Text = "Iniciando $AvdName..."
    Start-Process -FilePath $EmulatorExe -ArgumentList $emuArgs | Out-Null
}

function Get-SelectedAppId {
    $sel = $Ctrl.AppsList.SelectedItem
    if ($sel) { return [string]$sel.Id }
    return "music"
}

function Update-EmulatorStatus {
    if (-not (Test-Path $AdbExe)) {
        $Ctrl.TxtStatus.Text = "ADB AUSENTE"
        return
    }
    $lines = & $AdbExe devices 2>$null
    $serial = $null
    foreach ($line in $lines) {
        if ($line -match '^(emulator-\d+)\s+device$') { $serial = $Matches[1]; break }
    }
    if (-not $serial) {
        foreach ($line in $lines) {
            if ($line -match '^(\S+)\s+device$') { $serial = $Matches[1]; break }
        }
    }
    if ($serial) {
        $Ctrl.TxtStatus.Text = "ONLINE ($serial)"
        $Ctrl.TxtStatus.Foreground = "#7EE787"
        $Ctrl.StatusPill.Background = "#132919"
    } else {
        $Ctrl.TxtStatus.Text = "DESLIGADO"
        $Ctrl.TxtStatus.Foreground = "#FFB4A2"
        $Ctrl.StatusPill.Background = "#2E1916"
    }
}

# Eventos dos botões.
$Ctrl.BtnStart.Add_Click({ Start-EmulatorDirect })
$Ctrl.BtnColdBoot.Add_Click({ Start-EmulatorDirect -ColdBoot })
$Ctrl.BtnStop.Add_Click({ Start-BackgroundCommand -Label "Desligar emulador" -CliArgs @("-Action", "stop") })
$Ctrl.BtnThemeDark.Add_Click({ Start-BackgroundCommand -Label "Tema escuro" -CliArgs @("-Action", "theme", "-Theme", "dark") })
$Ctrl.BtnThemeLight.Add_Click({ Start-BackgroundCommand -Label "Tema claro" -CliArgs @("-Action", "theme", "-Theme", "light") })
$Ctrl.BtnScreenshot.Add_Click({
    $id = Get-SelectedAppId
    Start-BackgroundCommand -Label "Screenshot ($id)" -CliArgs @("-Action", "screenshot", "-App", $id)
})
$Ctrl.BtnAudioAuditTop.Add_Click({
    $Ctrl.MainTabs.SelectedIndex = 2
    Start-BackgroundCommand -Label "Auditoria de áudio" -CliArgs @("-Action", "audio-audit")
})

$Ctrl.BtnInstallSelected.Add_Click({
    $id = Get-SelectedAppId
    Start-BackgroundCommand -Label "Instalar $id" -CliArgs @("-Action", "install", "-App", $id)
})
$Ctrl.BtnLaunchSelected.Add_Click({
    $id = Get-SelectedAppId
    Start-BackgroundCommand -Label "Abrir $id" -CliArgs @("-Action", "launch", "-App", $id)
})
$Ctrl.BtnInstallAll.Add_Click({
    Start-BackgroundCommand -Label "Instalar todos os 19 APKs" -CliArgs @("-Action", "install", "-App", "all")
})
$Ctrl.BtnSmokeSelected.Add_Click({
    $id = Get-SelectedAppId
    $Ctrl.MainTabs.SelectedIndex = 2
    Start-BackgroundCommand -Label "Smoke Test ($id)" -CliArgs @("-Action", "smoke", "-App", $id)
})
$Ctrl.BtnLogcatSelected.Add_Click({
    $id = Get-SelectedAppId
    $Ctrl.MainTabs.SelectedIndex = 2
    Start-BackgroundCommand -Label "Logcat ($id)" -CliArgs @("-Action", "logcat", "-App", $id)
})
$Ctrl.BtnRefreshApps.Add_Click({
    Load-AppsCatalog
    Append-ConsoleLine "Lista de APKs atualizada."
})

$Ctrl.BtnSaveConfig.Add_Click({ Save-UiConfigToAvd })
$Ctrl.BtnSetupAvd.Add_Click({
    $Ctrl.MainTabs.SelectedIndex = 2
    Start-BackgroundCommand -Label "Criar / otimizar AVD" -CliArgs @("-Action", "setup")
})
$Ctrl.BtnOpenScreenshots.Add_Click({
    if (-not (Test-Path $ScreenshotsDir)) { New-Item -ItemType Directory -Path $ScreenshotsDir | Out-Null }
    Start-Process explorer.exe $ScreenshotsDir
})

$Ctrl.BtnClearLog.Add_Click({ $Ctrl.TxtConsole.Clear() })
$Ctrl.BtnLogcatAll.Add_Click({ Start-BackgroundCommand -Label "Erros Logcat (todos)" -CliArgs @("-Action", "logcat", "-App", "all") })
$Ctrl.BtnAudioAudit.Add_Click({ Start-BackgroundCommand -Label "Auditoria de áudio" -CliArgs @("-Action", "audio-audit") })

# Inicializa dados da UI.
Load-AppsCatalog
Load-AvdConfigIntoUi
Update-EmulatorStatus

if ($ValidateOnly) {
    Write-Output "GUI_OK"
    exit 0
}

# Timer para drenar logs assíncronos e limpar runspaces concluídos.
$LogTimer = New-Object System.Windows.Threading.DispatcherTimer
$LogTimer.Interval = [TimeSpan]::FromMilliseconds(200)
$LogTimer.Add_Tick({
    while ($LogQueue.Count -gt 0) {
        $line = $LogQueue.Dequeue()
        Append-ConsoleLine $line
        if ($line.StartsWith("[OK]") -or $line.StartsWith("[ERRO]")) {
            $Ctrl.TxtTaskState.Text = $line
        }
    }
    for ($i = $ActiveRunspaces.Count - 1; $i -ge 0; $i--) {
        $entry = $ActiveRunspaces[$i]
        if ($entry.Async.IsCompleted) {
            try { $entry.PowerShell.EndInvoke($entry.Async) } catch {}
            $entry.PowerShell.Dispose()
            $entry.Runspace.Close()
            $entry.Runspace.Dispose()
            $ActiveRunspaces.RemoveAt($i)
        }
    }
})
$LogTimer.Start()

# Timer de status do emulador (a cada 3 segundos).
$StatusTimer = New-Object System.Windows.Threading.DispatcherTimer
$StatusTimer.Interval = [TimeSpan]::FromSeconds(3)
$StatusTimer.Add_Tick({ Update-EmulatorStatus })
$StatusTimer.Start()

$Window.Add_Closed({
    $LogTimer.Stop()
    $StatusTimer.Stop()
    foreach ($entry in $ActiveRunspaces) {
        try { $entry.PowerShell.Stop(); $entry.PowerShell.Dispose(); $entry.Runspace.Close(); $entry.Runspace.Dispose() } catch {}
    }
})

Append-ConsoleLine "Krillion Emulator Lab GUI pronto. AVD: $AvdName"
[void]$Window.ShowDialog()
