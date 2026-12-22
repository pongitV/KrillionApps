<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador de tarefas e subtarefas offline com recorrência, listas, dropdowns compactos e widget na tela inicial.

</div>

- **Pacote:** `com.krillion.tasks`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma
- **Backup / Exportação:** Backup JSON via SAF e exportação Markdown

## Recursos
- **Filtros Editáveis e Editor em Dropdown:** listas personalizadas, prioridades (Baixa a Urgente), vencimento com DatePicker, recorrência e lista selecionados via dropdown compacto, subtarefas e filtros editáveis.
- **Matriz de Eisenhower e Pomodoro:** grade 2x2 de prioridades (Urgente/Importante) e modo foco Pomodoro integrado com minutos focados salvos por tarefa.
- **Recorrência:** repetição Diária, Semanal, Mensal ou intervalo customizado em dias com criação automática da próxima tarefa ao concluir.
- **Widget nativo (`TasksWidgetProvider`):** exibe as próximas tarefas pendentes direto na tela inicial.
- **Interoperabilidade:** aceita listas via `ACTION_SEND` e exporta tarefas em Markdown para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** Tasks.org + Todoist + TickTick
- **Já atendido:** subtarefas, listas customizadas, matriz de Eisenhower, prioridades, recorrência (incluindo dias customizados), modo foco, filtros editáveis em dropdown e widget nativo.
- **Próximos marcos ideais:** sincronização CalDAV/Taskwarrior, visão em quadro Kanban, interpretação de datas em linguagem natural e lembretes persistentes com estatísticas Pomodoro.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apks\debug\krillion-tasks-debug.apk"
```
