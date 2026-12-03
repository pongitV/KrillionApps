# Calculator

Calculadora científica, plotadora de gráficos e solucionadora simbólica/numérica **100% offline** do pack **KrillionApps**.

- **Pacote:** `com.krillion.calculator`
- **Versão atual:** `0.1.0`
- **Licença:** GNU GPLv3
- **Permissões:** Zero permissões (100% local e offline)
- **Idiomas:** English (US) *(padrão)* e Português (Brasil)

## Funcionalidades

- **Contas (`Calculate` / `Contas`):**
  - Visor com preview em tempo real e histórico local persistido via DataStore.
  - Barra científica fixa sem rolagem horizontal com menus dropdown `Trig ▾` (`sin`, `cos`, `tan`, `asin`, `acos`, `atan`) e `f(x) ▾` (`x`, `√`, `ln`, `log`, `exp`, `abs`, `π`, `e`).
  - Expressões contendo `x` são salvas como função `f(x)` no histórico ao pressionar `=`.
- **Gráficos (`Graphs` / `Gráficos`):**
  - Plota automaticamente a expressão atual da aba principal ou qualquer equação importada do histórico.
  - `Canvas` interativo com pan (arrastar), zoom in/out/reset e slider de inspeção `(x, y)`.
- **Soluções (`Solver` / `Soluções`):**
  - Visor matemático interativo com campos clicáveis direto na notação e teclado embutido (sem abrir o teclado QWERTY do sistema).
  - Modos via dropdown interno: **Derivada** (simbólica + ponto `x₀`), **Integral** (indefinida + definida via Simpson), **Diferencial (EDO)** (Runge-Kutta de 4ª ordem), **Séries** (Taylor e Somatório `∑`) e **Raízes e Limites**.
  - Botões diretos para salvar resultados no histórico ou jogar `f'(x)` / antiderivada / polinômio direto nos **Gráficos**.
- **Ícone dinâmico adaptativo:** símbolos `+ − × ÷` em laranja sobre fundo preto ou branco acompanhando o tema do app, com a badge diagonal do camarão no canto inferior esquerdo.

## Testes, build e instalação

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
adb install -r "apps\calculator\build\outputs\apk\debug\calculator-debug.apk"
```
