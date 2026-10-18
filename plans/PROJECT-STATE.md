# PROJECT-STATE — snapshot vivo (2026-10-18)

Documento de estado vivo do ProjetoFio. O código vence quando divergir da documentação; resultados históricos não substituem uma validação reproduzida no ambiente atual.

## Estado geral

| Dimensão | Estado atual | Evidência |
|---|---|---|
| Especificação | Fio v0.1 canônico; Android é o cliente inicial | `docs/01-PRODUCT.md`, ADR-033 |
| Plataforma | Android nativo, Kotlin, Compose, Room e KSP; minSdk 26; ID `com.projetofio.app` | `app/mobile/build.gradle.kts` |
| Persistência | Room schema 5; envelopes criptografados AES-256-GCM; colunas aditivas de janela temporal (Schema 4), status e observações criptografadas (Schema 5); cascatas SQLite ON DELETE CASCADE/SET NULL | `FioDatabase.kt`, `Entities.kt`, `Models.kt`, schemas Room 1-5, `FioDatabaseMigrationV5CascadingIntegrityContractTest.kt` |
| Criptografia | AES-256-GCM apoiado pelo Android Keystore; revisão independente ainda aberta | `AesGcmContentCipher.kt`, `CRYPTO-REVIEW-PACKET.md` |
| Guardar | Editor, draft criptografado, política temporal de retorno (Someday, InPeriod, OnDate, Never) e transação Entry+clearDraft | `FioService.kt`, `RoomFioRepository.kt`, `HomeScreen.kt` |
| Reencontrar | Engine temporal V0 com cooldown de 7d, priorização de janela solicitada de 7 dias, consentimento, cap, quiet hours e notificação discreta | `TimeReturnEngine.kt`, `TimeReturnsService.kt`, `ReturnEligibilityWindowAndCooldownContractTest.kt` |
| Encontrar | Busca lexical local scan-on-demand conectada à produção; query somente em memória; folding de diacríticos PT-BR; apagados excluídos | `LocalSearchService.kt`, `FioApplication.kt`, `FioDao.kt`, `FioDatabaseFtsAndExactSearchMatchingContractTest.kt` |
| Semântica | Protótipo híbrido removível, não conectado à aplicação e sem modelo ML embarcado | `SemanticSearchPrototype.kt`, ADR-040/041 |
| Search × Returns | Sistemas separados; Search não seleciona nem comanda Returns | `FioApplication.kt`, `SearchRepository.kt`, `TimeReturnsService.kt`, `LocalSearchResultRankingAndQueryIsolationContractTest.kt` |
| UI | Guardar/Encontrar/Arquivo; superfícies Compose separadas por pasta; Ajustes usa visão geral e páginas focadas em linguagem humana; Tema Sereno e Tema Cósmico consolidados | `ui/FioApp.kt`, `ui/{home,search,archive,entry,returns,settings}/`, `ui/theme/`, ADR-048/049 |
| Importação/exportação | Import local Markdown/Texto com deduplicação SHA-256, salvaguarda de notas editadas e rollback 30d; export Markdown/Texto + SHA-256 | `ImportRollbackBatchIntegrityAndDuplicateContractTest.kt`, `VaultExportBoundaryContractTest.kt` |
| Rede/conta/sync | Ausentes; aplicativo permanece local-first | Manifest, dependências e wiring do aplicativo |
| Analytics | Analytics remoto ausente e estado efetivo desabilitado | `RoomFioRepository.kt`, dependências |
| Testes unitários | 887 testes verdes, 0 falhas, 0 erros e 0 ignorados em 68 classes de teste | relatórios XML de `testDebugUnitTest`; inventário em `plans/HARDENING-CADENCE-REPORT.md` |
| Testes instrumentados | 32/32 testes instrumentados aptos em 30 classes | execução `AndroidJUnitRunner` / `assembleDebugAndroidTest` |
| Pilot | Material preparado; piloto não iniciado | `pilot/` |

## Missões herdadas

| Missão | Resultado | Estado |
|---|---|---|
| M1 | Hardening e failure hunting | Concluída |
| M2 | Product Red Team, preparação de piloto e handoff | Concluída; gates humanos permanecem abertos |
| M3 | Refinamento de UX e interação | Concluída |
| M4 | Busca lexical, arquitetura semântica removível e histórico factual de reencontros | Concluída |
| M5 | FIO Master Atlas, mapas, invariantes, riscos e fila de packets | Concluída |
| FIO-P19 | Integridade das escolhas temporais (A1: janela de 7 dias + schema 4) | Concluída (ADR-052) |
| FIO-P06 | Validação de escala da busca lexical (1k/10k entradas) | Concluída |
| FIO-P07 | Hardening de importação (OOM / magic signatures / limits) | Concluída |
| FIO-PQ-03 | Propostas de decisões D-1 a D-5 estruturadas | Concluída |
| FIO-SERENO-SYSTEM-01 | Especificação e asset pack vetorial do Tema Sereno | Concluída |
| FIO-SERENO-DEEP-REFINEMENT-01 | Refinamento profundo do Tema Sereno (papel marfim, latão/ouro oxidado, instrumentos vetoriais) | Concluída |
| FIO-SERENO-CADENCE-HARDENING | Cadência contínua de prontidão e testes de contrato (887 testes unitários em 68 classes) | Concluída (Iterações 1 a 265) |
| FIO-ROOM-V5-INTEGRITY | Integridade referencial Room v5 (SQLite ON DELETE CASCADE/SET NULL, migrações 1..5) | Concluída (`FioDatabaseMigrationV5CascadingIntegrityContractTest.kt`) |
| FIO-SEARCH-FTS-RANKING | FTS folding diacríticos PT-BR, token relative order, query engine isolation | Concluída (`FioDatabaseFtsAndExactSearchMatchingContractTest.kt`) |
| FIO-TRASH-PURGE-30D | Contagem regressiva 30d, expurgo irreversível, perenização em restauração | Concluída (`RecentlyDeletedCountdownAndHardDeleteContractTest.kt`) |
| FIO-IMPORT-ROLLBACK-DEDUP | Deduplicação por hash SHA-256, salvaguarda de notas editadas, retenção 30d | Concluída (`ImportRollbackBatchIntegrityAndDuplicateContractTest.kt`) |
| FIO-ARCHIVE-IMMUTABILITY | Imutabilidade cronológica do instante de gênese, ordenação composta e paginação estável | Concluída (`ArchiveFilterPaginationAndImmutabilityContractTest.kt`) |
| FIO-RETURNS-COOLDOWN-CAP | Cooldown 7d, imunidade a cancelamento, tiers de maturação (7d/14d/30d), janela prioritária | Concluída (`ReturnEligibilityWindowAndCooldownContractTest.kt`) |
| FIO-P04 | Simulação de process death e sobrevivência de rascunho (draft) — mitigação do risco K-10 | Concluída |
| CalendarSelectionContractTest | Hardening do seletor de dia DatePicker (32/32 testes instrumentados aptos) | Concluída |
| FIO-PQ-04 | Roteiro de revisão de PRs legados #1 e #3 | Concluída |
| FIO-P01..P16 | 100% de cobertura de context packs executáveis da árvore técnica | Concluída |


## Git e transferência

- Branch atual: `antigravity/sereno-deep-refinement-v1`.
- Branch de transferência confirmada: `research/manus-fio-master-atlas-20260819`.
- HEAD recebido do Atlas: `771074e069eed457aba1c9cda42e9c697f6d66d7`.
- `main` permanece snapshot antigo e não é fonte do estado integrado atual.
- A worktree anterior `codex/v0-time-only-checkpoint` contém alterações locais e deve permanecer preservada até integração deliberada.
- Estados de PR descritos pelos relatórios do Atlas são históricos até consulta explícita ao GitHub.

## Drifts e riscos conhecidos

1. O protótipo híbrido calcula candidatos exclusivamente vetoriais, mas a montagem atual dos resultados descarta candidatos sem hit lexical; ele não comprova recall semântico exclusivo no comportamento presente.
2. Algumas assinaturas PGP de artefatos não puderam ser recuperadas; o metadata mantém hashes SHA-256 e registra explicitamente essas exceções para revisão futura.
3. A interface interna do pacote principal no Poco após o gate biométrico ainda depende da autenticação do usuário; a mesma interface foi validada integralmente no AVD isolado.
4. Evidência histórica de PR, teste ou aparelho não deve ser promovida a estado atual sem nova verificação.
5. P0 de integridade resolvido por FIO-P19 (A1) e ADR-052: escolhas temporais persistidas no Schema 4 e honradas pelo motor com janela de oportunidade de 7 dias.


## Gates abertos

- TalkBack em aparelho físico.
- Segundo fabricante/modelo Android.
- PrivacyCover em aparelho.
- Revisão independente de criptografia.
- Consentimento e execução do piloto.
- Decisões de produto listadas em `docs/atlas/DECISION-INDEX.md`, com FIO-P19 em prioridade P0.

## Instalação atual

- `com.projetofio.app` 0.1.0-dev atualizado com preservação de dados no Xiaomi M2103K19PG/API 33 em 2026-08-20.
- APK debug da navegação FIO-P17: SHA-256 `FD35B1398DF8151A8DC0EF86D6A539346ED2E189EDA2D0A5089EFFA72DEC334A`.
- Abertura confirmada até o gate biométrico, sem crash fatal observado.
- A inspeção interna completa foi executada no AVD `Fio_API26` (Android 8/API 26): 28 testes instrumentados; navegação, funções básicas e páginas de Ajustes confirmadas pela hierarquia real.
- A inspeção no Poco não contorna a impressão digital/PIN e permanece pendente da autenticação do usuário.
- O build debug temporário de ADR-050 foi instalado no Poco com preservação de
  dados em 2026-08-20; versão `0.1.0-dev`, MainActivity em primeiro plano e
  captura validada sem reter a imagem. SHA-256 instalado:
  `2EB546FDB42E14B2165BF48A7A5FA4B0E081C6D96464E5D708F29B87E4DFEFC5`.
- Build debug de consolidação do Tema Sereno e Acessibilidade TalkBack montado em 2026-09-24:
  SHA-256 `8DB26A6D94E3D90B104274F42A751597990E3D40F1BDD501CD4D4772E36A4FD4`.
- Build release e validação L3 (testDebugUnitTest, assembleDebug, assembleRelease, lintDebug) certificados em 2026-09-26:
  Release SHA-256 `25B0C4E973DD42E5EAA473A6BE42B1C6024A18BB97A6109B1C2AC68A98D8D1CF` (12.568.825 bytes; 0 erros de lint).

## Próximo trabalho autorizado

Seguir `packets/EXECUTION-QUEUE.md`. O FIO-P18 fechou os gates de engenharia; a
observação de compreensão pelo fundador continua externa. O FIO-P19 é NOW e
aguarda escolha explícita, sem autorizar schema 4 por si só. Depois dele, retomar
FIO-PQ-03. Nenhuma feature deve ser escolhida fora da fila.

## Regras que permanecem

Não adicionar gamificação, feed/social, publicidade, IA interpretativa, profiling, histórico de queries, rede de conteúdo privado ou comando semântico sobre Returns. Não declarar gates humanos aprovados sem evidência e não integrar em `main` sem decisão explícita.
