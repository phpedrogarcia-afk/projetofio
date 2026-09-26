# FIO-P14 — On This Day determinístico (opcional, query por data, sem overlap com motor de devoluções)

**Status:** READY  
**Type:** product/research  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/TIME-MAP.md` (regras temporais, proibição de aniversários automáticos / spam de resurfacing)
- `docs/07-RETURNS-ENGINE.md` (motor de devolução autônomo e isolamento de consultas)
- `research/ux-observatory/UX-IDEA-INBOX.md` (proposta I1: atalho calmo de navegação no Arquivo)
- `app/mobile/src/main/java/com/projetofio/app/domain/TimeReturnEngine.kt` (invariantes do motor e caps)

## OPTIONAL

- `app/mobile/src/main/java/com/projetofio/app/ui/archive/ArchiveScreen.kt` (visualização e filtros de notas no Arquivo)
- `docs/atlas/BUILD-ADAPT-MATRIX.md` (avaliação de esforço: "BUILD simples query por data")

## DO NOT READ FOR THIS TASK

Pesquisa semântica/vetorial com EmbeddingGemma, tokens visuais Sereno, criptografia em hardware Keystore.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P14.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P14 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.domain.TimeReturnEngineTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar as fronteiras arquiteturais e de produto para uma eventual funcionalidade determinística de exploração histórica ("Neste mesmo dia" / On This Day), garantindo que ela seja estritamente acionada sob demanda pelo usuário, sem notificações push, sem pressão de engajamento e com zero contaminação sobre o motor autônomo de devoluções.

## Contract

- Respeitar rigorosamente os invariantes I-08 (sem streaks, metas, badges ou pressão de engajamento), I-14 (busca e devoluções desacopladas) e I-21 a I-32 (motor de devoluções com janelas calmas e limites rígidos).
- **Diferenciação Filosófica Vital (Fio vs Outros Apps):**
  - Em aplicativos como Day One, Google Fotos ou Apple Journal, "On This Day" é um mecanismo de notificação ativa ("Veja o que você escreveu há 1 ano!"), gerando gatilhos emocionais intrusivos e quebrando a serenidade do usuário.
  - No Fio, **a agência é invertida**: o reencontro autônomo encontra o usuário segundo tempo e ressonância, enquanto consultas ativas de data pertencem à soberania de busca do usuário.
- **Fronteira Arquitetural Estrita (Se o Fundador Aprovar):**
  - **Zero Notificações Push:** "Neste mesmo dia" jamais gera notificações do sistema operacional.
  - **Isolamento do Motor de Devoluções:**
    - A exploração por data é uma consulta local direta de leitura no banco SQLite/Room (`strftime('%m-%d', anchorDate) = strftime('%m-%d', :targetDate)`).
    - Essa leitura **nunca** grava registros na tabela `returns`.
    - Essa leitura **nunca** altera `previouslySelected`, `returnCount` ou `lastReturnedAt`.
  - **Localização na Interface:** Se aprovado, viverá unicamente como um filtro ou atalho passivo no Arquivo ("Ver notas escritas neste mesmo dia em anos anteriores").

## Acceptance

1. Context pack formalizado e registrado em `packets/INDEX.md`.
2. Fronteira de isolamento com o motor de devoluções documentada formalmente.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta sugerir disparar notificações de aniversário ou mesclar a lógica de busca por data com as decisões do `TimeReturnEngine`.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `TIME-MAP.md`, `UX-IDEA-INBOX.md` & `TimeReturnEngine.kt` | Fronteiras de isolamento e especificação de "On This Day" sob demanda formalizadas |
