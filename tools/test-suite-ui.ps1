# Usar somente em um emulador de teste com dados descartáveis.
param(
    [Parameter(Mandatory)][ValidatePattern('^emulator-[0-9]+$')][string]$Serial,
    [ValidateRange(1, 20)][int]$Runs = 1
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$adb = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA/Android/Sdk") |
    Where-Object { $_ } | ForEach-Object { Join-Path $_ 'platform-tools/adb.exe' } |
    Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (!$adb) { throw "Defina ANDROID_HOME com o caminho do SDK Android." }
$apps = Get-Content "$PSScriptRoot/active-apps.txt"
foreach ($name in $apps) {
    $base = "$root/apps/$name/build/outputs/apk"
    foreach ($path in "$base/debug/$name-debug.apk", "$base/androidTest/debug/$name-debug-androidTest.apk") {
        if (!(Test-Path -LiteralPath $path)) { throw "APK ausente $path" }
        & $adb -s $Serial install -r -t $path | Out-Host
        if ($LASTEXITCODE) { throw "Instalação falhou em $name" }
    }
    for ($trial = 1; $trial -le $Runs; $trial++) {
        $output = & $adb -s $Serial shell am instrument -w "com.krillion.$name.test/com.krillion.quality.SuiteSmoke"
        $status = $LASTEXITCODE
        $log = $output -join [Environment]::NewLine
        if ($status -or !$log.Contains("suite=PASS com.krillion.$name") -or $log -notmatch 'launchMs=(\d+)') {
            throw "Teste falhou em $name na rodada $trial. $log"
        }
        [pscustomobject]@{ App = $name; Run = $trial; LaunchMs = [long]$Matches[1]; Serial = $Serial }
    }
}
