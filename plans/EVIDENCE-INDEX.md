# EVIDENCE INDEX — Evidências Verificáveis do ProjetoFio

> **Atualizado em:** 2026-12-18 · **Branch:** `antigravity/fio-ascension-v1`

---

## 1. Evidências da Missão FIO-ASCENSION-001 (2026-12-18)

| Tipo | Evidência / Caminho | Resultado Comprovado |
|---|---|---|
| **Unit Tests (L2/L3)** | `app/mobile/build/reports/tests/testDebugUnitTest/index.html` | **895 testes, 0 falhas, 0 ignorados** (69 classes, 58,76s) |
| **Static Analysis (L3)** | `app/mobile/build/reports/lint-results-debug.html` | **0 erros** (30 avisos informacionais, 1 hint) |
| **Debug APK (G13)** | `app/mobile/build/outputs/apk/debug/mobile-debug.apk` | `17.168.302 bytes` · SHA-256 `ACEDC18BA122EEE7D2325B71FBA826F19C63EBE98C5C21CF940C5E2EA85B14A4` |
| **Release APK (G13)** | `app/mobile/build/outputs/apk/release/mobile-release-unsigned.apk` | `12.650.841 bytes` · SHA-256 `589010DAAEE65CE2D0E9BF2F206FA30E5AE8EC62D8309A81CBE86FAE83DD3D30` |
| **Live Screenshot — Baseline** | `plans/evidence/FIO-ASCENSION-001/01-home-sereno-live.png` | Home Sereno no AVD API 36 — revelou bug de contraste da barra de status escura sobre fundo oliva |
| **Live Screenshot — `ACTION_SEND`** | `plans/evidence/FIO-ASCENSION-001/02-action-send-draft-live.png` | Texto e assunto compartilhados via Android Share renderizados verbatim no editor `Guardar` com botão ativo |
| **Live Screenshot — Process Death** | `plans/evidence/FIO-ASCENSION-001/03-draft-survived-process-death-live.png` | Rascunho criptografado intacto após `KEYCODE_HOME` + `am force-stop` + cold relaunch (`flushDraft` em `onPause`) |
| **Live Screenshot — Status Bar Fix** | `plans/evidence/FIO-ASCENSION-001/04-home-sereno-statusbar-fixed-live.png` | Barra de status com ícones brancos nítidos (WCAG AAA) sobre fundo oliva escuro `SerenoOliveDark` |
| **Instrumented Run Real (API 36)** | `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log` | `AndroidJUnitRunner` executado em `FioForja_API36_APK`: **285 testes executados, 253 PASS, 32 FAIL** (falhas pré-existentes catalogadas) |

---

## 2. Checkpoints Git da Missão FIO-ASCENSION-001

| Commit | Descrição | Escopo |
|---|---|---|
| `8cf406f` | `docs(evidence): organize visual regression screenshots for sereno and cosmic themes` | Base sincronizada com `origin/antigravity/sereno-deep-refinement-v1` |
| `91e400f` | `build(gradle): add missing SHA-256 verification metadata for Gradle 9.5.0 reproducible builds` | `app/gradle/verification-metadata.xml` |
| `7f0c224` | `feat(core): add pause draft flush, ACTION_SEND share ingress, archive filter+search composition and sealed count notice` | `AndroidManifest.xml`, `MainActivity.kt`, `SharedTextIngress.kt`, `LocalSearchService.kt`, `FioApp.kt`, `FioViewModel.kt`, `ArchiveScreen.kt` + 8 testes de regressão |
| `579d636` | `fix(theme): use light system bar icons on dark olive Sereno backdrop for WCAG AA contrast` | `Theme.kt`, `FioVisualThemeSystemBarsTest.kt` |

---

## 3. Evidências Históricas Preservadas (Referência)

| Área | Localização | Escopo |
|---|---|---|
| **Inventário de 68+ classes de teste** | `plans/HARDENING-CADENCE-REPORT.md` | Mapa detalhado por subsistema e contratos |
| **Refinamento Visual Sereno** | `plans/evidence/FIO-SERENO-DEEP-REFINEMENT-01/` | 12 capturas comparativas Sereno × Céu Noturno |
| **Dogfood & Layout Cósmico** | `plans/evidence/FIO-PRODUCT-DOGFOOD-01/`, `plans/evidence/FIO-COSMIC-LAYOUT-SYSTEM-01/` | Capturas de auditoria funcional e visual |
| **Segurança & Plaintext Boundary** | `plans/evidence/2026-08-11-m1-plaintext-boundary-trace.md`, `docs/security/CRYPTO-REVIEW-PACKET.md` | Rastreamento de plaintext e pacote de revisão externa |
| **Benchmark Pesquisa Semântica** | `research/search/RESEARCH-LOG.md` | Critérios de kill e benchmark sintético PT-BR (ADR-041) |
