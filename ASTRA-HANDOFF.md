# ASTRA HANDOFF — ProjetoFio (FIO-ASCENSION-001)

> **Data:** 2026-12-18  
> **De:** Antigravity (Principal Engineer — Project Ascension)  
> **Para:** Astra (Próximo Engenheiro Principal)  
> **Branch recuperável:** `antigravity/fio-ascension-v1` (baseada em `origin/antigravity/sereno-deep-refinement-v1` @ `8cf406f`)  
> **Bússola de entrada rápida:** [`BUSSOLA.md`](BUSSOLA.md)

---

## 1. Resumo Executivo: O que Você Está Recebendo

Você está recebendo um **aplicativo Android funcional, compilável (Debug e Release), verificado em emulador real API 36**, com **895/895 testes unitários verdes**, **0 erros de lint**, repositório Git íntegro e toda a verdade técnica reconciliada sem maquiagem.

### O que foi recuperado, diagnosticado e entregue nesta missão

1. **Recuperação da Verdade e Integridade do Repositório (`FIO-ASCENSION-001`):**
   - Localizado o workspace real após migração de pasta (`C:\Users\phped\Projetos\ProjetoFio\ProjetoFio`).
   - Reparado o ponteiro `.git` corrompido (apontava para worktree deletado do Codex), restaurando histórico completo conectado ao `origin` GitHub sem perda de nenhum arquivo local.
   - Restaurado `app/scripts/run-emulator-credential-profile.ps1` ausente na cópia local.
   - **Build reproduzível restaurado (commit `91e400f`):** adicionados os checksums SHA-256 ausentes de 4 artefatos de classpath (`jdom2:2.0.6` key ignored + `guava-parent:33.4.0-jre` + `junit-bom:5.11.0-M2.module`) em `app/gradle/verification-metadata.xml` para compatibilidade total com Gradle 9.5.0.

2. **Melhorias de Produto de Alto Impacto em Guardar e Encontrar (commit `7f0c224`):**
   - **Zero perda de rascunho em background (`flushDraft`):** fechada a janela de perda de 700ms do debounce de autosave. `MainActivity.onPause()` agora dispara `viewModel.flushDraft()` com `withContext(NonCancellable)`, persistindo o rascunho criptografado antes de ir para segundo plano e evitando duplicação de gravação ou ressurreição pós-`saveEntry()`.
   - **Compartilhamento nativo Android (`ACTION_SEND` `text/plain`):** adicionado `<intent-filter>` em `AndroidManifest.xml`, domínio puro `SharedTextIngress.kt` (sanitização de NUL, teto 256 KB anti-OOM, preservação verbatim, merge não destrutivo com rascunho existente), fila segura em `MainActivity` (nunca burla `PrivacyCover`/`AppLock`) e tratamento de arranque frio (*cold start*) em `FioViewModel`.
   - **Fidelidade e performance em Encontrar (`LocalSearchService` + `ArchiveScreen`):**
     - Eliminada normalização duplicada de texto por hit em `LocalSearchService` e adicionada injeção determinística de `Clock` (mantendo early-exit `< 200ms` para 10k notas).
     - Corrigido bug em `ArchiveScreen.kt`: filtros de categoria (`Fixadas`, `Favoritas`, `Retornadas`) agora compõem corretamente com busca ativa, e a interface exibe a contagem factual de resultados + aviso de notas seladas ocultas (`searchSealedCountSummary`, Invariante I-16).

3. **Correção Visual Real Detectada por Inspeção de Screenshot Ao Vivo (commit `579d636`):**
   - Ao executar o app no emulador API 36 e inspecionar `01-home-sereno-live.png`, foi detectado que o Tema Sereno desenhava ícones **pretos** na barra de status sobre o fundo escuro oliva (`SerenoOliveDark`), falhando contraste WCAG AA.
   - Corrigido `resolveSystemBarsConfiguration` em `Theme.kt` para usar `SerenoOliveDark` + `useLightIcons = true` em ambos os modos, com prova visual pós-correção em `plans/evidence/FIO-ASCENSION-001/04-home-sereno-statusbar-fixed-live.png`.

4. **Execução Real em Emulador API 36 (`FioForja_API36_APK`):**
   - APK Debug instalado e executado em cold launch.
   - Fluxo real de `ACTION_SEND` verificado com `adb shell am start` + `uiautomator dump` + screenshot (`02-action-send-draft-live.png`).
   - Sobrevivência real do rascunho após `KEYCODE_HOME` + `am force-stop` + relaunch comprovada (`03-draft-survived-process-death-live.png`).
   - Suíte instrumentada completa executada via `AndroidJUnitRunner`: **253/285 passaram**; as **32 falhas pré-existentes** foram capturadas integralmente em `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log` e diagnosticadas (drift de datas de junho/2026, dupla chamada de `setContent` em testes antigos e fixtures desatualizadas).

---

## 2. Artefatos Entregues e Onde Encontrá-los

| Artefato | Caminho | Estado |
|---|---|---|
| **Bússola do Projeto** | [`BUSSOLA.md`](BUSSOLA.md) | Atualizado (2026-12-18) |
| **Estado Vivo** | [`plans/PROJECT-STATE.md`](plans/PROJECT-STATE.md) | Atualizado e reconciliado |
| **Gates de Qualidade (G01–G15)** | [`plans/QUALITY-GATES.md`](plans/QUALITY-GATES.md) | Atualizado com notas honestas |
| **Índice de Evidências** | [`plans/EVIDENCE-INDEX.md`](plans/EVIDENCE-INDEX.md) | Hashes, logs e screenshots |
| **Decisões Arquiteturais & Harvest** | [`plans/ARCHITECTURE-DECISIONS.md`](plans/ARCHITECTURE-DECISIONS.md) | ADRs + tabela KEEP/ADAPT/REPLACE |
| **Próxima Alavancagem (Backlog Astra)** | [`plans/NEXT-LEVERAGE.md`](plans/NEXT-LEVERAGE.md) | Priorizado por impacto real |
| **APK Debug Verificado** | `app/mobile/build/outputs/apk/debug/mobile-debug.apk` | `17.168.302 bytes` · SHA-256 `ACEDC18BA122EEE7D2325B71FBA826F19C63EBE98C5C21CF940C5E2EA85B14A4` |
| **APK Release Compilado** | `app/mobile/build/outputs/apk/release/mobile-release-unsigned.apk` | `12.650.841 bytes` · SHA-256 `589010DAAEE65CE2D0E9BF2F206FA30E5AE8EC62D8309A81CBE86FAE83DD3D30` |
| **Capturas Reais API 36** | `plans/evidence/FIO-ASCENSION-001/01..04-*.png` | 4 screenshots reais verificados |
| **Log Instrumentado API 36** | `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log` | 285 testes executados (253 PASS, 32 FAIL pré-existentes) |

---

## 3. Limitações Conhecidas (Transparência Total)

1. **32/285 testes instrumentados pré-existentes falham no AVD API 36:** não há P0 de produção neles — são bugs nos próprios testes antigos (datas fixas de 2026-06-15 agora no passado, múltiplos `composeRule.setContent` no mesmo método, asserts para textos antigos de `SettingsScreen`/`ProfileScreen`). Corrigi-los é o **Item #1** em `plans/NEXT-LEVERAGE.md`.
2. **Exportação v1.0 ainda não inclui `entry_observations`:** observações posteriores salvas na tabela `entry_observations` (Schema 5) ficam seguras no banco criptografado, mas ainda não são serializadas no arquivo exportado `.md`/`.txt` (exige ADR aditivo sobre formato v1.1 ou seção compatível).
3. **Gates físicos/humanos continuam abertos:** TalkBack em aparelho físico, segundo fabricante Android (além do Xiaomi Poco validado em ago/2026), revisão criptográfica independente (`docs/security/CRYPTO-REVIEW-PACKET.md`) e piloto humano (`pilot/`).
4. **Push para GitHub:** commits permanecem seguros na branch local `antigravity/fio-ascension-v1` aguardando autorização explícita do fundador para `git push` ou PR.

---

## 4. Primeiro Passo Recomendado para o Astra

1. Leia `BUSSOLA.md` e `plans/NEXT-LEVERAGE.md`.
2. Ataque o **Item #1 de `NEXT-LEVERAGE.md`**: sanear os 32 testes instrumentados quebrados em `app/mobile/src/androidTest/` para levar a execução real em API 36 de `253/285` para `285/285` verdes.
3. Em seguida, avalie o **Item #2** (incluir `entry_observations` na exportação preservando compatibilidade com `fio-export-v1`) e o **Item #3** (tolerância controlada a pequenos erros de digitação / busca em observações sem violar Invariante I-01).
