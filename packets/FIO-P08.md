# FIO-P08 — política de crescimento e retenção do histórico de devoluções (centenas de ciclos)

**Status:** READY  
**Type:** research/decision  
**Context:** MEDIUM (5 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/07-RETURNS-ENGINE.md` (especificação canônica de devoluções e caps)
- `research/search/RETURN-HISTORY-AUDIT.md` (auditoria do modelo de reencontros e denormalização)
- `docs/atlas/TIME-MAP.md` (ciclos e limites temporais)
- `app/mobile/src/main/java/com/projetofio/app/domain/TimeReturnEngine.kt` (lógica de `previouslySelected` e elegibilidade)
- `app/mobile/src/main/java/com/projetofio/app/persistence/FioDao.kt` (consultas da tabela `returns`)

## OPTIONAL

- `docs/06-DATA-MODEL.md` (esquema das tabelas `entries` e `returns`)
- `app/mobile/src/test/java/com/projetofio/app/domain/EngineTortureTest.kt` (testes de frequência e histórico)

## DO NOT READ FOR THIS TASK

Criptografia interna AES-GCM, Temas visuais Sereno, Parsers SAF de importação, Protótipo de busca semântica.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P08.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P08 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.domain.EngineTortureTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar a análise técnica e as propostas de política de produto para o crescimento sustentável do histórico de devoluções (`returns`) ao longo de múltiplos anos de uso (centenas de ciclos), resolvendo a exaustão de candidatos (evitando que o Fio entre em silêncio perpétuo) e definindo regras de retenção para tentativas abortadas ou expiradas.

## Contract

- Respeitar rigorosamente os invariantes I-05 (local-first e offline), I-06 (nunca perder palavras) e I-21 a I-32 (motor de devolução determinístico).
- **Invariante de Memória Factual:** O registro de que uma reflexão foi efetivamente reaberta (`OPENED`) **nunca é apagado**, exceto se a própria nota for expurgada permanentemente (`purgeEntry` com FK CASCADE). Esse dado é factual e sustenta `returnCount` e `lastReturnedAt`.
- **Dilema da Exaustão de Candidatos:**
  - No código V0 atual (`TimeReturnEngine.kt:81`): `val previouslySelected = history.mapTo(mutableSetOf()) { it.entryId }`.
  - Qualquer nota que já participou de um ciclo de devolução (mesmo que há 3 anos) é permanentemente excluída de novas seleções.
  - Para um diário com volume finito (ex: 150 notas), após 150 devoluções o aplicativo entra em **silêncio permanente**, tornando o motor inoperante.
- **Proposta Estruturada para o Fundador:**

| Abordagem | Regra de Elegibilidade | Retenção da Tabela `returns` | Impacto de Produto |
|---|---|---|---|
| **A (V0 Piloto)** | `id !in previouslySelected` vitalício | Manter 100% dos registros | Fio silencia para sempre após cada nota voltar 1 vez. |
| **B (Cool-down 180d - Recomendada)** | `id !in previouslySelected` nos últimos 180 dias; priorizar notas que nunca voltaram (`returnCount == 0`) | Manter todos os `OPENED`; podar `EXPIRED`/`CANCELLED` após 90 dias | O Fio continua vivo por décadas; notas antigas podem reaparecer anos depois. |
| **C (Reset por Época)** | Reset manual pelo usuário em Ajustes ("Reiniciar ciclo de lembranças") | Manter histórico, mas resetar flag de exclusão | Devolve o controle explicitamente ao usuário sem automação. |

- **Escopo estritamente negativo:** NÃO alterar o algoritmo de seleção no código sem deliberação formal do fundador; NÃO introduzir contadores de repetição invasivos.

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Proposta clara com comparativo de impacto pronta para apreciação do fundador.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta sugerir apagar registros `OPENED` do usuário ou alterar regras do schema sem aprovação expressa.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `RETURN-HISTORY-AUDIT.md` & `TimeReturnEngine.kt` | Análise de exaustão de candidatos e proposta de política de crescimento formalizadas |
