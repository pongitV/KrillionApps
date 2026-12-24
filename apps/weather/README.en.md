<div align="center">

<img src="../../assets/icons/weather.svg" alt="Krillion Weather" width="88" />

# Krillion Weather

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

FOSS weather client via Open-Meteo (with MET Norway fallback), animated ocean shrimp banner reacting to weather, detailed moon phases, and city risk map.

</div>

- **Package:** `com.krillion.weather`
- **Version:** `0.2.1-WEATHER1`
- **Permissions:** `INTERNET` (used on demand only for weather queries)
- **Backup / Export:** JSON backup via SAF and Markdown summary share to **Notes**

## Features
- **Ocean Shrimp Weather Banner:** animated scene reacting to live conditions (sunny swim ring with sunglasses, stormy sea with lightning and rain, underwater sleeping shrimp at night with bubbles, cloudy/fog, and snow).
- **Clean Icons & Detailed Moon:** clipped non-overlapping animated weather icons (`AnimatedWeatherIcon`) and a detailed moon phase canvas (`DetailedMoonCanvas`: starfield, lunar maria, craters, accurate terminator shadow, and next full/new moon).
- **City Risk Map & Modular Layout:** dedicated tab displaying the selected city map with government-sourced weather hazard zones, plus a cleanly aligned modular layout tab.
- **Full Data & Home Widget:** Open-Meteo with MET Norway fallback, local severe alerts, home widget, 24h chart, 7-day forecast, AQI, pollen, UV/ephemeris, and flexible units (`°C/°F`, `km/h/mph/m/s`, `hPa/inHg`).

## Ideal Benchmark & Roadmap
- **Benchmark:** Breezy Weather
- **Already matched:** animated ocean shrimp banner, clean non-overlapping icons, detailed moon panel, city hazard map, Open-Meteo + MET Norway, severe alerts, home widget, AQI, pollen, and UV/ephemeris.
- **Next ideal milestones:** global animated precipitation and wind radar.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:weather:testDebugUnitTest :apps:weather:assembleDebug
adb install -r "apks\debug\krillion-weather-debug.apk"
```
