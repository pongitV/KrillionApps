<div align="center">

<img src="../../assets/icons/calculator.svg" alt="Krillion Calculator" width="88" />

# Krillion Calculator

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Calculadora científica, plotadora de gráficos e solucionadora simbólica/numérica **100% offline**.

</div>

- **Pacote:** `com.krillion.calculator`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões
- **Backup / Exportação:** Histórico local em DataStore e compartilhamento de contas (`ACTION_SEND`)

## Recursos
- **Contas:** preview em tempo real, barra científica com dropdowns e histórico persistido localmente.
- **Gráficos:** plotagem interativa em `Canvas` com zoom, pan e inspeção `(x, y)`.
- **Soluções:** derivada simbólica, integral definida/indefinida, EDO (RK4), séries de Taylor, somatório, raízes e limites.
- **Interoperabilidade:** compartilha contas e resultados direto para **Notes**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apps\calculator\build\outputs\apk\debug\calculator-debug.apk"
```
