# TEST-MAP — referência de cobertura e lacunas

**Status:** REFERENCE. O router operacional atual é `docs/TEST-LEVELS.md`.
Inventário vivo consolidado em **2026-10-18** (`antigravity/sereno-deep-refinement-v1`).
Relatório de auditoria detalhado e especificações de contrato: `plans/HARDENING-CADENCE-REPORT.md`.

## 1. Mapa por sistema (887 testes unitários em 68 classes)

```text
Crypto & Segurança (AES-256-GCM, Keystore, App Lock)
 ├── AesGcmContentCipherTest                     round-trip, AAD binding, envelope format
 ├── AppLockBiometricAndGracePeriodContractTest  modos de bloqueio, grace period fail-closed, PrivacyCover
 ├── AppLockPolicyTest                           política e timeouts de bloqueio do app
 ├── PrivacyScreensAndAppLockTest                apresentação e proteções da tela de bloqueio
 ├── AndroidKeystorePersistenceTest              (instrumentado)
 ├── EncryptedPersistenceTest                    (instrumentado)
 └── PrivacySurfacesTest                         (instrumentado — PrivacyCover)

Returns / Tempo (motor, bootstrap, cooldown, quiet hours)
 ├── ReturnEligibilityWindowAndCooldownContractTest  cooldown 7d, imunidade cancelamento, bootstrap 7/14/30d, requested window
 ├── QuietHoursWrappingAndDstEdgeCaseContractTest    horários silenciosos com cruzamento meia-noite, DST, bissexto
 ├── CapsuleOnboardingAndFirstReturnContractTest     primeira cápsula onboarding, maturação de 30 dias
 ├── TimeReturnEngineTest                            elegibilidade, buckets, bootstrap básico
 ├── TimeReturnsServiceTest                          reconcile, pause, consent, cancelamento
 ├── EngineTortureTest                               fusos extremos, DST, wrap meia-noite, edge cases
 ├── AndroidReturnNotificationsTest                  notificações discretas locais
 ├── ReturnPolicySemanticsTest                       semântica de política de retorno
 ├── ReturnSemanticsTest                             acessibilidade e tags da superfície de devoluções
 ├── HypothesisCheckTest                             verificação de hipóteses estatísticas do motor
 ├── AdverseConditionTest                            (instrumentado)
 ├── ReturnScreenContractTest                        (instrumentado)
 └── M2AndroidContractTest                           gate CI do milestone (instrumentado)

Guarda, Ciclo de Vida & Lixeira
 ├── RecentlyDeletedCountdownAndHardDeleteContractTest  contagem 30d, expurgo irrecuperável, perenidade restauração
 ├── TemporalLockAndEphemeralNoteContractTest           lacre temporal, paradox prevention, expurgo efêmero
 ├── RecentlyDeletedCountdownTest                       cálculo de expurgo na lixeira
 ├── TemporalLockAndEphemeralValidationTest             validação de lacres e prazos
 ├── FioServiceTest                                     ciclo de criação, edição, soft-delete e purge
 ├── DraftSurvivesFailedInsertTest                      sobrevivência atômica de rascunhos (K-10)
 ├── StorageFailureTest                                 resiliência a falhas de armazenamento
 ├── DataTortureTest                                    corrupção e anomalias de entrada
 ├── ProductCompletionFeaturesTest                      ações explícitas e completude de produto
 ├── TemporalLockAndCopyTest                            (instrumentado)
 └── TemporalLockDialogContractTest                     (instrumentado)

Observações em Notas (Pensamentos Posteriores)
 ├── EntryObservationTimelineOrderingContractTest   validação de modelo, ordem cronológica ascendente estrita, não-mutilação
 ├── NoteObservationsAndSemanticsTest               semântica Compose e interação na timeline
 ├── ObservationTimelineSemanticsTest               acessibilidade para leitor de tela
 └── NoteScreenContractTest                         (instrumentado)

Importação / Exportação
 ├── ImportRollbackBatchIntegrityAndDuplicateContractTest  deduplicação SHA-256, pré-visualização, salvaguarda de editadas, rollback 30d
 ├── VaultExportBoundaryContractTest                       export Markdown/Texto, tipos MIME, isolamento de lixeira, checksum SHA-256
 ├── ImportServiceTest                                     preview, commit, rollback e reconcile
 ├── LocalImportParserTest                                 parsing Markdown, texto e delimitadores canônicos Fio
 ├── ExportCoordinatorTest                                 destinos, coordenação e fluxos
 ├── ExportRoundTripTest                                   round-trip exportação/leitura/verificação
 ├── DocumentIOSafetyTest                                  segurança de I/O
 ├── ImportExportSettingsSemanticsTest                     acessibilidade das telas de import/export
 ├── SafLaunchTest                                         (instrumentado)
 └── M3RepositoryContractTest                              (instrumentado)

Search / Encontrar
 ├── FioDatabaseFtsAndExactSearchMatchingContractTest      FTS diacritics folding PT-BR, token relative order, isolamento de ciclo de vida
 ├── LocalSearchResultRankingAndQueryIsolationContractTest query isolation de Returns, "Já voltou" factual (OPENED), bounds 1..200
 ├── LexicalTokenizerTest                                  NFD/diacríticos, pontuação, prefixo
 ├── LocalSearchServiceTest                                busca local scan-on-demand em memória, exclusão de apagados
 ├── HybridSearchServiceTest                               RRF, filtros herdados no braço vetorial, invariantes
 ├── SearchScaleValidationTest                             latência sob escala 1k/10k notas
 ├── SearchSemanticsTest                                   semântica e acessibilidade da tela de busca
 └── SearchScreenContractTest                              (instrumentado)

Arquivo / Archive
 ├── ArchiveFilterPaginationAndImmutabilityContractTest    imutabilidade do instante de gênese, ordenação composta, filtros e paginação
 ├── ArchiveFilteringAndSortingTest                        filtros e ordenação do Arquivo
 ├── ArchiveSemanticsContractTest                          chips de filtro, tags de teste e TalkBack
 └── ArchiveScreenContractTest                             (instrumentado)

UI / UX, Temas & Acessibilidade
 ├── ProfileMetricsAndInitialsContractTest                 iniciais Unicode seguras, métricas factuais, acessibilidade
 ├── UserProfileStoreTest                                  persistência em arquivo XML privado
 ├── UserProfileTest                                       modelo de perfil
 ├── ProfileAndUniverseMetricsTest                         métricas astronômicas/analógicas
 ├── FioThemeTokenTest                                     tokens canônicos do Tema Sereno congelados
 ├── FioVisualThemeSystemBarsTest                          barras de sistema sob alternância de temas
 ├── AppearanceThemeStoreTest                              persistência da preferência de tema (Sereno / Cósmico)
 ├── DatePickerZoneTest                                    seletor de data respeitando fusos
 ├── DialogSemanticsAndTouchTargetTest                     alvos de toque mínimos de 48dp e semântica de diálogos
 ├── NavigationSemanticsTest                               acessibilidade da navegação
 ├── MotionReducedTest                                     respeito à preferência de redução de movimento do sistema
 ├── FirstCapsuleOnboardingTest                            fluxo e estados da primeira cápsula
 ├── FioViewModelDraftTest                                 reatividade do rascunho
 ├── FioViewModelEntryActionsTest                          ações sobre notas (favorito, fixado, lacre)
 ├── FioViewModelImportTest                                reatividade do fluxo de importação
 ├── FioViewModelSearchTest                                reatividade de busca
 ├── AccessibilityContractTest                             (instrumentado)
 ├── HomeScreenContractTest                                (instrumentado)
 ├── NavigationContractTest                                (instrumentado)
 ├── NoteBasicsContractTest                                (instrumentado)
 ├── OnboardingDialogContractTest                          (instrumentado)
 ├── ProfileScreenContractTest                             (instrumentado)
 ├── ScaffoldLaunchTest                                    (instrumentado)
 ├── SerenoComponentsContractTest                          (instrumentado)
 ├── SettingsDialogsContractTest                           (instrumentado)
 └── UniverseViewContractTest                              (instrumentado)

Persistência & Migrações Room v5
 ├── FioDatabaseMigrationV5CascadingIntegrityContractTest  cadeia sequencial 1..5, ON DELETE CASCADE/SET NULL, rejeição de órfãos
 ├── Migration2To3Test                                     byte a byte, integridade de dados
 ├── Migration3To4Test                                     janelas temporais aditivas
 ├── Migration4To5Test                                     observações criptografadas e integridade relacional
 ├── RoomCascadeDeletionTest                               deleção em cascata
 ├── RoomRetentionAndPurgeContractTest                     expurgo e retenção
 ├── PerformanceTest                                       unit perf sanity
 └── RoomSchemaTest                                        (instrumentado)

Contrato Global
 └── ProjectContractTest                                   invariantes cross-cutting e regras de AGENTS.md
```

## 2. Lacunas honestas (não escondidas)

| Lacuna | Por quê | Risco | Packet |
|---|---|---|---|
| **Instrumentados em CI/sandbox** (32 testes) | sem AVD/emulador ativo no sandbox | R1/R2 — crypto e surfaces sem evidência de device real contínua | `FIO-Pxx` (device gate humano) |
| Lexical em escala (~1k+ entries) | validado formalmente (latência <1ms até 10k) | Mitigado | `FIO-P06` (concluído) |
| Process death no meio de save/import | validado com simulação de save e import | Mitigado | `FIO-P04` (`DraftSurvivesFailedInsertTest.kt`) |
| Reboot com WorkManager pendente | exige instrumentado em boot | R2 — janela sem devoluções documentada mas não testada | device gate |
| TalkBack físico | TalkBack real exige aparelho + humano | R2 a11y | gate humano |
| Segundo OEM (Samsung/Motorola) | WorkManager/biometria variam por OEM | R2 | gate humano (Xiaomi Poco já validado) |
| Revisão independente de cripto | nenhum par externo revisou `AesGcmContentCipher` | R0 | gate humano (`docs/security/CRYPTO-REVIEW-PACKET.md`) |
| `searchMode SEMANTIC` end-to-end no app | protótipo testado em unit, não injetado | R3 | `FIO-P12` (validação device) |
| Backup/restore do app (migração de aparelho) | allowBackup=false — sem fluxo testado | R0 disponibilidade | packet backup-policy |

## 3. Comando de verificação (o que Codex e outros agentes devem rodar)

```powershell
# Suíte unitária completa (887 testes verdes, 0 falhas):
cd app
.\gradlew.bat :mobile:testDebugUnitTest

# Compilação dos testes instrumentados (32 testes aptos):
.\gradlew.bat :mobile:assembleDebugAndroidTest

# Verificação de qualidade estática (0 erros):
.\gradlew.bat :mobile:lintDebug
```

