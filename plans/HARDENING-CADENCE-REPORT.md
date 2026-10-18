# Relatório Canônico de Hardening e Inventário da Suíte de Testes (ProjetoFio)

> **Data do Snapshot:** 2026-10-18  
> **Branch Canônica Atual:** `antigravity/sereno-deep-refinement-v1`  
> **Suíte Unitária Atual:** **887 testes aprovados** (0 falhas, 0 erros, 0 ignorados) em **68 classes de teste**  
> **Suíte Instrumentada:** **32/32 testes aptos** em **30 classes de teste** (`assembleDebugAndroidTest` 100% verde)  
> **Público-Alvo:** OpenAI Codex, Claude, Cursor, Antigravity, engenheiros humanos e futuros agentes autônomos.

---

## 1. Visão Geral e Propósito deste Documento

Este documento serve como **registro canônico de engenharia** permanente no repositório para assegurar que qualquer inteligência artificial (Codex, Claude, etc.) ou desenvolvedor que trabalhe no ProjetoFio compreenda exatamente o estado atual do sistema, as garantias formais já comprovadas por testes de contrato e as regras invioláveis de arquitetura e privacidade.

O ProjetoFio é um aplicativo Android privado, local-first e offline-first para escrita autobiográfica íntima e posterior reencontro no tempo com as próprias palavras do usuário. O Fio **seleciona no tempo; jamais interpreta, resume, julga ou gera significado**.

---

## 2. Invariantes Críticos e Regras Invioláveis

Qualquer agente trabalhando no ProjetoFio **DEVE** obedecer rigorosamente às seguintes diretrizes:

1. **Preservação das Palavras Exatas (Invariante I-01):**
   - Nunca reescrever, resumir, diagnosticar, rotular, qualificar ou gerar significado sobre as palavras do usuário.
   - O conteúdo textual das notas (`content`) e das observações (`content`) é sagrado e mantido verbatim.
2. **Separação Estrita entre Busca e Devoluções (Invariante I-15):**
   - Buscas (`Encontrar` / `Search`) e Devoluções no Tempo (`Returns`) são subsistemas totalmente isolados.
   - Queries de busca nunca influenciam, selecionam ou comandam Devoluções. Devoluções nunca leem termos ou queries de busca.
3. **Quarentena Absoluta de Plaintext (Invariantes I-08, I-19):**
   - Texto em claro, termos de busca, embeddings e observações **NUNCA** entram em logs, analytics, payloads de rede ou persistência não criptografada.
   - A permissão `android.permission.INTERNET` é terminantemente ausente no `AndroidManifest.xml`.
   - `allowBackup="false"` e `usesCleartextTraffic="false"`.
4. **Controles Explícitos Superam Algoritmos:**
   - Pausa, nunca devolver (`ReturnMode.NEVER`), lacre temporal (`lockedUntil`), descarte na lixeira com janela de 30 dias (`deletedAt`, `purgeAfter`) e exclusão definitiva sempre superam qualquer rotina em segundo plano.
5. **Zero Gamificação e Pressão de Engajamento:**
   - Sem ofensivas (streaks), metas, selos, feeds, ranking de popularidade, notificações abusivas ou inteligência artificial companheira.
6. **Integridade de Git e Estágio Explícito:**
   - Nunca utilizar `git add .` ou `git add -A`. Apenas stage explícito de caminhos autorizados.
   - Nunca fazer commit ou merge direto na branch `main`.

---

## 3. Estado Atual dos Subsistemas

| Subsistema | Estado Atual | Evidência de Engenharia |
|---|---|---|
| **Persistência (Room)** | Room Schema 5; envelopes criptografados AES-256-GCM com AAD; chaves estrangeiras com `PRAGMA foreign_keys = ON`; cascatas `ON DELETE CASCADE` em observações e devoluções; `ON DELETE SET NULL` em itens de lotes de importação. | `FioDatabase.kt`, `Entities.kt`, `FioDatabaseMigrationV5CascadingIntegrityContractTest.kt` |
| **Criptografia** | AES-256-GCM apoiado pelo Android Keystore; AAD vinculada ao ID do registro; envelopes imutáveis. | `AesGcmContentCipher.kt`, `AesGcmContentCipherTest.kt` |
| **Busca Lexical (Encontrar)** | Busca scan-on-demand em memória; tokenizer com folding de diacríticos PT-BR (NFD), pontuação e maiúsculas; ordenação estrita de tokens; isolamento de query (não persistida); quarentena de notas descartadas. | `LocalSearchService.kt`, `LexicalTokenizer.kt`, `FioDatabaseFtsAndExactSearchMatchingContractTest.kt`, `LocalSearchResultRankingAndQueryIsolationContractTest.kt` |
| **Devoluções no Tempo (Returns)** | Motor temporal determinístico V0 (ADR-041); cooldown estrito de 7 dias (`FREQUENCY_CAP`) com imunidade para cancelamentos; tiers de maturação de bootstrap (7d / 14d / 30d); prioridade absoluta de janela solicitada explícita (FIO-P19 A1); cálculo de janelas fora de horários de silêncio (`quietHours`). | `TimeReturnEngine.kt`, `TimeReturnsService.kt`, `ReturnEligibilityWindowAndCooldownContractTest.kt`, `QuietHoursWrappingAndDstEdgeCaseContractTest.kt` |
| **Arquivo (Archive)** | Acesso ao histórico cronológico completo (ADR-004); ordenação composta determinística (`isPinned DESC, originalCreatedAt DESC, id DESC`) imune a algoritmos; imutabilidade temporal do instante de gênese (`originalCreatedAt`); filtros `ALL`, `PINNED`, `FAVORITES`, `RETURNED`; proteção de lacre temporal em cards. | `ArchiveScreen.kt`, `ArchiveFilterPaginationAndImmutabilityContractTest.kt`, `ArchiveSemanticsContractTest.kt` |
| **Lixeira e Expurgo** | Retenção padrão de 30 dias em soft-delete (`purgeAfter = deletedAt + 30 dias`); contagem regressiva factual; expurgo permanente via SQLite; recuperação perene com perenização (`expiresAt = null`). | `FioDao.kt`, `RecentlyDeletedCountdownAndHardDeleteContractTest.kt`, `RoomRetentionAndPurgeContractTest.kt` |
| **Importação / Exportação** | Hash SHA-256 determinístico (`ImportFingerprint`); deduplicação contra ativas, lixeira e intra-lote; salvaguarda de notas editadas pelo usuário (`EDITED_EXCLUDED`); rollback seguro com retenção de 30 dias; export com checksum SHA-256. | `ImportService.kt`, `ExportCoordinator.kt`, `ImportRollbackBatchIntegrityAndDuplicateContractTest.kt`, `VaultExportBoundaryContractTest.kt` |
| **Segurança & App Lock** | Modos `OFF`, `APP_SWITCH_ONLY`, `TIMEOUT_15M`, `IMMEDIATE`; autenticação biométrica via AndroidX BiometricPrompt; fail-closed grace period; barreira de cobertura `PrivacyCover` para preview de multitarefas. | `AppLockPolicy.kt`, `AppLockBiometricAndGracePeriodContractTest.kt`, `PrivacyScreens.kt` |
| **Design & Identidade Visual** | Tema Sereno consolidado (*Mesmo Corpo. Outra Matéria*: papel creme marfim, latão/ouro oxidado, 9 instrumentos vetoriais com traço 1.5dp) + Tema Cósmico disponível para alternância; acessibilidade TalkBack com semântica completa. | `ui/theme/sereno/`, `ui/theme/cosmic/`, `Color.kt`, `FioThemeTokenTest.kt` |

---

## 4. Inventário Completo de Testes Unitários (887 Testes em 68 Classes)

Abaixo está o inventário de todas as 68 classes de teste unitário ativas e aprovadas em `app/mobile/src/test/java/com/projetofio/app/`:

### 4.1. Persistência & Banco de Dados (Room v5 & Migrações)
1. `FioDatabaseMigrationV5CascadingIntegrityContractTest.kt`: Teste de contrato da cadeia sequencial de migrações 1 a 5, cascatas SQLite (`ON DELETE CASCADE` / `ON DELETE SET NULL`), integridade de chaves estrangeiras com `PRAGMA foreign_keys = ON`, rejeição de órfãos e imunidade a soft-delete.
2. `Migration2To3Test.kt`: Validação byte a byte da migração de esquema v2 para v3.
3. `Migration3To4Test.kt`: Validação da migração de esquema v3 para v4 (janelas temporais aditivas).
4. `Migration4To5Test.kt`: Validação da migração v4 para v5 (observações criptografadas e integridade relacional).
5. `RoomCascadeDeletionTest.kt`: Validação de deleção em cascata e constraints relacionais.
6. `RoomRetentionAndPurgeContractTest.kt`: Validação de expurgo de notas após expiração da retenção.
7. `PerformanceTest.kt`: Sanidade de performance das operações do DAO em memória.

### 4.2. Busca Lexical & FTS (Encontrar)
8. `FioDatabaseFtsAndExactSearchMatchingContractTest.kt`: Teste de contrato de matching FTS, folding completo de diacríticos PT-BR (ex: `coração` -> `coracao`), ordem estrita de tokens, pontuação e limites de ciclo de vida.
9. `LocalSearchResultRankingAndQueryIsolationContractTest.kt`: Teste de contrato de isolamento de query em memória, contagem factual de "Já voltou" (apenas `OPENED`), limites de resultados (1..200) e ausência de profiling.
10. `LexicalTokenizerTest.kt`: Testes do tokenizador lexical (NFD, pontuação, sufixos/prefixos).
11. `LocalSearchServiceTest.kt`: Testes de serviço de busca local, filtros e exclusão de notas na lixeira.
12. `HybridSearchServiceTest.kt`: Testes do protótipo híbrido RRF e invariantes de isolamento.
13. `SearchScaleValidationTest.kt`: Validação de latência e consumo em escalas de 1.000 a 10.000 entradas.
14. `SearchSemanticsTest.kt`: Semântica Compose, TalkBack e acessibilidade na tela de busca.

### 4.3. Motor de Devoluções no Tempo (Returns)
15. `ReturnEligibilityWindowAndCooldownContractTest.kt`: Teste de contrato do cooldown de 7 dias, imunidade de cancelamentos, tiers de maturação de bootstrap (7d/14d/30d), exclusão de notas lacradas/expiradas e janela solicitada prioritária.
16. `QuietHoursWrappingAndDstEdgeCaseContractTest.kt`: Teste de contrato de horários silenciosos com cruzamento de meia-noite, transições de horário de verão (DST), anos bissextos e reconciliação superseding.
17. `CapsuleOnboardingAndFirstReturnContractTest.kt`: Teste de contrato da primeira cápsula onboarding, maturação de 30 dias para nota única e scaling do acervo.
18. `TimeReturnEngineTest.kt`: Testes de regras de elegibilidade, janelas temporais e categorização de baldes de idade.
19. `TimeReturnsServiceTest.kt`: Testes de reconciliação de estado, consentimento, pausa e cancelamento de devoluções.
20. `EngineTortureTest.kt`: Testes de tortura temporal com fusos extremos, transições de relógio e limites anômalos.
21. `HypothesisCheckTest.kt`: Verificação de hipóteses estatísticas e comportamentais do motor.
22. `AndroidReturnNotificationsTest.kt`: Formatação e canal de notificações discretas de devolução.
23. `ReturnPolicySemanticsTest.kt`: Semântica e acessibilidade dos controles de política de retorno.
24. `ReturnSemanticsTest.kt`: Acessibilidade e tags de teste na superfície de exibição de devoluções.

### 4.4. Escrita, Ciclo de Vida & Lixeira
25. `RecentlyDeletedCountdownAndHardDeleteContractTest.kt`: Teste de contrato da contagem regressiva de 30 dias na lixeira, expurgo físico irrecuperável e perenização em restauração (`expiresAt = null`).
26. `TemporalLockAndEphemeralNoteContractTest.kt`: Teste de contrato de lacres temporais (1 mês a 10 anos), prevenção de paradoxo (`expiresAt > lockedUntil`), barreiras de leitura e expurgo de notas efêmeras.
27. `DraftSurvivesFailedInsertTest.kt`: Teste de resiliência e sobrevivência atômica de rascunhos em caso de falha de persistência.
28. `FioServiceTest.kt`: Testes de ciclo de vida de criação, edição, soft-delete e purge de notas.
29. `DataTortureTest.kt`: Testes de resiliência a corrupção e anomalias de dados de entrada.
30. `RecentlyDeletedCountdownTest.kt`: Cálculos de tempo restante para expurgo na interface da lixeira.
31. `TemporalLockAndEphemeralValidationTest.kt`: Validações de entrada para configuração de lacres e prazos de expiração.

### 4.5. Observações em Notas (Pensamentos Posteriores)
32. `EntryObservationTimelineOrderingContractTest.kt`: Teste de contrato de validação de modelo de observações, ordenação cronológica ascendente estrita e garantia de não mutilação do texto original.
33. `NoteObservationsAndSemanticsTest.kt`: Semântica Compose e interação na timeline de observações de uma nota.
34. `ObservationTimelineSemanticsTest.kt`: Acessibilidade e leitor de tela para observações.

### 4.6. Arquivo (Archive)
35. `ArchiveFilterPaginationAndImmutabilityContractTest.kt`: Teste de contrato de imutabilidade do timestamp original (`originalCreatedAt`), ordenação composta (`isPinned DESC, originalCreatedAt DESC, id DESC`), coerência de filtros (`ALL`, `PINNED`, `FAVORITES`, `RETURNED`), paginação e privacidade de lacres.
36. `ArchiveFilteringAndSortingTest.kt`: Testes de ordenação e filtros da interface do Arquivo.
37. `ArchiveSemanticsContractTest.kt`: Teste de contrato de tags de teste, chips de filtro e acessibilidade TalkBack no Arquivo.

### 4.7. Importação & Exportação
38. `ImportRollbackBatchIntegrityAndDuplicateContractTest.kt`: Teste de contrato de deduplicação por hash SHA-256, detecção de duplicatas na pré-visualização, salvaguarda de notas editadas pelo usuário e rollback com retenção de 30 dias.
39. `VaultExportBoundaryContractTest.kt`: Teste de contrato de exportação em Markdown e texto puro, tipos MIME, isolamento de lixeira e checksum de integridade SHA-256.
40. `ImportServiceTest.kt`: Testes de orquestração de importação, pré-visualização e conciliação.
41. `LocalImportParserTest.kt`: Testes do analisador de documentos Markdown, texto e delimitadores canônicos Fio.
42. `ExportCoordinatorTest.kt`: Testes de coordenação de destinos e fluxos de exportação.
43. `ExportRoundTripTest.kt`: Testes de integridade round-trip (exportar -> analisar -> verificar identidade).
44. `DocumentIOSafetyTest.kt`: Testes de segurança em operações de I/O de arquivos.
45. `StorageFailureTest.kt`: Testes de tolerância a falhas na Storage Access Framework (SAF).
46. `ImportExportSettingsSemanticsTest.kt`: Semântica e acessibilidade das telas de importação e exportação.

### 4.8. Segurança, Criptografia & App Lock
47. `AppLockBiometricAndGracePeriodContractTest.kt`: Teste de contrato de modos de bloqueio (`OFF`, `APP_SWITCH_ONLY`, `TIMEOUT_15M`, `IMMEDIATE`), grace period fail-closed, prompts biométricos e cobertura `PrivacyCover`.
48. `AesGcmContentCipherTest.kt`: Testes do envelope AES-256-GCM, AAD binding e decodificação segura.
49. `AppLockPolicyTest.kt`: Testes de política e lógica de decisão de bloqueio do app.
50. `PrivacyScreensAndAppLockTest.kt`: Testes de apresentação e proteções visuais da tela de bloqueio.

### 4.9. Interface do Usuário (UI), Temas & Acessibilidade
51. `ProfileMetricsAndInitialsContractTest.kt`: Teste de contrato de extração segura de iniciais Unicode (grapheme clusters, emojis, acentos), métricas factuais do perfil e semântica acessível.
52. `UserProfileStoreTest.kt`: Testes de persistência e recuperação do perfil do usuário em arquivo XML privado.
53. `UserProfileTest.kt`: Testes de lógica de modelo de perfil.
54. `ProfileAndUniverseMetricsTest.kt`: Testes das métricas astronômicas/analógicas de tempo e palavras.
55. `FioThemeTokenTest.kt`: Testes de congelamento dos tokens de cores e tipografia canônica do Tema Sereno.
56. `FioVisualThemeSystemBarsTest.kt`: Testes de comportamento das barras de sistema sob alternância de temas.
57. `AppearanceThemeStoreTest.kt`: Testes de seleção e persistência da preferência de tema (Sereno / Cósmico).
58. `DatePickerZoneTest.kt`: Testes do seletor de data respeitando fusos horários locais.
59. `DialogSemanticsAndTouchTargetTest.kt`: Testes de dimensões mínimas de toque (48dp) e semântica de diálogos.
60. `NavigationSemanticsTest.kt`: Testes de navegação e acessibilidade das superfícies principais.
61. `MotionReducedTest.kt`: Testes de respeito à preferência do sistema operacional para redução de movimento.
62. `FirstCapsuleOnboardingTest.kt`: Testes de fluxo e estados do diálogo de primeira cápsula.
63. `FioViewModelDraftTest.kt`: Testes do ciclo de vida e reatividade de rascunhos no ViewModel.
64. `FioViewModelEntryActionsTest.kt`: Testes de ações sobre entradas no ViewModel (favorito, fixação, lacre, exclusão).
65. `FioViewModelImportTest.kt`: Testes de reatividade do fluxo de importação no ViewModel.
66. `FioViewModelSearchTest.kt`: Testes de emissão de estado de busca no ViewModel.
67. `ProductCompletionFeaturesTest.kt`: Testes de completude das ações explícitas de produto.
68. `ProjectContractTest.kt`: Teste de contrato global e integridade de invariantes do repositório.

---

## 5. Como Executar as Validações (Guia Rápido para Agentes e Desenvolvedores)

Para reproduzir os testes em qualquer ambiente com o JDK configurado:

```powershell
# 1. Navegar até o diretório do projeto Android
cd c:\Users\phped\Documents\ProjetoFio\app

# 2. Executar a suíte completa de testes unitários (887 testes)
.\gradlew.bat testDebugUnitTest

# 3. Compilar a suíte de testes instrumentados (32 testes aptos)
.\gradlew.bat assembleDebugAndroidTest

# 4. Compilar o APK de desenvolvimento executável
.\gradlew.bat assembleDebug

# 5. Executar inspeção estática completa de lint (0 erros)
.\gradlew.bat :mobile:lintDebug
```

---

## 6. Histórico das Últimas Grandes Iterações Consolidadas

| Iteração | Commit | Arquivo Principal | Foco do Contrato | Testes Totais |
|---|---|---|---|---|
| **259** | `e6dc4f9` | `RecentlyDeletedCountdownAndHardDeleteContractTest.kt` | Contagem regressiva de 30 dias na lixeira, expurgo irreversível e perenização na recuperação (`expiresAt = null`). | 857 |
| **260** | `139d8ac` | `FioDatabaseFtsAndExactSearchMatchingContractTest.kt` | Folding PT-BR em busca FTS, ordem relativa estrita de tokens e isolamento de estados do ciclo de vida. | 862 |
| **261** | `9c5c112` | `LocalSearchResultRankingAndQueryIsolationContractTest.kt` | "Já voltou" factual contando apenas `OPENED`, isolamento estrito de queries contra Returns, bounds de resultados (1..200). | 867 |
| **262** | `0472945` | `FioDatabaseMigrationV5CascadingIntegrityContractTest.kt` | Cadeia sequencial de migrações 1..5, integridade referencial SQLite com cascatas `ON DELETE CASCADE` e `ON DELETE SET NULL`, e rejeição de órfãos. | 872 |
| **263** | `735c877` | `ImportRollbackBatchIntegrityAndDuplicateContractTest.kt` | Deduplicação por SHA-256, detecção de duplicatas na pré-visualização, salvaguarda de notas editadas (`EDITED_EXCLUDED`) e retenção de 30 dias na reversão. | 877 |
| **264** | `158e0f0` | `ArchiveFilterPaginationAndImmutabilityContractTest.kt` | Imutabilidade cronológica do instante de gênese (`originalCreatedAt`), ordenação composta determinística (`isPinned DESC, originalCreatedAt DESC, id DESC`), filtros e paginação estável. | 882 |
| **265** | `1ddba50` | `ReturnEligibilityWindowAndCooldownContractTest.kt` | Limite de frequência de 7 dias com imunidade a cancelamentos, tiers de maturação de bootstrap (7d/14d/30d), exclusão de notas inelegíveis e prioridade de janela solicitada. | 887 |

---

## 7. Próximos Passos Recomendados para Trabalhos Futuros

Ao retomar o desenvolvimento com Codex ou outro agente, a fila canônica deve priorizar:

1. **Coordenação SAF de Exportação (ADR-046):**
   - Criação de testes de contrato adicionais para a Storage Access Framework na coordenação de URIs de arquivo único vs arquivo compactado ZIP.
2. **Autosave Atômico de Rascunho (ADR-012):**
   - Validação da persistência de rascunho em slot único (`singleton_slot = 1`) sob cenários concorrentes de salvamento rápido.
3. **Execução de Gates de Dispositivo Físico:**
   - Validação humana do leitor de tela TalkBack em dispositivo físico.
   - Validação em um segundo fabricante Android (além do Xiaomi Poco já verificado).
   - Revisão independente de criptografia para `AesGcmContentCipher.kt`.
