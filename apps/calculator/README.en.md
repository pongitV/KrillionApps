<div align="center">

<img src="../../assets/icons/calculator.svg" alt="Krillion Calculator" width="88" />

# Krillion Calculator

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Scientific calculator, function plotter, and symbolic/numeric solver that runs **100% offline**.

</div>

- **Package:** `com.krillion.calculator`
- **Version:** `0.1.0`
- **Permissions:** Zero permissions
- **Backup / Export:** Local history in DataStore and expression sharing (`ACTION_SEND`)

## Features
- **Expressions:** live preview, scientific toolbar with dropdowns, and locally persisted history.
- **Graphing:** interactive `Canvas` plotting with zoom, pan, and `(x, y)` inspection.
- **Solver:** symbolic derivative, definite/indefinite integral, ODE (RK4), Taylor series, summation, roots, and limits.
- **Interoperability:** shares expressions and results directly to **Notes**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apps\calculator\build\outputs\apk\debug\calculator-debug.apk"
```
