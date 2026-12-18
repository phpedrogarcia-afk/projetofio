# EVIDENCE INDEX — Evidências Verificáveis do ProjetoFio

> **Atualizado em:** 2026-12-18 · **Branch:** `antigravity/fio-ascension-v1`

---

## 1. Evidências da Missão FIO-ASCENSION-001 (2026-12-18)

| Tipo | Evidência / Caminho | Resultado Comprovado |
|---|---|---|
| **Unit Tests (L2/L3)** | `app/mobile/build/reports/tests/testDebugUnitTest/index.html` | **907 testes, 0 falhas, 0 ignorados** (71 classes, cobrindo L2/ADR-053 + L3 + L4 + L5) |
| **Static Analysis (L3)** | `app/mobile/build/reports/lint-results-debug.html` | **0 erros** (32 avisos informacionais, 1 hint) |
| **Debug APK (G13)** | `app/mobile/build/outputs/apk/debug/mobile-debug.apk` | `17.178.002 bytes` · SHA-256 `629869E26E55A6B0901437E40C90AADBB6119C50577AF64B9BDB2FB4B5ED07C2` |
| **Release APK (G13)** | `app/mobile/build/outputs/apk/release/mobile-release-unsigned.apk` | `12.650.841 bytes` · SHA-256 `18A1EA48415910A8E2E64537396BC538441E50146CB9B66068560B39281C1FE6` |
| **AndroidTest APK (G12)** | `app/mobile/build/outputs/apk/androidTest/debug/mobile-debug-androidTest.apk` | `1.579.417 bytes` · SHA-256 `28E90CF0A021F8C4BA526A7C03F0F35E9242ED37F57C16433DAA8C32E9F92CDA` |
| **Live Screenshot — Baseline** | `plans/evidence/FIO-ASCENSION-001/01-home-sereno-live.png` | Home Sereno no AVD API 36 — revelou bug de contraste da barra de status escura sobre fundo oliva |
| **Live Screenshot — `ACTION_SEND`** | `plans/evidence/FIO-ASCENSION-001/02-action-send-draft-live.png` | Texto e assunto compartilhados via Android Share renderizados verbatim no editor `Guardar` com botão ativo |
| **Live Screenshot — Process Death** | `plans/evidence/FIO-ASCENSION-001/03-draft-survived-process-death-live.png` | Rascunho criptografado intacto após `KEYCODE_HOME` + `am force-stop` + cold relaunch (`flushDraft` em `onPause`) |
| **Live Screenshot — Status Bar Fix** | `plans/evidence/FIO-ASCENSION-001/04-home-sereno-statusbar-fixed-live.png` | Barra de status com ícones brancos nítidos (WCAG AAA) sobre fundo oliva escuro `SerenoOliveDark` |
| **Instrumented Run Real (API 36)** | `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log` | `AndroidJUnitRunner` executado em `FioForja_API36_APK`: **294/294 testes PASS (0 falhas)** (30 classes, incluindo `EncryptedPersistenceTest` 9/9) |

---

## 2. Checkpoints Git da Missão FIO-ASCENSION-001

| Commit | Descrição | Escopo |
|---|---|---|
| `8cf406f` | `docs(evidence): organize visual regression screenshots for sereno and cosmic themes` | Base sincronizada com `origin/antigravity/sereno-deep-refinement-v1` |
| `91e400f` | `build(gradle): add missing SHA-256 verification metadata for Gradle 9.5.0 reproducible builds` | `app/gradle/verification-metadata.xml` |
| `7f0c224` | `feat(core): add pause draft flush, ACTION_SEND share ingress, archive filter+search composition and sealed count notice` | `AndroidManifest.xml`, `MainActivity.kt`, `SharedTextIngress.kt`, `LocalSearchService.kt`, `FioApp.kt`, `FioViewModel.kt`, `ArchiveScreen.kt` + 8 testes de regressão |
| `579d636` | `fix(theme): use light system bar icons on dark olive Sereno backdrop for WCAG AA contrast` | `Theme.kt`, `FioVisualThemeSystemBarsTest.kt` |
| `2eb573c` | `docs(ascension): add project BUSSOLA, Astra handoff suite, quality gates, and API 36 live evidence` | `BUSSOLA.md`, `ASTRA-HANDOFF.md`, `plans/*`, screenshots API 36 |
| `aac2469` | `test(androidTest): harden instrumented suite to 294/294 passing on API 36` | 16 arquivos em `app/mobile/src/androidTest/` + `instrumented-api36-run.log` |
| `ae4a32f` | `feat(export): serialize posterior EntryObservations in local export (ADR-053)` | `FioService.kt`, `ExportRoundTripTest.kt`, `docs/DECISIONS.md`, `docs/export-format.md` |
| `13fcaf7` | `docs(ascension): sync BUSSOLA, Astra handoff, and gates after L1 (294/294 AVD) and L2 (ADR-053)` | `BUSSOLA.md`, `ASTRA-HANDOFF.md`, `plans/*`, `instrumented-api36-run.log` |
| `2a437b7` | `hardening(export): add ExportCoordinator reentrancy guard, explicit stream flush, and SAF failure tests` | `ExportCoordinator.kt`, `AndroidDocumentWriter.kt`, `ExportCoordinatorTest.kt` |
| `ce721e5` | `feat(search): search posterior observations, exact quoted phrases, and controlled 1-typo fallback` | `SearchRepository.kt`, `FioDao.kt`, `RoomFioRepository.kt`, `LexicalTokenizer.kt`, `LocalSearchService.kt`, `ObservationPhraseAndTypoSearchTest.kt` |
| `05fa315` | `feat(export): add calm local last-export timestamp indicator (K-01 / D-5 mitigation)` | `LastExportStore.kt`, `MainActivity.kt`, `FioApp.kt`, `SettingsScreen.kt`, `LastExportStoreTest.kt` |

---

## 3. Evidências Históricas Preservadas (Referência)

| Área | Localização | Escopo |
|---|---|---|
| **Inventário de 68+ classes de teste** | `plans/HARDENING-CADENCE-REPORT.md` | Mapa detalhado por subsistema e contratos |
| **Refinamento Visual Sereno** | `plans/evidence/FIO-SERENO-DEEP-REFINEMENT-01/` | 12 capturas comparativas Sereno × Céu Noturno |
| **Dogfood & Layout Cósmico** | `plans/evidence/FIO-PRODUCT-DOGFOOD-01/`, `plans/evidence/FIO-COSMIC-LAYOUT-SYSTEM-01/` | Capturas de auditoria funcional e visual |
| **Segurança & Plaintext Boundary** | `plans/evidence/2026-08-11-m1-plaintext-boundary-trace.md`, `docs/security/CRYPTO-REVIEW-PACKET.md` | Rastreamento de plaintext e pacote de revisão externa |
| **Benchmark Pesquisa Semântica** | `research/search/RESEARCH-LOG.md` | Critérios de kill e benchmark sintético PT-BR (ADR-041) |
