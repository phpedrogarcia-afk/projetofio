# FIO-P16 — analytics remoto fechado (opcional ADR-017 vs princípio zero tráfego de rede D-2)

**Status:** READY  
**Type:** research/decision  
**Context:** MEDIUM (5 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/DECISIONS.md` (ADR-017: Analytics is content-free and closed-schema)
- `docs/09-ANALYTICS-EXPERIMENTS.md` (Especificação de telemetria fechada do piloto e stop conditions)
- `docs/proposals/OPEN-DECISIONS-PROPOSALS.md` (Decisão D-2: Zero Network Traffic vs Closed Schema Transport)
- `docs/atlas/INVARIANTS.md` (Invariantes I-01, I-04, I-05: Local-first, sem vazamento de plaintext, zero internet permission)
- `app/mobile/src/main/AndroidManifest.xml` (Ausência deliberada de `android.permission.INTERNET`)

## OPTIONAL

- `docs/04-PRIVACY-AND-THREAT-MODEL.md` (Superfície de ataque de rede e privacidade)
- `pilot/PILOT-PROTOCOL.md` (Coleta em entrevistas presenciais vs telemetria remota)

## DO NOT READ FOR THIS TASK

Pesquisa vetorial com EmbeddingGemma, tokens visuais Sereno, lógicas de migração Room de datas civis.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P16.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P16 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar a análise técnica e as implicações de privacidade da Decisão D-2 e do ADR-017, avaliando o trade-off entre manter o ProjetoFio estritamente sem permissão de rede (`android.permission.INTERNET` ausente) versus implementar um transporte remoto de telemetria técnica de schema fechado estritamente para o piloto experimental.

## Contract

- Respeitar rigorosamente os invariantes I-01 / I-05 (local-first e offline), I-03 / I-04 (segurança e zero vazamento de plaintext/metadados) e I-08 (sem profiling, streaks, anúncios ou otimização de engajamento).
- **Diagnóstico da Decisão D-2 (A Prova Auditável da Desconexão):**
  - O ADR-017 define minuciosamente que qualquer telemetria de piloto deve ter *schema fechado* (`studyParticipantId`, `deliveredAlgorithm`, `ageBucket`, resposta `yes`/`no`) e zero campos livres ou conteúdo de diário.
  - No entanto, a plataforma Android opera sob permissões declarativas: para enviar qualquer byte via HTTP, o manifesto precisa conter `<uses-permission android:name="android.permission.INTERNET" />`.
  - A ausência total de permissão de internet é hoje o ativo de confiança mais valioso do Fio: um usuário ou pesquisador de segurança pode inspecionar o APK ou a listagem na Play Store e verificar imediatamente que o aplicativo é **estruturalmente incapaz de enviar dados para fora do aparelho**.
- **Opções Estruturadas para Apreciação do Fundador:**

| Opção | Permissão `INTERNET` | Coleta do Piloto | Confiança e Auditoria | Recomendação |
|---|---|---|---|---|
| **A (Zero Network Traffic - Recomendada)** | Ausente (não declarada no AndroidManifest). | Formulários pós-retorno fora do app ou exportação manual de arquivo de diagnóstico técnico com consentimento presencial (`PILOT-PROTOCOL.md`). | Máxima. Impossível haver exfiltração remota mesmo em caso de bug ou vulnerabilidade de código. | **Aprovada para Produção e Piloto:** Preserva o santuário offline do Fio intacto. |
| **B (Transporte Remoto de Schema Fechado)** | Presente no manifesto. | Endpoints REST/gRPC próprios com certificate pinning enviando apenas os eventos listados em ADR-017 (`return_scheduled`, `return_opened`, `return_feedback_submitted`). | Alta em termos de dados coletados, porém frágil na percepção pública (usuários desconfiam de apps de diário que pedem permissão de internet). | **Desaconselhada:** Custo de infraestrutura de servidor desnecessário para o tamanho do piloto (3 a 5 participantes). |

- **Escopo Estritamente Negativo:**
  - Proibição absoluta de bibliotecas comerciais de rastreamento (Firebase Analytics, Mixpanel, AppsFlyer, Amplitude, etc.).
  - Proibição de inclusão de `android.permission.INTERNET` sem autorização expressa em ADR aprovado pelo fundador.

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Análise de impacto de segurança e reputação registrada para subsidiar a deliberação do fundador na Decisão D-2.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer modificação adicionar a permissão `android.permission.INTERNET` ao `AndroidManifest.xml` ou introduzir dependências de analytics no Gradle.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `ADR-017`, `09-ANALYTICS-EXPERIMENTS.md` & `AndroidManifest.xml` | Análise do trade-off de rede vs confiança e recomendação de Zero Network formalizadas |
