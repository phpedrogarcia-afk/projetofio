# FIO-P04 — simulação de process death e sobrevivência de rascunho (draft)

**Status:** DONE  
**Type:** code/test  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/RISK-MAP.md` (item K-10: draft perdido em process death no meio do save)
- `docs/atlas/TEST-MAP.md` (Process death no meio de save/import)
- `app/mobile/src/main/java/com/projetofio/app/application/FioService.kt`
- `app/mobile/src/main/java/com/projetofio/app/ui/FioViewModel.kt`
- `app/mobile/src/test/java/com/projetofio/app/application/DraftSurvivesFailedInsertTest.kt`

## OPTIONAL

- `app/mobile/src/androidTest/java/com/projetofio/app/AdverseConditionTest.kt` (cenários de falha SQLite e rollback)
- `plans/evidence/2026-08-11-m1-poco-manual-validation.md` (validação física anterior em POCO M3 Pro)
- `app/scripts/run-emulator-adverse-profiles.ps1` (automação de perfil adverso com process death)

## DO NOT READ FOR THIS TASK

Busca lexical/semântica, motor de devolução (Returns), design visual/vetores Sereno, exportação SAF e relatórios de pesquisa externa.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P04.md` (este context pack)
- `packets/INDEX.md` (registro do packet como READY)
- `app/mobile/src/test/java/com/projetofio/app/application/DraftSurvivesFailedInsertTest.kt` (testes de sobrevivência a frio pós-morte do processo)
- `plans/PROJECT-STATE.md` (registro de conformidade do K-10)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.application.DraftSurvivesFailedInsertTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Garantir e documentar contratualmente que as palavras do usuário nunca são perdidas em cenários de finalização abrupta do processo (process death / app kill pelo Android), comprovando que o rascunho em edição é persistido de forma cifrada antes de qualquer transação de persistência e recuperado intacto na inicialização a frio subsequente.

## Contract

- Respeitar rigorosamente os invariantes I-01 (preservar texto exato sem alteração), I-02 (zero plaintext em logs, disco ou memória persistente sem cifra AES-GCM), I-05 (offline-first estrito) e I-06 (nunca perder palavras escritas).
- Mitigar o risco registrado **K-10** (`docs/atlas/RISK-MAP.md`): o rascunho em memória é resguardado de forma atômica/cifrada no Room (`drafts`) antes do disparo da transação de `Entry`.
- Fronteira adversarial: encerramento abrupto do processo (`SIGKILL` / `am kill` / OOM killer) durante a digitação ou durante a chamada de `saveEntry()`. Na reinicialização a frio em nova instância de serviço/processo, `loadDraft()` deve retornar o conteúdo íntegro.
- Escopo estritamente negativo: NÃO usar SharedPreferences não-criptografadas ou SavedState em claro para rascunhos; NÃO alterar esquemas de banco Room; NÃO introduzir coletores de telemetria ou bibliotecas externas.

## Acceptance

1. Context pack formalizado e alinhado com o Atlas e `RISK-MAP.md`.
2. Testes de ciclo de vida e reinicialização a frio (cold start) incorporados na suíte unitária reproduzindo a recuperação de rascunho após término do processo anterior.
3. Suíte de testes unitários permanece 100% verde (>= 163 testes sem falhas nem skips).
4. `PROJECT-STATE.md` atualizado com o status de mitigação do risco K-10.

## Risks and stop conditions

- **Parar imediatamente** se a mitigação do ciclo de vida demandar serialização de rascunhos em plaintext no disco (violação direta de I-02).
- **Parar com SCOPE EXPANSION REQUIRED** se a simulação exigir modificação de arquitetura do `FioDatabase` ou Room Schema 5.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `DraftSurvivesFailedInsertTest.kt` | Simulação de término abrupto de processo e recuperação a frio de rascunhos em nova sessão de serviço |
