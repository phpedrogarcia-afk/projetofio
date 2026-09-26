# FIO-P12 — device gate de busca semântica (EmbeddingGemma 300M, medição de ΔRSS e aplicação do kill criterion)

**Status:** READY  
**Type:** device/research  
**Context:** MEDIUM (5 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/SEARCH-MAP.md` (arquitetura da busca, kill criteria e Option A scan-on-demand)
- `research/search/FIO-SEARCH-BENCHMARK.md` (benchmark PT-BR, MRR, Recall@10 e limites)
- `docs/proposals/OPEN-DECISIONS-PROPOSALS.md` (Decisões D-3 e D-4)
- `app/mobile/src/main/java/com/projetofio/app/search/SemanticSearchPrototype.kt` (protótipo removível e interface `EmbeddingProvider`)
- `docs/atlas/RISK-MAP.md` (Risco K-13: estouro de RAM e modelo em aparelhos de entrada)

## OPTIONAL

- `research/search/RESEARCH-LOG.md` (dados de referência LiteRT no Samsung S25 Ultra)
- `docs/atlas/KNOWLEDGE-GAPS.md` (Gap G-06: ΔRSS real do app com LiteRT)

## DO NOT READ FOR THIS TASK

Criptografia interna do Room, tokens visuais Sereno, rotinas SAF de exportação de notas.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P12.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P12 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.search.HybridSearchServiceTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar o protocolo de teste para o device gate de busca semântica em aparelho físico equipado com NPU (LiteRT / `embeddinggemma-300m_seq512_mixed-precision.tflite`), medindo a latência real e o acréscimo de memória do processo do Fio (ΔRSS) para aplicar os quatro critérios de eliminação (*kill criteria*) que determinarão se a semântica embarca no produto ou se o Fio permanece permanentemente 100% lexical puro.

## Contract

- Respeitar rigorosamente os invariantes I-01 / I-05 (local-first e offline), I-03 / I-04 (segurança, privacidade e zero vazamento de texto ou vetores para fora do aparelho) e I-14 (busca desacoplada das devoluções).
- **Régua Quantitativa dos Quatro Kill Criteria Inegociáveis:**

| Dimensão | Métrica Alvo | Condição de Kill Switch (Rejeição Imediata) |
|---|---|---|
| **1. Memória (ΔRSS do App)** | ΔRSS ≤ +200 MB | Se o carregamento do runtime LiteRT + modelo na NPU/GPU inflar a memória do processo do Fio em mais de 200 MB (Risco K-13). |
| **2. Latência de Inferência** | p95 ≤ 500 ms (NPU) | Se a consulta a frio ou a quente demorar mais de 500 ms para codificar a query na NPU. |
| **3. Ganho Qualitativo** | Recall@10 ≥ +10pp **OU** MRR ≥ +0,08 | Se o modelo não superar a busca lexical pura por essa margem mínima no benchmark em português brasileiro. |
| **4. Tempo de Indexação** | ≤ 15 segundos para 10.000 notas | Se a geração local de embeddings degradar a usabilidade ou drenar a bateria excessivamente. |

- **Regra de Decisão do Kill Switch:**
  - Se o teste em hardware falhar em **qualquer um** dos quatro critérios, a busca semântica é formalmente **rejeitada/descartada**.
  - O Fio permanecerá com sua busca puramente lexical (que já opera com latência p95 < 1ms, zero bytes extras de disco e 100% de estabilidade offline).
  - Rejeitar a complexidade desnecessária é um resultado de engenharia plenamente válido e alinhado aos princípios do projeto.
- **Stop Conditions e Condições Prévias:**
  - Requer aceitação expressa da licença Hugging Face para o EmbeddingGemma pelo fundador.
  - Proibição de inclusão de dependências ou pesos de 300MB no APK padrão de produção.

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Protocolo de teste em aparelho com NPU e critérios de eliminação estabelecidos.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer tentativa de integrar ML tentar enviar textos do usuário para APIs de inferência em nuvem.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `SEARCH-MAP.md`, `FIO-SEARCH-BENCHMARK.md` & `SemanticSearchPrototype.kt` | Protocolo de medição em NPU e matriz dos quatro kill criteria formalizados |
