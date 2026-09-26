# FIO-P13 — índice vetorial persistente (fronteira criptográfica do embedding e isolamento de falha)

**Status:** READY  
**Type:** code/security  
**Context:** MEDIUM (5 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/06-DATA-MODEL.md` (campos `embeddingCiphertext`, `embeddingModelVersion` e invariante 7)
- `docs/atlas/INVARIANTS.md` (Invariantes I-02, I-03: embeddings são dados derivados confidenciais que exigem criptografia em repouso)
- `docs/atlas/SEARCH-MAP.md` (fronteira de persistência vetorial e independência da busca lexical)
- `app/mobile/src/main/java/com/projetofio/app/crypto/FioCipher.kt` (envelope AES-256-GCM com AAD)
- `app/mobile/src/main/java/com/projetofio/app/persistence/EntryEntity.kt` (entidade Room atual)

## OPTIONAL

- `docs/search/SEARCH-ARCHITECTURE.md` (especificação de índice vetorial local e desacoplamento)

## DO NOT READ FOR THIS TASK

Temas visuais Sereno, componentes de UI Compose, algoritmos de fuso horário do motor de devoluções.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P13.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P13 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.crypto.AesGcmCipherBoundaryTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar as especificações de segurança criptográfica, isolamento de falhas e integridade do ciclo de vida para o índice vetorial persistente (condicionado à aprovação prévia do device gate FIO-P12), garantindo que representações densas derivadas do diário nunca fiquem expostas em texto claro e que sua ausência nunca prejudique as funções vitais do aplicativo.

## Contract

- Respeitar rigorosamente os invariantes I-02 / I-03 (segurança absoluta em repouso), I-05 (local-first) e I-06 (preservação íntegra das palavras do usuário).
- **Fronteira Criptográfica do Vetor:**
  - Embeddings são representações matemáticas densas de pensamentos íntimos. Vetores não normalizados ou invertíveis podem vazar semântica privada se persistidos desprotegidos.
  - Qualquer vetor armazenado deve cruzar a persistência selado em um envelope criptográfico AES-256-GCM (`RecordKind.EMBEDDING`), autenticado com o identificador da nota no AAD (`entry-{id}`).
  - Proibição absoluta de tabelas SQLite virtuais ou arquivos binários auxiliares desprotegidos no armazenamento do app.
- **Invariante 7 do Data Model (Isolamento de Falha):**
  - *"Embedding absence or failure never prevents writing, reading, exporting, or Time returns."*
  - Se a geração do vetor falhar (ex: por falta de memória ou incompatibilidade de NPU), a nota é salva normalmente e indexada de imediato na busca lexical.
  - A busca lexical permanece como fallback garantido e autônomo.
- **Ciclo de Vida e Purga Atômica:**
  - A exclusão permanente de uma nota (`purgeEntry`) apaga seu embedding criptografado atomicamente na mesma transação.
  - Exportações em Markdown ou TXT nunca contêm vetores serializados.
- **Escopo Estritamente Negativo:**
  - NÃO executar migração de schema nem alterar tabelas do Room antes de o fundador aprovar o resultado do gate FIO-P12.

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Requisitos de encriptação AES-256-GCM e regra de isolamento de falha documentados.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta sugerir persistir vetores float em texto plano no banco de dados.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `06-DATA-MODEL.md`, `SEARCH-MAP.md` & `FioCipher.kt` | Fronteira criptográfica e isolamento do índice vetorial persistente formalizados |
