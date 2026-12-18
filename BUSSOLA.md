# BÚSSOLA DO PROJETO — FIO (LEIA EM 60 SEGUNDOS)

> **Última verificação real:** 2026-12-18  
> **Repositório canônico local:** `C:\Users\phped\Projetos\ProjetoFio\ProjetoFio`  
> **Remoto GitHub:** `https://github.com/phpedrogarcia-afk/projetofio.git`  
> **Branch ativa verificada (publicada no GitHub):** `antigravity/fio-ascension-v1` (base `antigravity/sereno-deep-refinement-v1` @ `8cf406f`)  
> **Baseline comprovada:** **907/907** testes unitários verdes (71 classes) · **0** erros de lint · **294/294** testes instrumentados reais aprovados no AVD API 36 (**0 falhas**) · APKs Debug e Release compiláveis.

---

## 1. O que é o Fio (Identidade Inegociável)

O **Fio** (`com.projetofio.app`, Android nativo em Kotlin + Jetpack Compose + Room Schema 5 + AES-256-GCM/Keystore, `minSdk 26`) é um aplicativo **privado, local-first e offline-first** de notas, pensamentos e memórias pessoais.

Ele existe para resolver três necessidades humanas:
1. **Guardar** — captura sem atrito, rascunho criptografado com sobrevivência a process death e recebimento via `ACTION_SEND` (`text/plain`).
2. **Encontrar** — busca lexical local em memória (folding PT-BR, frases exatas entre aspas, busca em observações posteriores, fallback determinístico de 1 typo, trechos verbatim, contagem factual de notas seladas e filtros compostos).
3. **Reencontrar** — devoluções no tempo (`Entry` separado de `ReturnAttempt`), respeitando consentimento explícito, cooldown de 7 dias, janelas silenciosas e prioridade de janela solicitada (ADR-052).

> **Não confunda este repositório** com `FioOS`, `FioManager`, `FioForja`, `FioIdeias` ou `FioFilter`. Este repositório é **exclusivamente o aplicativo Android Fio**.

---

## 2. Mapa de Entrada Rápida para Qualquer IA (Astra, Codex, Claude, Antigravity)

Leia **apenas** estes arquivos antes de agir (evite full scan do repositório):

| Ordem | Arquivo | Para quê |
|---|---|---|
| 1 | `BUSSOLA.md` *(este arquivo)* | Orientação instantânea, comandos, mapa de código e verdades reais |
| 2 | `ASTRA-HANDOFF.md` | Handoff técnico executivo da missão Project Ascension |
| 3 | `plans/PROJECT-STATE.md` | Estado vivo consolidado de cada subsistema |
| 4 | `plans/QUALITY-GATES.md` | Matriz honesta G01–G15 (`PASS` / `PASS_WITH_LIMITATIONS` / lacunas) |
| 5 | `plans/NEXT-LEVERAGE.md` | Próximas intervenções de maior retorno técnico/produto |
| 6 | `AGENTS.md` + `docs/atlas/INVARIANTS.md` | Regras invioláveis e invariantes I-01..I-40 |
| 7 | `docs/DECISIONS.md` + `plans/ARCHITECTURE-DECISIONS.md` | ADRs aceitos (ADR-001..ADR-053) e decisões de engenharia |

---

## 3. Mapa Direto do Código-Fonte (`app/mobile/src/main/java/com/projetofio/app/`)

| Necessidade | Arquivos Principais | O que fazem na prática |
|---|---|---|
| **Entrada / Lifecycle / Intents** | `MainActivity.kt`, `FioApplication.kt`, `AndroidManifest.xml` | AppLock, `PrivacyCover`, `FLAG_SECURE` (release), flush de draft em `onPause`, `ACTION_SEND` (`text/plain`), `ACTION_OPEN_RETURN`, SAF import/export |
| **Estado da UI** | `ui/FioViewModel.kt`, `ui/FioApp.kt` | `FioUiState`, `HorizontalPager` (4 abas: `Início`, `Arquivo`, `Você`, `Ajustes`), `flushDraft()`, `receiveSharedText()` |
| **Guardar (Escrita)** | `ui/home/HomeScreen.kt`, `application/FioService.kt`, `domain/SharedTextIngress.kt` | Editor em papel, rascunho cifrado singleton, política temporal (`ReturnPolicy`), lacre (`lockedUntil`), validade efêmera (`expiresAt`) |
| **Encontrar (Busca)** | `search/LocalSearchService.kt`, `search/LexicalTokenizer.kt`, `ui/archive/ArchiveScreen.kt`, `ui/search/SearchSemantics.kt` | Scan-on-demand em memória (notas + observações ativas), folding NFD PT-BR, frases exatas entre aspas, fallback determinístico de 1 typo (tokens ≥ 5), early-exit, `sealedCount` factual e filtros compostos |
| **Reencontrar (Tempo)** | `domain/TimeReturnEngine.kt`, `application/TimeReturnsService.kt`, `ui/returns/ReturnScreen.kt` | Motor V0 temporal puro (ADR-041/052), cooldown 7d, tiers bootstrap 7/14/30d, quiet hours, WorkManager + notificação genérica |
| **Detalhe & Observações** | `ui/entry/EntryDetailScreen.kt` | Leitura carta, editar/excluir, favoritar/fixar, lacrar, camada separada `EntryObservation` (não muta original) |
| **Arquivo & Universo** | `ui/archive/ArchiveScreen.kt`, `ui/archive/UniverseView.kt` | Lista cronológica determinística (`isPinned DESC, originalCreatedAt DESC`), filtros, visualização orbital |
| **Import / Export** | `domain/LocalImportParser.kt`, `application/ImportService.kt`, `application/ExportCoordinator.kt`, `application/FioService.kt`, `ui/settings/LastExportStore.kt` | Import Fio TXT / Fio Markdown (`fio-export-v1`) / blocos `--- FIO ENTRY ---` com SHA-256 dedup e rollback 30d; Export `.md`/`.txt` + observações posteriores (ADR-053) + SHA-256 + guarda de reentrância + data calma da última cópia |
| **Persistência & Cripto** | `persistence/FioDatabase.kt`, `persistence/FioDao.kt`, `persistence/RoomFioRepository.kt`, `crypto/AesGcmContentCipher.kt` | Room Schema 5 (`MIGRATION_1_2`..`4_5`), chaves estrangeiras (`CASCADE`/`SET NULL`), AES-256-GCM + AAD + Android Keystore |
| **Temas & Acessibilidade** | `ui/theme/Theme.kt`, `ui/theme/Color.kt`, `ui/theme/FioBackdrop.kt`, `ui/theme/sereno/`, `ui/theme/cosmic/` | Temas `SERENO` (padrão, oliva/marfim/latão) e `CEU_NOTURNO` (cósmico), barras de sistema WCAG AA |

---

## 4. Comandos Exatos de Compilação e Verificação (Windows PowerShell)

Execute a partir de `C:\Users\phped\Projetos\ProjetoFio\ProjetoFio\app`:

```powershell
# 1. Suíte unitária completa (907 testes — L2)
.\gradlew.bat :mobile:testDebugUnitTest --no-daemon

# 2. Verificação pré-merge completa (unitários + APKs debug/release + lint — L3)
.\gradlew.bat :mobile:testDebugUnitTest :mobile:assembleDebug :mobile:assembleRelease :mobile:lintDebug --no-daemon

# 3. Compilar APK de testes instrumentados
.\gradlew.bat :mobile:assembleDebugAndroidTest --no-daemon

# 4. Executar suíte instrumentada real no emulador/aparelho via ADB (sem overhead UTP/Netty)
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r -t mobile\build\outputs\apk\debug\mobile-debug.apk
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r -t mobile\build\outputs\apk\androidTest\debug\mobile-debug-androidTest.apk
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am instrument -w com.projetofio.app.test/androidx.test.runner.AndroidJUnitRunner
```

> **AVD disponível nesta máquina:** `FioForja_API36_APK` (`$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe -avd FioForja_API36_APK -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect`).

---

## 5. Regras de Ouro (Violar = Regressão de Produto)

1. **Palavras sagradas (I-01):** Nunca reescrever, resumir, diagnosticar ou gerar significado autobiográfico por IA.
2. **Muro Search × Returns (I-20):** Busca nunca seleciona ou comanda Devoluções; Devoluções nunca leem queries.
3. **Zero vazamento de plaintext (I-01, I-08, I-14):** Plaintext, queries e observações nunca entram em logs, analytics ou rede. Zero permissão `INTERNET`.
4. **Controles explícitos vencem algoritmos (I-21..I-26):** Pausa, `NEVER`, lacre, lixeira 30d e exclusão definitiva sempre prevalecem.
5. **Zero gamificação (I-28):** Sem streaks, metas, selos, feeds ou notificações insistentes.
6. **Git seguro (I-32):** Nunca commitar em `main`; nunca usar `git add .` ou `git add -A`; sempre stage explícito.
7. **Honestidade radical (I-34, I-35):** Nunca reportar gate físico/humano ou teste instrumentado como passado sem execução real e evidência registrada.

---

## 6. Realidade vs. Documentos Antigos (Armadilhas Já Resolvidas)

- **`FIO-PRODUCT-STATE.md` (ago/2026) estava desatualizado:** citava suporte a Day One / Google Keep / Diaro / Journey / JSON. **Verdade do código:** `LocalImportParser.kt` suporta exclusivamente Fio TXT, Fio Markdown (`fio-export-v1`) e blocos genéricos `--- FIO ENTRY ---` (rejeitando binários/containers/HTML ativo por segurança).
- **`README.md` antigo citava 51 testes e Schema 3:** a base real está em **Room Schema 5** e **907 testes unitários** (71 classes).
- **Navegação viva atual (`FioApp.kt`):** usa `HorizontalPager` com 4 abas (`Início`, `Arquivo`, `Você`, `Ajustes`). A busca viva roda dentro de `ArchiveScreen.kt` (enquanto `SearchScreen.kt` existe como superfície isolada coberta por testes).
- **Build flags (`ProjectContractTest.kt`):** `TIME_RETURNS_ENGINEERING_ENABLED` e `LOCAL_IMPORT_ENGINEERING_ENABLED` são `true` apenas na variante `validation` (`false` em `debug`/`release`).
- **Suíte instrumentada real:** contém **294 testes** (30 classes, incluindo os 9 métodos de `EncryptedPersistenceTest` destravados em `aac2469`). Em execução real no AVD API 36 (2026-12-18), **294/294 passaram (0 falhas)** — log completo em `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log`.
