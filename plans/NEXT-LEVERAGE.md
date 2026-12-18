# NEXT LEVERAGE — Oportunidades de Maior Retorno para o Astra

> **Data:** 2026-12-18  
> **Princípio:** Separar o que elimina dívida/risco real (P0/P1) daquilo que eleva extraordinariamente a experiência sem violar a filosofia calma do Fio.

---

## 1. Alavancagem Concluída Nesta Sessão (2026-12-18)

- **✅ L1 — CONCLUÍDO (`aac2469`):** Todos os 32 testes instrumentados legados foram saneados e os 9 métodos de `EncryptedPersistenceTest` foram destravados (`: Unit`), alcançando **294/294 PASS (0 falhas)** em execução real de `AndroidJUnitRunner` no AVD API 36 (`plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log`).
- **✅ L2 — CONCLUÍDO (`ae4a32f`, ADR-053):** `FioService.export()` serializa todas as observações posteriores (`EntryObservation`, Schema 5) de entradas ativas em ordem cronológica estrita em Markdown e Texto Puro, cobrindo-as no checksum SHA-256 com 100% de retrocompatibilidade para `fio-export-v1` e round-trip limpo em `LocalImportParser`.
- **✅ L3 — CONCLUÍDO (`2a437b7`):** Guarda `AtomicBoolean` anti-reentrância em `ExportCoordinator` (sempre liberado no `finally`), flush explícito em `AndroidDocumentWriter` e testes de borda SAF (reentrância concorrente, `SecurityException` em URI revogado, `IOException` em flush parcial).
- **✅ L4 — CONCLUÍDO (`ce721e5`):** Busca em observações posteriores ativas (via query SQL `INNER JOIN ... WHERE e.deleted_at IS NULL`, respeitando `sealedCount` e zero vazamento de notas lacradas/excluídas), frases exatas contíguas entre aspas (`"café da manhã"`) e fallback determinístico Damerau-Levenshtein distância ≤ 1 (somente quando busca exata retorna 0 hits, sem aspas e tokens ≥ 5 chars; verbatim I-01 preservado e 10k `< 800ms`).
- **✅ L5 — CONCLUÍDO (`05fa315`):** `LastExportStore` local-first (apenas `Long` epoch-millis em `ExportOutcome.SUCCESS`, zero conteúdo/URI/rede) + indicador factual calmo na página "Exportar uma cópia" (mitigação de K-01 / D-5). Baseline atual: **907/907 testes unitários (71 classes)** + **294/294 instrumentados API 36**.

---

## 2. Próxima Alavancagem Técnica Opcional (Higiene & Evolução)

### L6 — Eliminação de Warnings de Deprecação Android 15/16
- Substituir `window.statusBarColor` / `window.navigationBarColor` em `MainActivity.kt` por `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(...))` e migrar `LocalClipboardManager` em `EntryDetailScreen.kt` para `LocalClipboard`.

### L7 — Reconstrução Opcional de `EntryObservation` no `LocalImportParser`
- Hoje o export `ADR-053` preserva todas as observações posteriores verbatim e o `LocalImportParser` reimporta a entrada principal intacta sem contaminação; como melhoria futura, o parser pode opcionalmente extrair e restaurar os blocos `### Observações posteriores` / `--- Observações posteriores ---` em novas linhas `entry_observations` durante o commit de importação.

---

## 3. Gates Humanos / Externos (Não Automatizáveis por IA)

Estes itens dependem do fundador ou de terceiros e nunca devem ser marcados como aprovados por simulação:
1. **Revisão independente de criptografia** (`docs/security/CRYPTO-REVIEW-PACKET.md`).
2. **Validação humana com TalkBack real** em aparelho físico.
3. **Validação em segundo fabricante OEM** (Samsung/Motorola além do Xiaomi Poco já inspecionado).
4. **Decisões de produto D-1..D-5** (`docs/proposals/OPEN-DECISIONS-PROPOSALS.md`) e início do **Piloto** (`pilot/PILOT-PROTOCOL.md`).
5. **Revisão da exceção temporária ADR-050** (`SCREEN_CAPTURE_ALLOWED` em `debug`/`validation`) quando o fundador encerrar a fase de capturas visuais.
