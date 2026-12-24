<div align="center">

<img src="../../assets/icons/calculator.svg" alt="Krillion Calculator" width="88" />

# Krillion Calculator

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline scientific calculator, function plotter, matrix engine, and symbolic/numeric solver.

</div>

- **Package:** `com.krillion.calculator`
- **Version:** `0.2.1`
- **Permissions:** None
- **Backup / Export:** Local history and persisted preferences in DataStore, plus sharing via `ACTION_SEND`

## Features
- **Calculations:** real-time preview, scientific dropdown bar, persisted preferences, and local history.
- **Graphing & Matrices:** interactive `Canvas` plots with zoom, pan, and `(x, y)` inspection, plus `2x2` and `3x3` matrix operations.
- **Solver:** symbolic derivatives, definite/indefinite integrals, ODE (RK4), Taylor series, summations, roots, and limits.
- **Dropdown Tools:** unit converter (length, mass, temperature, data, energy, and pressure), Programmer mode (HEX/DEC/OCT/BIN + bitwise), date/duration math, and custom formulas with editable filters and customizable grid.
- **Interoperability:** shares expressions and results straight to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** GeoGebra + WolframAlpha (offline) + NumWorks
- **Already matched:** scientific parser, interactive `Canvas` graphs, `2x2`/`3x3` matrices, symbolic solver (derivative/integral/ODE/Taylor), unit converter, programmer mode, dates, and custom formulas.
- **Next ideal milestones:** polar/implicit 2D/3D plots, LaTeX expression rendering, and finance/statistics modes.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apks\debug\krillion-calculator-debug.apk"
```
