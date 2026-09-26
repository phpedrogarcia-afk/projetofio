# FIO-P15 — notas seladas V1 (accessPolicy no schema, isolamento na busca e envelope selado)

**Status:** READY  
**Type:** product/decision  
**Context:** MEDIUM (6 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/06-DATA-MODEL.md` (coluna `accessPolicy` no schema de Entry, invariante 6)
- `docs/proposals/OPEN-DECISIONS-PROPOSALS.md` (Decisão D-1: `HIDDEN` vs `COUNT_ONLY` na busca)
- `docs/04-PRIVACY-AND-THREAT-MODEL.md` (modelo de ameaça de observador local, biometria/passcode)
- `app/mobile/src/main/java/com/projetofio/app/search/LocalSearchService.kt` (filtro `isSealed` e `SealedSearchBehavior`)
- `app/mobile/src/main/java/com/projetofio/app/domain/SearchRepository.kt` (`SealedSearchBehavior.COUNT_ONLY` vs `HIDDEN`)
- `app/mobile/src/main/java/com/projetofio/app/persistence/EntryEntity.kt` (entidade Room atual)

## OPTIONAL

- `app/mobile/src/main/java/com/projetofio/app/crypto/FioCipher.kt` (envelope de criptografia AES-GCM)
- `app/mobile/src/test/java/com/projetofio/app/search/LocalSearchServiceTest.kt` (testes de comportamento selado)

## DO NOT READ FOR THIS TASK

Tokens visuais Sereno, rotinas SAF de importação de arquivo TXT, algoritmos de fusos horários.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P15.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P15 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.search.LocalSearchServiceTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar as especificações de produto, arquitetura de dados e criptografia para a introdução de Notas Seladas (V1), incluindo a resolução da Decisão D-1 na busca local (`HIDDEN` como padrão de privacidade absoluta) e o planejamento da migração aditiva para inclusão da coluna `accessPolicy` no esquema do Room.

## Contract

- Respeitar rigorosamente os invariantes I-03 / I-04 (sem vazamento de texto, metadados ou inferência de conteúdo para terceiros) e I-06 (nunca perder ou alterar palavras).
- **Invariante 6 do Data Model:** *"Sealing changes access authorization, not encryption status or return policy."* Uma nota selada continua sendo criptografada em repouso com AES-256-GCM pelo Android Keystore, mas sua descriptografia e exibição em tela exigem autorização biométrica explícita ou PIN do dispositivo.
- **Resolução da Decisão D-1 (Busca e Proteção de Metadados):**
  - **Recomendação:** `SealedSearchBehavior.HIDDEN` deve ser o padrão operacional na busca comum.
  - **Justificativa Criptográfica:** O modo `COUNT_ONLY` cria um *oráculo de existência*. Se um observador casual digita um termo confidencial e o app informa *"1 nota selada coincide com a busca"*, a existência do segredo naquele contexto é confirmada. Sob `HIDDEN`, o resultado é vazio, preservando segredo perfeito de conteúdo e existência.
  - O modo de inspeção de notas seladas só é ativado se o usuário autenticar biometricamente uma sessão protegida.
- **Evolução do Esquema Room (Planejamento de Migração Aditiva):**
  - Schema 4 já consolidado (com `anchorDate` ISO-8601).
  - Schema 5 (futuro V1): adicionar a coluna `accessPolicy TEXT NOT NULL DEFAULT 'standard'` à tabela `entries`.
  - Migração puramente aditiva: `ALTER TABLE entries ADD COLUMN accessPolicy TEXT NOT NULL DEFAULT 'standard'`.
  - Zero risco de perda de dados históricos; migração 100% verificável via testes automatizados de fixture.
- **Fronteira com Devoluções (Returns):**
  - Se uma nota selada for selecionada para reencontro temporal, a notificação de sistema permanece absolutamente discreta (sem snippet e sem indicação de que é selada).
  - Ao abrir a tela de devolução (`ReturnScreen`), o conteúdo é mantido oculto por um cartão de bloqueio biométrico ("Toque para desbloquear esta memória").

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Decisão D-1 fundamentada tecnicamente para aprovação do fundador.
3. Especificação da migração aditiva de schema registrada.
4. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta sugerir persistir PINs/senhas em texto claro no SQLite ou ignorar o fallback biométrico seguro da plataforma Android (`BiometricPrompt`).

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `06-DATA-MODEL.md`, `OPEN-DECISIONS-PROPOSALS.md` & `LocalSearchService.kt` | Especificação de notas seladas V1 e resolução de D-1 formalizadas |
