# PROJECT-STATE — snapshot vivo (2026-12-18)

> **Entrada rápida para IAs:** [`BUSSOLA.md`](../BUSSOLA.md) · **Handoff Astra:** [`ASTRA-HANDOFF.md`](../ASTRA-HANDOFF.md) · **Gates G01–G15:** [`QUALITY-GATES.md`](QUALITY-GATES.md)

Documento de estado vivo do ProjetoFio. O código vence quando divergir da documentação; resultados históricos não substituem uma validação reproduzida no ambiente atual.

## Estado geral

| Dimensão | Estado atual | Evidência |
|---|---|---|
| Especificação | Fio v0.1 canônico; Android é o cliente inicial | `docs/01-PRODUCT.md`, ADR-033 |
| Plataforma | Android nativo, Kotlin, Compose, Room e KSP; minSdk 26; ID `com.projetofio.app` | `app/mobile/build.gradle.kts` |
| Persistência | Room schema 5; envelopes criptografados AES-256-GCM; colunas aditivas de janela temporal (Schema 4), status e observações criptografadas (Schema 5); cascatas SQLite ON DELETE CASCADE/SET NULL | `FioDatabase.kt`, `Entities.kt`, `Models.kt`, schemas Room 1-5, `FioDatabaseMigrationV5CascadingIntegrityContractTest.kt` |
| Criptografia | AES-256-GCM apoiado pelo Android Keystore; revisão independente ainda aberta | `AesGcmContentCipher.kt`, `CRYPTO-REVIEW-PACKET.md`, `AndroidKeystorePersistenceTest` (verde no AVD API 36) |
| Guardar | Editor imediato, draft criptografado com flush em `onPause` (`NonCancellable`), recebimento Android `ACTION_SEND` (`text/plain`, merge não destrutivo), política temporal de retorno e transação Entry+clearDraft | `FioService.kt`, `SharedTextIngress.kt`, `FioViewModel.kt`, `MainActivity.kt`, `HomeScreen.kt` |
| Reencontrar | Engine temporal V0 com cooldown de 7d, priorização de janela solicitada de 7 dias, consentimento, cap, quiet hours e notificação discreta | `TimeReturnEngine.kt`, `TimeReturnsService.kt`, `ReturnEligibilityWindowAndCooldownContractTest.kt` |
| Encontrar | Busca lexical local scan-on-demand (passe único de normalização, `Clock` injetado); query somente em memória; folding PT-BR; composição `ArchiveFilter` + busca e aviso factual de notas seladas (`sealedCount`) no Arquivo | `LocalSearchService.kt`, `ArchiveScreen.kt`, `FioDatabaseFtsAndExactSearchMatchingContractTest.kt`, `SharedTextIngressAndSearchAccuracyTest.kt` |
| Semântica | Protótipo híbrido removível, não conectado à aplicação e sem modelo ML embarcado | `SemanticSearchPrototype.kt`, ADR-040/041 |
| Search × Returns | Sistemas separados; Search não seleciona nem comanda Returns | `FioApplication.kt`, `SearchRepository.kt`, `TimeReturnsService.kt`, `LocalSearchResultRankingAndQueryIsolationContractTest.kt` |
| UI | 4 abas em `HorizontalPager` (Início/Arquivo/Você/Ajustes); Ajustes por intenção humana; Temas Sereno (padrão, contraste WCAG AAA na barra de status corrigido em `579d636`) e Céu Noturno consolidados | `ui/FioApp.kt`, `ui/{home,search,archive,entry,returns,settings}/`, `ui/theme/Theme.kt`, ADR-048/049/051 |
| Importação/exportação | Import local Fio TXT / Fio Markdown (`fio-export-v1`) / blocos genéricos com deduplicação SHA-256, salvaguarda de notas editadas e rollback 30d; export Markdown/Texto + observações posteriores verbatim (`ADR-053`) + SHA-256 | `LocalImportParser.kt`, `FioService.kt`, `ExportRoundTripTest.kt`, `ImportRollbackBatchIntegrityAndDuplicateContractTest.kt`, `VaultExportBoundaryContractTest.kt` |
| Rede/conta/sync | Ausentes; aplicativo permanece local-first | Manifest, dependências e wiring do aplicativo |
| Analytics | Analytics remoto ausente e estado efetivo desabilitado | `RoomFioRepository.kt`, dependências |
| Testes unitários | **898/898 testes verdes**, 0 falhas, 0 erros e 0 ignorados em **69 classes** | `app/mobile/build/reports/tests/testDebugUnitTest/index.html`; `plans/HARDENING-CADENCE-REPORT.md` |
| Testes instrumentados | **294/294 aprovados (0 falhas)** em execução real via `AndroidJUnitRunner` no AVD API 36 (30 classes, incluindo `EncryptedPersistenceTest` 9/9) | `plans/evidence/FIO-ASCENSION-001/instrumented-api36-run.log` |
| Lint estático | **0 erros** (`lintDebug`, 30 avisos informacionais) | `app/mobile/build/reports/lint-results-debug.html` |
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
| FIO-ASCENSION-001 | Recuperação `.git`, build Gradle 9.5.0, flush de draft em `onPause`, `ACTION_SEND` `text/plain`, busca+filtros+`sealedCount` no Arquivo, fix contraste barra de status Sereno, saneamento 294/294 instrumentados API 36, export de observações ADR-053, Bússola + Astra Handoff e publicação no GitHub | Concluída (`91e400f`, `7f0c224`, `579d636`, `2eb573c`, `aac2469`, `ae4a32f`) |
| FIO-P04 | Simulação de process death e sobrevivência de rascunho (draft) — mitigação do risco K-10 | Concluída |
| CalendarSelectionContractTest | Hardening do seletor de dia DatePicker (32/32 testes instrumentados aptos) | Concluída |
| FIO-PQ-04 | Roteiro de revisão de PRs legados #1 e #3 | Concluída |
| FIO-P01..P16 | 100% de cobertura de context packs executáveis da árvore técnica | Concluída |


## Git e transferência

- Branch atual e publicada no GitHub (Ascension): `origin/antigravity/fio-ascension-v1` (baseada em `origin/antigravity/sereno-deep-refinement-v1` @ `8cf406f`).
- `main` permanece snapshot antigo e não é fonte do estado integrado atual.
- Repositório `.git` em `C:\Users\phped\Projetos\ProjetoFio\ProjetoFio` reparado em 2026-12-18 (antes apontava para worktree removido do Codex).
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
- Build L3 + execução ao vivo em AVD API 36 (`FioForja_API36_APK`) certificados em 2026-12-18 (`FIO-ASCENSION-001` + L1 + L2/ADR-053):
  - Debug APK: `17.168.302 bytes` · SHA-256 `4B25CDC15B3C1FED39276B0F084D1EB17E607DDE3267E89502D302B5C0F7CF40`
  - Release APK (unsigned): `12.650.841 bytes` · SHA-256 `C0E62268684AC46C4989D877C8C93706CD25CD4EAAFE707955CFA038348B734B`
  - AndroidTest APK: `1.579.417 bytes` · SHA-256 `9C2F275ED8FD92FD47BFCC7244F43F19979548A0B09408F7CC59E59F0132D096`
  - Evidências visuais + log instrumentado (294/294 PASS): `plans/evidence/FIO-ASCENSION-001/`

## Próximo trabalho autorizado

Seguir [`BUSSOLA.md`](../BUSSOLA.md), [`ASTRA-HANDOFF.md`](../ASTRA-HANDOFF.md) e [`plans/NEXT-LEVERAGE.md`](NEXT-LEVERAGE.md) (alinhado com `packets/EXECUTION-QUEUE.md`). L1 (294/294 instrumentados verdes) e L2 (`EntryObservation` no export via ADR-053) concluídos; próximas prioridades de engenharia: L3 (`ExportCoordinator` SAF edge-cases), L4 (busca em observações + tolerância controlada a 1 typo) e L5 (`last_exported_at` calmo para mitigar K-01/D-5).

## Regras que permanecem

Não adicionar gamificação, feed/social, publicidade, IA interpretativa, profiling, histórico de queries, rede de conteúdo privado ou comando semântico sobre Returns. Não declarar gates humanos aprovados sem evidência e não integrar em `main` sem decisão explícita.
