<div align="center">

<img src="../../assets/icons/calculator.svg" alt="Krillion Calculator" width="88" />

# Krillion Calculator

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Calculadora científica, plotadora de funções e resolvedor simbólico/numérico offline.

</div>

- **Pacote:** `com.krillion.calculator`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma
- **Backup / Exportação:** Histórico local em DataStore e compartilhamento de contas (`ACTION_SEND`)

## Recursos
- **Contas:** preview em tempo real, barra científica com dropdowns e histórico persistido localmente.
- **Gráficos:** plotagem interativa em `Canvas` com zoom, pan e inspeção `(x, y)`.
- **Soluções:** derivada simbólica, integral definida/indefinida, EDO (RK4), séries de Taylor, somatório, raízes e limites.
- **Ferramentas em Dropdown:** conversor de unidades (comprimento, massa, temperatura, dados, energia e pressão), modo Programador (HEX/DEC/OCT/BIN + bitwise), matemática de datas/durações e fórmulas customizadas com filtros editáveis.
- **Interoperabilidade:** compartilha contas e resultados direto para **Notes**.

## Referência Ideal e Comparativo
- **Referência:** GeoGebra + WolframAlpha (offline) + NumWorks
- **Já atendido:** parser científico, gráficos interativos em `Canvas`, solver simbólico (derivada/integral/EDO/Taylor), conversor de unidades, modo programador, datas e fórmulas customizadas.
- **Próximos marcos ideais:** motor de matrizes e álgebra linear, plots 2D/3D implícitos e polares, renderização LaTeX das expressões e modos de finanças/estatística.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apks\debug\krillion-calculator-debug.apk"
```
