<div align="center">

<img src="../../assets/icons/weather.svg" alt="Krillion Weather" width="88" />

# Krillion Weather

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

FOSS weather forecast client powered by Open-Meteo with no API key, tracking, or location permission.

</div>

- **Package:** `com.krillion.weather`
- **Version:** `0.1.0`
- **Permissions:** `INTERNET` (used on demand for Open-Meteo queries only)
- **Backup / Export:** JSON backup via SAF and Markdown summary sharing to **Notes**

## Features
- **Modular Forecast:** toggleable and reorderable blocks for 24h `Canvas` chart, 7-day forecast, Air Quality (AQI/PM/Pollen), UV index and solar ephemeris (golden/blue hour), wind and pressure, dew point, and offline moon phase.
- **Locations & Editable Filters:** Open-Meteo city search, manual coordinates, location tags, and editable dropdown filters (`tag:fav`, `rain:true`, `uv:>6`, `aqi:>80`).
- **Flexible Units:** instant switching between `°C/°F`, `km/h/mph/m/s`, and `hPa/inHg` with local caching for offline reading.

## Ideal Benchmark & Roadmap
- **Benchmark:** Breezy Weather
- **Already matched:** FOSS Open-Meteo API, reorderable modular blocks, AQI, pollen, UV/solar ephemeris, offline moon phase, and editable locations and tags.
- **Next ideal milestones:** interactive precipitation/wind radar map, severe weather alert notifications, multi-provider fallback (MET Norway/NWS), and home screen widgets.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:weather:testDebugUnitTest :apps:weather:assembleDebug
adb install -r "apks\debug\krillion-weather-debug.apk"
```
