<div align="center">

<img src="../../assets/icons/weather.svg" alt="Krillion Weather" width="88" />

# Krillion Weather

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Previsão do tempo FOSS via Open-Meteo sem chave de API, rastreamento ou permissão de localização.

</div>

- **Pacote:** `com.krillion.weather`
- **Versão:** `0.1.0`
- **Permissões:** `INTERNET` (usada apenas sob demanda para consultas Open-Meteo)
- **Backup / Exportação:** Backup JSON via SAF e compartilhamento de resumo em Markdown para **Notes**

## Recursos
- **Previsão Modular:** blocos reordenáveis e ativáveis para gráfico de 24h em `Canvas`, previsão de 7 dias, Qualidade do Ar (IQA/PM/Pólen), Índice UV e efemérides solares (hora dourada/azul), vento e pressão, ponto de orvalho e fase lunar calculada offline.
- **Locais e Filtros Editáveis:** busca de cidades Open-Meteo, inserção manual por coordenadas, tags por local e dropdown editável de filtros (`tag:fav`, `rain:true`, `uv:>6`, `aqi:>80`).
- **Unidades Flexíveis:** alternância rápida entre `°C/°F`, `km/h/mph/m/s` e `hPa/inHg` com cache local para leitura sem rede.

## Referência Ideal e Comparativo
- **Referência:** Breezy Weather
- **Já atendido:** API FOSS Open-Meteo sem chave, blocos modulares reordenáveis, qualidade do ar, pólen, UV/efemérides solares, fase lunar offline e locais/tags editáveis.
- **Próximos marcos ideais:** mapa radar interativo de chuva/vento, notificações de alertas meteorológicos severos, fallback entre provedores (MET Norway/NWS) e widgets na tela inicial.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:weather:testDebugUnitTest :apps:weather:assembleDebug
adb install -r "apks\debug\krillion-weather-debug.apk"
```
