# FIO-PRODUCT-STATE: Estado Consolidado do Produto Fio

> **AVISO DE RECONCILIAÇÃO (2026-12-18):** Este arquivo é um **snapshot histórico de agosto/2026**, substituído como fonte viva por [`BUSSOLA.md`](BUSSOLA.md) e [`plans/PROJECT-STATE.md`](plans/PROJECT-STATE.md).  
> **Correção factual:** A linha "Importação Local" abaixo mencionava incorretamente Day One / Google Keep / Diaro / Journey / JSON; a implementação real em `LocalImportParser.kt` suporta exclusivamente Fio TXT, Fio Markdown (`fio-export-v1`) e blocos genéricos `--- FIO ENTRY ---`.

**Data:** 22 de Agosto de 2026  
**Versão do Schema:** 5 (`MIGRATION_4_5`)  
**Branch de Trabalho:** `antigravity/product-dogfood-v1` (base `antigravity/product-completion-v1` @ `90d8bd2`)

---

## 1. Mapa de Recursos e Capacidades

| Área | Recurso | Status | Descrição |
|---|---|---|---|
| **Escrita (Home)** | Escrita Rápida & Calma | Operacional | Campo de texto imediato, sem distrações. |
| **Escrita (Home)** | Validade Efêmera | Operacional | Duração configurável (2 dias, 1 semana, 1 mês); expurga para lixeira ao expirar. Quando recuperada de Excluídos Recentemente, sua expiração é removida e ela passa a ser permanente. |
| **Escrita (Home)** | Lacre Temporal | Operacional | Bloqueia leitura até data futura: chips rápidos (1 sem, 1 mês, 3 meses, 1 ano) **e** "Escolher uma data" via DatePicker nativo com validação de data futura. |
| **Arquivo** | Busca Lexical Integrada | Operacional | Busca no topo com match de termos exatos e contagem segura. |
| **Arquivo** | Filtros & Ordenação | Operacional | Chips rápidos (Todas, Fixadas, Favoritas, Retornadas). Fixadas no topo. |
| **Detalhes da Nota** | Ações Rápidas | Operacional | Copiar texto (Snackbar "Texto copiado"), Favoritar (★), Fixar (📌), Lacrar com data customizada. |
| **Detalhes da Nota** | Observações Posteriores | Operacional | Adicionar anotações ao longo dos anos em camada separada sem alterar o texto original. |
| **Privacidade** | Criptografia em Repouso | Operacional | AES-256-GCM com chave protegida pelo Android Keystore. |
| **Privacidade** | Lixeira & Recuperação | Operacional | Itens excluídos mantidos por 30 dias com opção de recuperar ou expurgar imediatamente. |
| **Portabilidade** | Importação Local | Operacional | Suporte a Day One, Google Keep, Diaro, Journey, JSON genérico. |
| **Portabilidade** | Exportação Local | Operacional | Exportação em formato legível Plaintext (.txt) e Markdown (.md). |
| **Lembranças** | Motor Temporal | Operacional | Sugestões no tempo sem inferência de sentimento e sem profiling. |

---

## 2. Indicadores de Qualidade e Testes

- **Testes Unitários:** 159 / 159 testes passando (100% verde).
- **Testes Instrumentados no Emulador:** 35 / 35 testes passando (100% verde).
- **Total:** 194 testes automatizados validados.
- **Build:** `assembleDebug` verde.
- **Dogfood:** `PASS_FUNCTIONAL_WITH_UX_OPPORTUNITIES` — todos os findings P3 fechados (RESOLVED / DEFERRED_RELEASE_COPY).

