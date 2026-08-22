# FIO-PRODUCT-COMPLETION-01-AUDIT — Auditoria Funcional de Produto

**Data:** 2026-08-22  
**Branch de trabalho:** `antigravity/product-completion-v1`  
**Base:** `feature/fio-temporal-integrity-20260820` (commit `236cd20`)  
**Status da Estética Cósmica:** CONGELADA (preservada byte-a-byte em `design/cosmic/` e nos composables existentes).

---

## 1. Resumo Executivo da Auditoria

O ProjetoFio possui uma base de engenharia extremamente sólida:
- **Testes Unitários:** 152/152 passando (100% verde).
- **Testes Instrumentados:** 32/32 passando (100% verde).
- **Banco de Dados:** Room Schema versão 4 (com migrações limpas 1→2→3→4, suporte a janelas temporais de 7 dias e chaves no Android Keystore).
- **Segurança:** Envelopamento AES-256-GCM + SQLCipher, sem rede, sem analytics, sem rastreadores.

Esta auditoria mapeia as lacunas funcionais entre o estado atual e a visão canônica consolidada do produto.

---

## 2. Matriz de Auditoria Funcional

| Item / Funcionalidade | Classificação | Arquivos Relevantes | Impacto de Dados (Schema) | Impacto de UX | Testes Existentes | Mudança Necessária | Risco |
|---|---|---|---|---|---|---|---|
| **1. Navegação (Home / Arquivo / Ajustes)** | `PARTIAL` | `FioApp.kt`, `HomeScreen.kt`, `ArchiveScreen.kt`, `SearchScreen.kt` | Nenhum | Simplifica a navegação para 3 destinos claros: Home (Escrever/Guardar), Arquivo (Histórico + Busca), Ajustes. | `AccessibilityContractTest`, `ScaffoldLaunchTest` | Consolidar Encontrar dentro de Arquivo; ajustar barra de navegação para 3 abas sem botão "Guardar" oco fora da Home. | Baixo |
| **2. Ações da Nota (Copiar)** | `MISSING` | `EntryDetailScreen.kt`, `FioViewModel.kt` | Nenhum | Permite copiar o texto original da nota para a área de transferência com feedback sutil. | `NoteBasicsContractTest` | Adicionar ação "Copiar" com `ClipboardManager` em `NoteScreen` e feedback temporário. | Baixo |
| **3. Ações da Nota (Favoritar)** | `MISSING` | `Models.kt`, `Entities.kt`, `FioDao.kt`, `RoomFioRepository.kt`, `EntryDetailScreen.kt`, `ArchiveScreen.kt` | Requer coluna `is_favorite: Boolean` no Room (Schema 5). | Usuário marca notas importantes explicitamente ("★"). Filtro de favoritos no Arquivo. | `NoteBasicsContractTest` | Coluna `is_favorite`, métodos no DAO/Repositório, toggle na UI da nota e filtro no Arquivo. | Baixo |
| **4. Ações da Nota (Fixar)** | `MISSING` | `Models.kt`, `Entities.kt`, `FioDao.kt`, `RoomFioRepository.kt`, `EntryDetailScreen.kt`, `ArchiveScreen.kt` | Requer coluna `is_pinned: Boolean` no Room (Schema 5). | Usuário fixa notas para acesso rápido no topo do Arquivo ("📌"), independente de ser favorita. | `NoteBasicsContractTest` | Coluna `is_pinned`, métodos no DAO/Repositório, toggle na UI e ordenação com fixadas no topo do Arquivo. | Baixo |
| **5. Observações da Nota (Camada Separada)** | `MISSING` | `Models.kt`, `Entities.kt`, `FioDao.kt`, `RoomFioRepository.kt`, `EntryDetailScreen.kt` | Requer nova tabela `entry_observations` criptografada (Schema 5). | Permite adicionar pensamentos posteriores sem reescrever o texto original do passado. | `NoteBasicsContractTest` | Entidade `EntryObservationEntity`, DAO methods, formulário discreto e listagem de observações em `NoteScreen`. | Médio/Baixo |
| **6. Lacre Temporal (Restrição Voluntária)** | `MISSING` | `Models.kt`, `Entities.kt`, `FioDao.kt`, `SearchRepository.kt`, `HomeScreen.kt`, `EntryDetailScreen.kt` | Requer coluna `locked_until: Long?` no Room (Schema 5). | Bloqueia a leitura do conteúdo até a data definida ("Abre em [data]"). Busca não vaza texto nem snippet. | `SearchScaleValidationTest`, `RoomSchemaTest` | Coluna `locked_until`, seletor na criação e na nota aberta, trava de exibição e exclusão na busca antes do vencimento. | Médio |
| **7. Notas Temporárias / Efêmeras** | `MISSING` | `Models.kt`, `Entities.kt`, `FioDao.kt`, `RoomFioRepository.kt`, `HomeScreen.kt` | Requer coluna `expires_at: Long?` no Room (Schema 5). | Usuário pode definir validade da nota. Ao expirar, vai para *Excluídos recentemente* (30 dias de retenção). | `AdverseConditionTest`, `EncryptedPersistenceTest` | Coluna `expires_at`, seletor de expiração na criação e rotina de expiração segura para a lixeira. | Baixo |
| **8. Busca Lexical (Encontrar)** | `IMPLEMENTED` | `SearchRepository.kt`, `LocalSearchEngine.kt`, `SearchScreen.kt` | Nenhum | Busca instantânea offline com snippets e termos destacados, sem interpretar. | `SearchScaleValidationTest`, `SearchRepositoryTest` | Mover UI para o topo do Arquivo e respeitar restrição de notas lacradas. | Baixo |
| **9. Calendário / DatePicker** | `IMPLEMENTED` | `HomeScreen.kt`, `CalendarSelectionContractTest.kt` | Nenhum (Schema 4) | Seleção de datas exatas e janelas de 7 dias com DatePicker do Material 3. | `CalendarSelectionContractTest` (100% verde) | Contrato verificado e validado com sucesso. | Baixo |
| **10. Devolver para agora (P19)** | `DECISION_REQUIRED` | `docs/proposals/OPEN-DECISIONS-PROPOSALS.md` | Nenhum (Schema 4) | Comportamento de adiar/devolver retorno. | `TimeReturnEngineTest` | Manter estado canônico ADR-052 (A1 implementado). Decisão D-2 documentada para aprovação humana. | Baixo |
| **11. Cápsula por E-mail** | `SPEC_ONLY` | `FIO-EMAIL-CAPSULE-SPEC.md` | Nenhum | Envio futuro por e-mail com data programada (introduz rede e serviços externos). | N/A | Produzir especificação detalhada de trade-offs de privacidade/local-first sem código de rede. | N/A |
| **12. Mensagem Após Morte** | `SPEC_ONLY` | Documentação de governança | Nenhum | Liberação póstuma de dados. Implicações éticas e de infraestrutura. | N/A | Manter como especificação futura congelada sem implementação de código. | N/A |

---

## 3. Plano de Schema e Migração (Schema 4 → Schema 5)

Para atender simultaneamente a **Favoritar**, **Fixar**, **Lacre Temporal**, **Notas Efêmeras** e **Observações Separadas** com migração única, atômica e aditiva:

```sql
-- MIGRATION_4_5

-- 1. Novos campos aditivos na tabela entries
ALTER TABLE entries ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0;
ALTER TABLE entries ADD COLUMN is_pinned INTEGER NOT NULL DEFAULT 0;
ALTER TABLE entries ADD COLUMN locked_until INTEGER;
ALTER TABLE entries ADD COLUMN expires_at INTEGER;

CREATE INDEX IF NOT EXISTS index_entries_is_favorite ON entries(is_favorite);
CREATE INDEX IF NOT EXISTS index_entries_is_pinned ON entries(is_pinned);
CREATE INDEX IF NOT EXISTS index_entries_locked_until ON entries(locked_until);
CREATE INDEX IF NOT EXISTS index_entries_expires_at ON entries(expires_at);

-- 2. Nova tabela para observações separadas
CREATE TABLE IF NOT EXISTS entry_observations (
    id TEXT NOT NULL PRIMARY KEY,
    entry_id TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    content_envelope BLOB NOT NULL,
    schema_version INTEGER NOT NULL,
    FOREIGN KEY(entry_id) REFERENCES entries(id) ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS index_entry_observations_entry_id ON entry_observations(entry_id);
CREATE INDEX IF NOT EXISTS index_entry_observations_created_at ON entry_observations(created_at);
```

---

## 4. Ordem de Execução por Fases

1. **FASE 1: Baseline e Correções**
   - Confirmar branch limpa e integridade do calendário.
2. **FASE 2: Ações da Nota & Observações**
   - Implementar Copiar, Favoritar e Fixar.
   - Implementar Entidade e UI de Observações pós-registro.
3. **FASE 3: Consolidação do Arquivo & Busca**
   - Integrar Encontrar como mecanismo nativo do Arquivo com filtros (Todas, Favoritas, Fixadas).
   - Atualizar navegação para Home, Arquivo, Ajustes.
4. **FASE 4: Lacre Temporal**
   - Implementar restrição temporal com bloqueio de leitura e proteção na busca antes da data.
5. **FASE 5: Notas Efêmeras**
   - Implementar expiração segura com transição para Excluídos recentemente (sem perda irreversível).
6. **FASE 6: Documentação e Specs Futuras**
   - Criar `FIO-EMAIL-CAPSULE-SPEC.md`, `FIO-PRODUCT-COMPLETION-01-DECISIONS.md`, `FIO-PRODUCT-COMPLETION-01-FINAL.md`.
