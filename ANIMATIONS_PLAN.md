# Plano de Micro-Interações e Animações Fluidas (KrillionApps)

Documento persistente de arquitetura e progresso para as 10 animações fluidas e enriquecedoras compartilhadas no `:core:designsystem` e aplicadas nos 20 apps ativos da suíte KrillionApps (sem alterar `apps/contacts/`).

## Princípios de Arquitetura e Qualidade

- **DRY no `:core:designsystem`:** todos os primitivos reutilizáveis vivem em `core/designsystem/src/main/java/com/krillion/core/designsystem/components/KrillionMotion.kt` e componentes existentes (`KrillionStandardComponents.kt`, `KrillionChrome.kt`, `KrillionDropdownSelector.kt`, `KrillionEditableFilters.kt`, `KrillionSearchOverlay.kt`, `KrillionLoadingSpinner.kt`).
- **Performance (`krillion-compose-perf`):** leitura de estados contínuos de animação apenas na fase de draw/layout (`Canvas`, `drawBehind`, `drawWithContent`, `Modifier.graphicsLayer { ... }`), evitando recomposição por frame.
- **Acessibilidade (`krillion-a11y`):** guarda global `rememberReducedMotion()` (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`), alvos de toque mínimos (`44dp..48dp`), `contentColor` explícito em superfícies translúcidas, semântica TalkBack (`Role.Switch`, fallback de clique no Hold to confirm).
- **Higiene do repositório:** zero travessões, zero claims absolutos de modo desconectado, zero alterações em `apps/contacts/`. Build local com `$env:JAVA_HOME = "D:\Android Studio stuff\android studio\jbr"`.

## Catálogo das 10 Micro-Interações

1. **Toggle squash (`KrillionSwitch`)**: botão do switch estica horizontalmente ao deslizar e retorna ao formato redondo ao chegar (`toggleKnobStretchFactor` / `toggleKnobHeightFactor`), desenhado em `Canvas`.
2. **Hold to confirm (`KrillionHoldToConfirmButton`)**: preenchimento progressivo ao segurar (`850ms`), vibração háptica ao confirmar e drenagem suave se soltar cedo; ação direta para TalkBack.
3. **Magnetic press-follow (`Modifier.krillionMagneticPress`, `KrillionMagneticSurface`)**: adaptação touch-native do magnetic button; observa eventos em `PointerEventPass.Initial` sem consumir cliques, puxando o container até `5dp` e o conteúdo interno até `8dp` via `graphicsLayer`.
4. **Tap pill glide (`KrillionGlideNavigationBar`, `KrillionGlideTabRow`)**: indicador elástico de aba ativa com borda líder mais rápida (`stiffness = 620f`) e borda traseira alcançando (`stiffness = 320f`), desenhado em `drawBehind`.
5. **Skeleton handoff (`KrillionSkeletonBox`, `KrillionSkeletonHandoff`)**: shimmer contínuo compatível com AMOLED escuro em `drawBehind` com transição suave (`fadeIn`/`fadeOut` + leve escala) para o conteúdo real.
6. **Button to progress (`KrillionProgressButton`)**: botão CTA que se transforma no próprio lugar em indicador de progresso determinado (anel + `%`) ou indeterminado.
7. **Origin aware menu (`KrillionOriginMenu`)**: `Popup` com `MutableTransitionState<Boolean>` que permanece montado durante a saída, expandindo e recolhendo com `TransformOrigin` a partir do controle exato que o disparou.
8. **Search expand (`KrillionExpandableSearchFab`)**: evolui a lupa flutuante (`60dp`) para ampliar suavemente no lugar em uma pílula de busca ativa com foco automático, botão limpar e recolhimento.
9. **Velocity tilt (`Modifier.krillionScrollVelocityTilt`, `Modifier.krillionDragVelocityTilt`)**: inclinação sutil (`2.5..4 graus`) em `graphicsLayer` proporcional à velocidade de scroll ou arraste.
10. **Liquid heart (`KrillionLiquidToggleIcon`)**: ícone alternável (coração, estrela, alfinete, check) com deformação elástica e 6 gotículas radiais na cor do tema ao ativar.

## Checklist de Progresso

### Wave A: Releases individuais pendentes
- [x] Commit, tags anotadas e push de `v0.2.1-WEATHER1` e `v0.2.1-MANAGER1`
- [x] Publicar `v0.2.1-WEATHER1` e `v0.2.1-MANAGER1` no GitHub via `tools/publish-release.ps1`

### Wave B: Biblioteca central em `:core:designsystem`
- [x] Criar `ANIMATIONS_PLAN.md` na raiz
- [x] Adicionar `testImplementation(libs.junit)` em `core/designsystem/build.gradle.kts`
- [x] Criar `KrillionMotion.kt` com `rememberReducedMotion`, `KrillionMotionMath` e componentes #1, #2, #3, #4, #5, #6, #7, #9 e #10
- [x] Atualizar `KrillionStandardComponents.kt` (`KrillionToggleRow` usando `KrillionSwitch`)
- [x] Atualizar `KrillionDropdownSelector.kt` e `KrillionEditableFilters.kt` (usando `KrillionOriginMenu` + chevron girando)
- [x] Atualizar `KrillionSearchOverlay.kt` (magnetic press em `KrillionFloatingSearchFab` + novo `KrillionExpandableSearchFab` #8)
- [x] Criar `KrillionMotionMathTest.kt`
- [x] Validar `:core:designsystem:testDebugUnitTest :core:designsystem:assembleDebug`

### Wave C: Rollout global (Switches, Glide Nav/Tabs, Search Expand, Origin Menus)
- [x] Migrar `Switch(` restantes nos apps ativos para `KrillionSwitch(` (26/26 migrados)
- [x] Migrar `NavigationBar(` nos apps ativos para `KrillionGlideNavigationBar(` (18/18 migrados)
- [x] Migrar `TabRow` / barras segmentadas (`PrimaryScrollableTabRow` de `appmanager` preservada para não truncar contadores longos como `Permissions (45)`)
- [x] Migrar lupas/buscas dos apps ativos para `KrillionExpandableSearchFab` (16/17 migradas; `launcher` mantém `UniversalSearchDialog` com magnetic press)
- [x] Migrar `DropdownMenu` / popovers principais (`messages`, `notes`, `files`, `tasks`, `music`, `camera`, `calculator`) para `KrillionOriginMenu` (12/12 migrados)
- [x] Validar `testAllDebug assembleAllDebug` (`--max-workers=2`)

### Wave D: Rollout direcionado (#10, #2, #6, #5, #9, #3)
- [x] **#10 Liquid heart/pin/check:** `email`, `gallery`, `messages`, `notes` (+ `NoteEditorScreen`), `phone`, `weather`
- [x] **#2 Hold to confirm:** `cleaner`, `messages`, `notes`, `launcher`
- [x] **#6 Button to progress:** `manager` (verificar atualizações) e `video` (exportação no editor)
- [x] **#5 Skeleton handoff:** `music` (letras LRCLIB e prévia Auto-Tag), `gallery` (`PhotoEditorScreen`) e `weather` (mapa de risco)
- [x] **#9 Velocity tilt:** `launcher` (grade e lista da gaveta), `notes` e `tasks`
- [x] **#3 Magnetic press:** lupas flutuantes (global), FABs principais (`calendar`, `clock`, `email`, `files`, `messages`, `notes`, `phone`, `tasks`) e obturador (`camera`)

### Wave E: Verificação final
- [x] Verificar higiene (zero travessões, zero claims absolutos de modo desconectado, `apps/contacts/` intacto)
- [x] Rodar `:core:designsystem:testDebugUnitTest testAllDebug assembleAllDebug --no-daemon --max-workers=2`
- [x] Smoke test no emulador headless `krillion_api36` (`manager`, `weather`, `launcher`, `music`, `cleaner`, `messages`) via `.LauncherDark`
- [x] Reportar resumo final em português e confirmar se deseja lançar `v0.2.2`
