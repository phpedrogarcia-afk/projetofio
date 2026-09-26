# FIO-PQ-04 — revisão de PRs históricos (#1 e #3) para merge-ready

**Status:** READY  
**Type:** doc/review  
**Context:** SMALL (3 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `plans/DOCUMENTATION-DRIFT-AND-PR-CLEANUP.md` (diagnóstico histórico de PRs e drifts)
- `docs/atlas/SOURCE-OF-TRUTH.md` (hierarquia canônica de autoridade)
- `docs/atlas/DECISION-INDEX.md` (ledger de ADRs)
- `packets/INDEX.md`

## OPTIONAL

- `plans/PROJECT-STATE.md` (seção Git e transferência)
- `docs/01-PRODUCT.md`

## DO NOT READ FOR THIS TASK

Criptografia interna, algoritmos de devolução temporal (Returns), ativos vetoriais do Tema Sereno e migrações do Room.

## FILES EXPECTED TO CHANGE

- `packets/FIO-PQ-04.md` (este context pack)
- `packets/INDEX.md` (promoção de FIO-PQ-04 para READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Fornecer ao fundador uma análise estruturada e recomendações acionáveis para a resolução e prontidão de merge (*merge-readiness*) dos PRs legados no GitHub (PR #1 `codex/v0-time-only-checkpoint` e PR #3 `feature/design-ux-v1`), harmonizando o histórico do repositório remoto com a branch de consolidação atual sem perda de rastreabilidade.

## Contract

- Respeitar a regra de soberania: **nenhum PR remoto é fechado, mesclado ou alterado via GitHub sem autorização direta e explícita do fundador**.
- **Diagnóstico do PR #1 (`codex/v0-time-only-checkpoint` - DRAFT):**
  - Contém o baseline de engenharia original das missões M1–M4 (100 arquivos).
  - Como a linhagem foi integrada e preservada linearmente nas branches subsequentes de pesquisa e na atual `antigravity/sereno-deep-refinement-v1`, o PR #1 funciona como checkpoint de segurança e arquivo histórico.
  - *Recomendação:* Manter como DRAFT ou fechar como superseded apenas quando o fundador decidir unificar a branch principal (`main`).
- **Diagnóstico do PR #3 (`feature/design-ux-v1` - OPEN):**
  - Criado originalmente como "design reorganization package (docs/design)", absorveu posteriormente 50 arquivos com a implementação do tema Verde-Sálvia anterior.
  - Encontra-se desatualizado tanto na descrição quanto no código em relação ao Tema Sereno canônico consolidado na branch atual.
  - *Recomendação:* Atualizar a descrição no GitHub para clarificar seu papel na evolução do design ou fechá-lo com referência explícita ao commit `79f3c62` (*Tema Sereno definitivo*).
- **Escopo estritamente negativo:** NÃO reescrever histórico público de git; NÃO realizar force-push em branches compartilhadas; NÃO fechar issues sem validação do operador.

## Roteiro de Decisão para o Fundador

| Item | Estado Atual | Ação Proposta para o Fundador |
|---|---|---|
| **PR #1** | DRAFT no GitHub (100 arquivos M1–M4) | Manter aberto como checkpoint histórico até o merge unificado na `main`. |
| **PR #3** | OPEN no GitHub (Design v1 Verde-Sálvia) | Fechar com nota de agradecimento e link para o Tema Sereno, ou atualizar descrição. |
| **Issue #2** | Aberta ("Reorganização UX v1") | Vincular ao histórico do PR #3 e fechar assim que o PR for resolvido. |

## Acceptance

1. Context pack formalizado e alinhado com o Atlas e `DOCUMENTATION-DRIFT-AND-PR-CLEANUP.md`.
2. Proposta e roteiro estruturados prontos para apreciação pelo fundador.
3. Suíte de testes unitários permanece 100% verde (166 testes).
4. `packets/INDEX.md` atualizado com o status de `FIO-PQ-04`.

## Risks and stop conditions

- **Parar imediatamente** se houver tentativa de alterar PRs remotos no GitHub sem comando explícito do usuário humano.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `DOCUMENTATION-DRIFT-AND-PR-CLEANUP.md` & `packets/INDEX.md` | Roteiro de merge-readiness dos PRs #1 e #3 formalizado para decisão do fundador |
