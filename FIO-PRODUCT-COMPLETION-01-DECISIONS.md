# FIO-PRODUCT-COMPLETION-01-DECISIONS: Registro de Decisões Funcionais

**Missão:** `FIO-PRODUCT-COMPLETION-01`  
**Data:** 22 de Agosto de 2026  
**Branch:** `antigravity/product-completion-v1`  
**Status:** CONCLUÍDO E VALIDADO POR TESTES (188/188 VERDES)

---

## 1. Contexto e Motivação

Antes de retomar qualquer evolução cosmética ou refinamento de temas visuais (noite cósmica/sereno), era imperativo consolidar a base funcional do Fio, fechar pendências reais de produto e alinhar as capacidades do sistema aos princípios canônicos.

---

## 2. Decisões Arquiteturais e de Produto

### Decisão 1: Schema 5 e Migração Room Linear (`MIGRATION_4_5`)
- Adicionadas as colunas à tabela `entries`:
  - `is_favorite INTEGER NOT NULL DEFAULT 0`
  - `is_pinned INTEGER NOT NULL DEFAULT 0`
  - `locked_until INTEGER NULL`
  - `expires_at INTEGER NULL`
- Criada a nova tabela independente `entry_observations`:
  - `id TEXT PRIMARY KEY NOT NULL`
  - `entry_id TEXT NOT NULL`
  - `created_at INTEGER NOT NULL`
  - `content_blob BLOB NOT NULL` (armazenamento criptografado sob `RecordKind.OBSERVATION`)
  - `iv BLOB NOT NULL`
  - `key_alias TEXT NOT NULL`
  - `schema_version INTEGER NOT NULL DEFAULT 1`
  - Chave estrangeira com deleção em cascata (`CASCADE`) ligada a `entries.id`.

### Decisão 2: Distinção Absoluta entre Entrada Selada vs Lacrada
- **Selada (`is_sealed = 1`):** Proteção de acesso / autenticação biométrica ou PIN.
- **Lacrada (`locked_until > now`):** Restrição temporal voluntária. Nem o próprio usuário pode ler a entrada antes da data estipulada.
- **Garantias na Interface e Busca:**
  - Telas exibem o card de proteção "🔒 Lembrança lacrada · Abre em [data]".
  - A busca local (`LocalSearchService`) exclui automaticamente notas lacradas de resultados de texto para prevenir vazamento de trechos confidenciais antes do prazo.

### Decisão 3: Observações em Camada Separada
- O texto autobiográfico original da entrada **nunca é sobrescrito ou reescrito** pelas observações posteriores.
- Observações adicionadas no futuro são mantidas em registros separados e renderizadas abaixo do texto original com data e hora explícitas.

### Decisão 4: Navegação Central em 3 Destinos
- **Início (Home):** Superfície limpa de escrita imediata ("O que está passando pela sua cabeça hoje?"). Guardar é a ação direta.
- **Arquivo:** Ponto central de memória contendo campo de busca lexical no topo, chips de filtro rápido ("Todas", "📌 Fixadas", "★ Favoritas", "Retornadas") e ordenação com notas fixadas no topo.
- **Ajustes:** Gestão completa de privacidade, lembranças que voltam, importação, exportação e lixeira de excluídos recentemente.
