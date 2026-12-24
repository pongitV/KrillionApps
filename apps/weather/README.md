<div align="center">

<img src="../../assets/icons/weather.svg" alt="Krillion Weather" width="88" />

# Krillion Weather

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Previsão do tempo FOSS via Open-Meteo (com fallback MET Norway), banner animado de camarão no mar por clima, lua detalhada e mapa de risco climático da cidade.

</div>

- **Pacote:** `com.krillion.weather`
- **Versão:** `0.2.1-WEATHER1`
- **Permissões:** `INTERNET` (usada apenas sob demanda para consultas meteorológicas)
- **Backup / Exportação:** Backup JSON via SAF e compartilhamento de resumo em Markdown para **Notes**

## Recursos
- **Banner do Camarão no Mar:** ilustração animada que reage ao clima real (sol na boia com óculos escuros, chuva em tempestade e mar agitado, noite dormindo no fundo do mar com bolhas, nublado/neblina e neve).
- **Ícones Limpos e Lua Detalhada:** animações climáticas organizadas sem sobreposição (`AnimatedWeatherIcon`) e painel lunar rico em detalhes (`DetailedMoonCanvas`: estrelas, crateras, mares lunares, terminator real e próximas luas cheia/nova).
- **Mapa de Risco e Layout Modular:** aba dedicada com mapa da cidade selecionada e áreas de risco/afetadas conforme dados governamentais, além da aba de layout reorganizada em linhas claras e alinhadas.
- **Dados Completos e Widget:** Open-Meteo com fallback MET Norway, alertas severos locais, widget nativo, gráfico 24h, previsão 7 dias, IQA, pólen, UV/efemérides e unidades flexíveis (`°C/°F`, `km/h/mph/m/s`, `hPa/inHg`).

## Referência Ideal e Comparativo
- **Referência:** Breezy Weather
- **Já atendido:** banner animado do camarão no mar, ícones sem sobreposição, painel lunar detalhado, mapa de risco climático da cidade, Open-Meteo + MET Norway, alertas severos, widget, IQA, pólen e UV/efemérides.
- **Próximos marcos ideais:** radar animado global de precipitação e vento em tempo real.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:weather:testDebugUnitTest :apps:weather:assembleDebug
adb install -r "apks\debug\krillion-weather-debug.apk"
```
