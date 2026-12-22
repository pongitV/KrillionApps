<div align="center">

<img src="../../assets/icons/calculator.svg" alt="Krillion Calculator" width="88" />

# Krillion Calculator

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline scientific calculator, interactive function plotter, and symbolic/numeric solver.

</div>

- **Package:** `com.krillion.calculator`
- **Version:** `0.1.0`
- **Permissions:** None
- **Backup / Export:** Local history in DataStore and expression sharing (`ACTION_SEND`)

## Features
- **Calculations:** real-time preview, scientific dropdown bar, and locally persisted history.
- **Graphing:** interactive `Canvas` plotting with zoom, pan, and `(x, y)` inspection.
- **Solver:** symbolic derivatives, definite/indefinite integrals, ODE (RK4), Taylor series, summations, roots, and limits.
- **Dropdown Tools:** unit converter (length, mass, temperature, data, energy, and pressure), Programmer mode (HEX/DEC/OCT/BIN + bitwise), date/duration math, and custom formulas with editable filters.
- **Interoperability:** shares expressions and results directly to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** GeoGebra + WolframAlpha (offline) + NumWorks
- **Already matched:** scientific parser, interactive `Canvas` graphing, symbolic derivative/integral/ODE/Taylor solver, unit converter, programmer base/bitwise, date math, and custom formulas.
- **Next ideal milestones:** matrix/linear algebra engine, 2D/3D implicit and polar plots, LaTeX expression rendering, and financial/statistics modes.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apks\debug\krillion-calculator-debug.apk"
```
