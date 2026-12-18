# NEXT LEVERAGE — Oportunidades de Maior Retorno para o Astra

> **Data:** 2026-12-18  
> **Princípio:** Separar o que elimina dívida/risco real (P0/P1) daquilo que eleva extraordinariamente a experiência sem violar a filosofia calma do Fio.

---

## 1. Alavancagem Concluída Nesta Sessão (2026-12-18)

- **✅ L1 — CONCLUÍDO (`aac2469`):** Todos os 32 testes instrumentados legados foram saneados e os 9 métodos de `EncryptedPersistenceTest` foram destravados (`: Unit`), alcançando **294/294 PASS (0 falhas)** em execução real de `AndroidJUnitRunner` no AVD API 36 (`plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log`).
- **✅ L2 — CONCLUÍDO (`ae4a32f`, ADR-053):** `FioService.export()` agora serializa todas as observações posteriores (`EntryObservation`, Schema 5) de entradas ativas em ordem cronológica estrita em Markdown e Texto Puro, cobrindo-as no checksum SHA-256 com 100% de retrocompatibilidade para `fio-export-v1` e round-trip limpo em `LocalImportParser` (**898/898 unitários verdes**).

---

## 2. Próxima Alavancagem Imediata (Alta Prioridade — Engenharia & Confiabilidade)

### L3 — Cobertura de `ExportCoordinator` + SAF URI e `Settings` Retention Contracts
- **Por quê importa:** Completar os últimos contratos de borda em `ExportCoordinator` (cancelamento SAF, erro parcial de gravação, proteção contra reentrância) e avaliar reconstrução opcional de `EntryObservation` no `LocalImportParser`.

---

## 3. Alavancagem de Produto (Alto Impacto na Experiência Diária)

### L4 — Busca em Observações + Frases Exatas entre Aspas + Tolerância Controlada a 1 Typo
- **Por quê importa:** No Encontrar, memórias antigas frequentemente ganham observações valiosas anos depois; permitir buscar também nas observações (exibindo snippet verbatim da observação) e suportar tolerância opcional a 1 erro de digitação (Damerau-Levenshtein distância 1 em tokens ≥ 5 chars quando a busca exata retornar 0 hits) eleva dramaticamente o recall sem nenhum modelo de IA nem violação de I-01!
- **Restrição:** Manter `LexicalTokenizer.containsQueryTokens` 100% compatível com os contratos existentes e aplicar fallback fuzzy **somente** de forma explícita e determinística, sempre mostrando o texto original verbatim.

### L5 — Backup/Restore Seguro & Hábito Gentil de Exportação (Mitigação de K-01 / D-5)
- **Por quê importa:** `K-01` é o maior risco de disponibilidade do produto (perda do aparelho = perda definitiva do arquivo, pois `allowBackup=false` e chaves Keystore não migram).
- **Como fazer:** Armazenar um único timestamp local `last_exported_at` em `app_settings` (sem conteúdo, sem rede) e exibir na página de Exportação (em Ajustes) um aviso calmo e factual: `"Última cópia salva em <data>"` (ou `"Você ainda não salvou uma cópia fora deste aparelho"`). Zero nagging, zero pop-ups invasivos.

### L6 — Eliminação de Warnings de Deprecação Android 15/16
- Substituir `window.statusBarColor` / `window.navigationBarColor` em `MainActivity.kt:386-387` por `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(...))` e migrar `LocalClipboardManager` em `EntryDetailScreen.kt:69` para `LocalClipboard`.

---

## 4. Gates Humanos / Externos (Não Automatizáveis por IA)

Estes itens dependem do fundador ou de terceiros e nunca devem ser marcados como aprovados por simulação:
1. **Revisão independente de criptografia** (`docs/security/CRYPTO-REVIEW-PACKET.md`).
2. **Validação humana com TalkBack real** em aparelho físico.
3. **Validação em segundo fabricante OEM** (Samsung/Motorola além do Xiaomi Poco já inspecionado).
4. **Decisões de produto D-1..D-5** (`docs/proposals/OPEN-DECISIONS-PROPOSALS.md`) e início do **Piloto** (`pilot/PILOT-PROTOCOL.md`).
5. **Revisão da exceção temporária ADR-050** (`SCREEN_CAPTURE_ALLOWED` em `debug`/`validation`) quando o fundador encerrar a fase de capturas visuais.
