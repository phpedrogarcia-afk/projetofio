# FIO-P01 — device gate de criptografia e persistência no Android Keystore

**Status:** READY  
**Type:** device/crypto  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/security/CRYPTO-REVIEW-PACKET.md` (auditoria do esquema AES-256-GCM + Keystore)
- `docs/atlas/CRYPTO-MAP.md` (mapa de chaves, envelopes e isolamento de provedores)
- `docs/atlas/RISK-MAP.md` (riscos K-01, K-04 e K-17)
- `app/mobile/src/androidTest/java/com/projetofio/app/AndroidKeystorePersistenceTest.kt`
- `app/mobile/src/androidTest/java/com/projetofio/app/EncryptedPersistenceTest.kt`

## OPTIONAL

- `app/mobile/src/test/java/com/projetofio/app/crypto/AesGcmContentCipherTest.kt` (testes unitários da cifra e AAD)
- `app/mobile/src/androidTest/java/com/projetofio/app/AdverseConditionTest.kt` (testes de falha de Keystore e banco cheio)
- `plans/DATA-TORTURE-MATRIX.md` (campanha 2)

## DO NOT READ FOR THIS TASK

Motor de devoluções (Returns), busca lexical em escala, importadores SAF, protótipo semântico e ativos vetoriais do tema.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P01.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P01 como READY)
- `plans/PROJECT-STATE.md` (sincronização do status de K-04/K-17)

## TESTS TO RUN

1. **Pré-requisito unitário local (JVM, offline):**
   ```powershell
   cd app
   .\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.crypto.AesGcmContentCipherTest" --offline
   .\gradlew.bat :mobile:testDebugUnitTest --offline
   ```

2. **Execução no dispositivo físico ou AVD Android conectado:**
   ```powershell
   cd app
   .\gradlew.bat :mobile:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.projetofio.app.AndroidKeystorePersistenceTest,com.projetofio.app.EncryptedPersistenceTest,com.projetofio.app.AdverseConditionTest
   ```

## Objective

Formalizar os critérios de aceitação e o protocolo de validação para o device gate de criptografia em aparelho real ou emulador gerenciado, comprovando que o ciclo de vida de chaves no Android Keystore, a cifra AES-256-GCM com envelopes autenticados por AAD e a integridade de dados após reinicialização a frio funcionam de maneira inviolável em hardware Android real.

## Contract

- Respeitar rigorosamente os invariantes I-01 (texto exato preservado), I-02 (zero plaintext sem criptografia no armazenamento persistente), I-04 (sem conexões de rede) e I-08 (sem backup do sistema desprotegido).
- Endereçar e mitigar os riscos registrados:
  - **K-04** (`docs/atlas/RISK-MAP.md`): comprovar a conformidade do provedor `AndroidKeyStore` contra falhas de hardware ou bugs específicos de OEMs (ex: Xiaomi MIUI, Samsung Knox).
  - **K-17** (`docs/atlas/RISK-MAP.md`): eliminar o risco de "cobertura fantasma" em testes instrumentados que não rodam em CI padrão sem AVD.
- **Fronteira adversarial de hardware:**
  1. *Non-exportable keys:* As chaves mestras geradas sob o alias `fio_m1_content_v1` devem residir no Keystore do sistema sem exposição de bytes crus (`key.encoded == null`).
  2. *Cold reopen:* Fechar o `FioDatabase`, reiniciar o processo da aplicação e reabrir o banco deve restaurar exatamente os rascunhos e notas criptografados sem perda de caracteres especiais, emojis ou quebras de linha.
  3. *Fail-closed on missing key:* Se um banco Room com dados cifrados for aberto sem a respectiva chave de Keystore presente, o aplicativo deve recusar-se categoricamente a gerar uma chave vazia/substituta, abortando com `CryptoFailure.MissingKey` e exibindo a tela `SafeOpenFailure` com a garantia "Nada foi apagado".
- **Escopo estritamente negativo:** NÃO permitir fallback para chaves inseguras ou salvas em arquivos; NÃO persistir chaves fora do Keystore; NÃO registrar bytes criptográficos ou IVs em logs.

## Protocolo de Execução com Dispositivo Conectado

1. Conectar dispositivo via ADB (`adb devices`) ou iniciar o emulador de teste (`emulator -avd Fio_API_36_Primary` ou `Fio_API26`).
2. Executar a suíte de testes de persistência instrumentada:
   ```bash
   adb shell am force-stop com.projetofio.app
   .\gradlew.bat :mobile:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.projetofio.app.AndroidKeystorePersistenceTest
   ```
3. Coletar os resultados do relatório HTML gerado em `app/mobile/build/reports/androidTests/connected/`.
4. Registrar no log de evidências a marca do dispositivo, nível de API, número de testes aprovados e o hash do build.

## Acceptance

1. Context pack formalizado e referenciado em `packets/INDEX.md`.
2. Protocolo de testes instrumentados pronto para execução manual ou automatizada quando o operador autorizar o gate de dispositivo.
3. Suíte de testes unitários permanece 100% verde (166 testes).
4. `PROJECT-STATE.md` atualizado com o status de prontidão de `FIO-P01`.

## Risks and stop conditions

- **Parar imediatamente** se qualquer teste em dispositivo real sugerir que o Keystore sobrescreve dados sem aviso prévio.
- **Parar com SCOPE EXPANSION REQUIRED** se for identificada incompatibilidade de hardware na geração de AES-256 no Keystore de dispositivos `minSdk 26`.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `AndroidKeystorePersistenceTest` & `EncryptedPersistenceTest` | Contrato de persistência criptográfica e protocolo de device gate formalizados |
