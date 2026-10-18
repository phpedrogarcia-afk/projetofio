# Test levels

Status: ACTIVE — canonical test router

Execute a partir de `app/`. Use `gradlew.bat` no Windows. Um packet pode exigir
mais; nunca use presença de teste ou `UP-TO-DATE` como evidência de execução em
aparelho.

| Nível | Quando | Comando/evidência |
|---|---|---|
| L0 | compilação local da área | `.\gradlew.bat :mobile:compileDebugKotlin` |
| L1 | teste específico | `.\gradlew.bat :mobile:testDebugUnitTest --tests "<classe>"` |
| L2 | suíte unitária completa (887 testes) | `.\gradlew.bat :mobile:testDebugUnitTest` |
| L3 | pre-merge / build certificável | `.\gradlew.bat :mobile:testDebugUnitTest :mobile:assembleDebug :mobile:assembleDebugAndroidTest :mobile:lintDebug` |
| L4 | aparelho/humano | teste instrumentado específico ou suíte em AVD/aparelho declarado; registrar alvo e output real |

## Router por área

| Mudou | L1 mínimo | Checkpoint |
|---|---|---|
| Home/Archive/Settings/UI | `ArchiveFilterPaginationAndImmutabilityContractTest`, `ArchiveSemanticsContractTest`, `ProfileMetricsAndInitialsContractTest`, `FioThemeTokenTest` | L2 + L3; L4 quando packet exigir |
| Search | `FioDatabaseFtsAndExactSearchMatchingContractTest`, `LocalSearchResultRankingAndQueryIsolationContractTest`, `LexicalTokenizerTest`, `LocalSearchServiceTest` | L2 |
| Returns | `ReturnEligibilityWindowAndCooldownContractTest`, `QuietHoursWrappingAndDstEdgeCaseContractTest`, `CapsuleOnboardingAndFirstReturnContractTest`, `TimeReturnEngineTest` | L2; L4 para WorkManager/notificação |
| Crypto & Segurança | `AppLockBiometricAndGracePeriodContractTest`, `AesGcmContentCipherTest` | L2 + packet de aparelho; revisão humana não é automatizável |
| Room / Schema v5 / Lixeira | `FioDatabaseMigrationV5CascadingIntegrityContractTest`, `RecentlyDeletedCountdownAndHardDeleteContractTest`, `RoomRetentionAndPurgeContractTest` | L2 + schema exportado + instrumentado |
| Import | `ImportRollbackBatchIntegrityAndDuplicateContractTest`, `LocalImportParserTest`, `ImportServiceTest` | L2; SAF instrumentado se alterado |
| Export | `VaultExportBoundaryContractTest`, `ExportCoordinatorTest`, `ExportRoundTripTest` | L2; SAF instrumentado se alterado |

Para executar instrumentados, isole o alvo antes. Não limpe dados do POCO para
obter evidência; use AVD com fixtures sintéticas salvo autorização específica.
Inventário exaustivo de todas as 68 classes em `plans/HARDENING-CADENCE-REPORT.md`.
