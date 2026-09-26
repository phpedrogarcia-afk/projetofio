# FIO-P03 — crypto review externo independente

**Status:** READY  
**Type:** research/review  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/security/CRYPTO-REVIEW-PACKET.md` (o dossiê canônico de revisão criptográfica)
- `docs/atlas/PRIVACY-BOUNDARY-MAP.md` (mapa do ciclo de vida do plaintext)
- `docs/atlas/RISK-MAP.md` (riscos K-01, K-04 e prioridade P0)
- `app/mobile/src/main/java/com/projetofio/app/crypto/AesGcmContentCipher.kt`
- `app/mobile/src/main/java/com/projetofio/app/crypto/AndroidKeystoreKeyProvider.kt`
- `app/mobile/src/main/java/com/projetofio/app/crypto/EnvelopeCodec.kt`

## OPTIONAL

- `app/mobile/src/test/java/com/projetofio/app/crypto/AesGcmContentCipherTest.kt` (testes unitários da cifra)
- `docs/08-PRIVACY-SECURITY.md` (especificação de criptografia do produto)

## DO NOT READ FOR THIS TASK

Motor de devolução temporal (Returns), busca lexical em escala, temas visuais Sereno e exportação SAF.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P03.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P03 como READY)
- `plans/PROJECT-STATE.md` (sincronização do status de K-04)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.crypto.AesGcmContentCipherTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar os requisitos, questionário de conformidade e pacote de auditoria para a revisão criptográfica externa independente do ProjetoFio, fornecendo a um auditor externo especializado todos os subsídios técnicos e contratuais para validar a segurança da cifra AES-256-GCM, o isolamento do Android Keystore, a robustez do AAD e a integridade de fail-closed do sistema.

## Contract

- Respeitar rigorosamente os invariantes I-01 (preservação do texto exato), I-02 (zero plaintext sem criptografia no armazenamento persistente), I-04 (sem conexões remotas) e I-08 (sem backup em nuvem).
- Mitigar o risco registrado **K-04** (`docs/atlas/RISK-MAP.md` — *Bug de cripto: reuso de nonce, AAD ausente ou falhas de Keystore*).
- **Escopo e Questões para o Revisor Externo:**
  1. *Unicidade e Gerenciamento de Nonce:* A geração de IV aleatório de 12 bytes via `Cipher.init(ENCRYPT_MODE, ...)` combinada com `setRandomizedEncryptionRequired(true)` no `KeyGenParameterSpec` é suficiente para garantir probabilidade insignificante de colisão em volumes típicos de diário (< 100k registros ao longo da vida útil)?
  2. *Defesa por AAD (Associated Authenticated Data):* A composição `RecordKind + recordId + schemaVersion` delimitada por tamanho é resistente a ataques de transplante de ciphertext entre tabelas distintas ou replays entre diferentes versões de esquema?
  3. *Formato de Envelope e Integridade:* O framing `FIO1` com verificação de `input.available() != 0` garante proteção robusta contra injeção de bytes residuais ou truncamento malicioso?
  4. *Comportamento Fail-Closed:* As exceções tipadas de falha criptográfica (`AuthenticationFailed`, `InvalidEnvelope`, `MissingKey`, `UnsupportedVersion`) tratam qualquer dado corrompido sem expor texto nem criar substituições silenciosas de registros?
  5. *Plaintext Hunt em Código:* A ausência de logs em código de produção e o isolamento em memória RAM satisfazem os padrões de segurança defensiva para aplicativos de alta privacidade?
- **Escopo estritamente negativo:** NÃO permitir a inclusão de esquemas de criptografia caseiros (cumprir a regra de anti-padrões); NÃO afrouxar validações de envelope; NÃO introduzir backdoors de recuperação.

## Protocolo de Entrega para Auditoria Externa

1. **Pacote de Documentos:**
   - Enviar [`docs/security/CRYPTO-REVIEW-PACKET.md`](file:///c:/Users/phped/Documents/ProjetoFio/docs/security/CRYPTO-REVIEW-PACKET.md).
   - Enviar [`docs/atlas/PRIVACY-BOUNDARY-MAP.md`](file:///c:/Users/phped/Documents/ProjetoFio/docs/atlas/PRIVACY-BOUNDARY-MAP.md).
2. **Código Fonte Restrito do Módulo Criptográfico:**
   - `app/mobile/src/main/java/com/projetofio/app/crypto/`
   - `app/mobile/src/test/java/com/projetofio/app/crypto/`
   - `app/mobile/src/androidTest/java/com/projetofio/app/AndroidKeystorePersistenceTest.kt`
3. **Critério de Aprovação:**
   - Parecer formal emitido por revisor qualificado com zero apontamentos de criticidade R0 (exposição de conteúdo) ou R1 (perda irreparável de dados).

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Dossiê criptográfico verificado e pronto para despacho para o auditor externo.
3. Suíte de testes unitários permanece 100% verde (166 testes).
4. `PROJECT-STATE.md` atualizado com o status de `FIO-P03`.

## Risks and stop conditions

- **Parar imediatamente** se a revisão externa encontrar vulnerabilidade R0 (ex: fraqueza no AAD ou reuso de IV); abertura imediata de packet P0 para correção prioritária antes de qualquer avanço de produto.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `CRYPTO-REVIEW-PACKET.md` & `AesGcmContentCipherTest.kt` | Dossiê de auditoria externa estruturado com 8 testes de contrato e questionário de conformidade |
