# FIO-P11 — política de backup e recuperação (K-01: habituação de export vs backup criptografado local)

**Status:** READY  
**Type:** research/decision  
**Context:** MEDIUM (5 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/RISK-MAP.md` (Risco K-01: perda total por aparelho, Keystore local, ausência de cloud)
- `docs/proposals/OPEN-DECISIONS-PROPOSALS.md` (Decisão D-5: três opções de política)
- `docs/04-PRIVACY-AND-THREAT-MODEL.md` (Modelo de ameaças, Keystore de hardware, isolamento local)
- `app/mobile/src/main/AndroidManifest.xml` (`android:allowBackup="false"`)
- `app/mobile/src/main/java/com/projetofio/app/application/ExportCoordinator.kt` (orquestração de exportação)

## OPTIONAL

- `app/mobile/src/main/java/com/projetofio/app/ui/settings/SettingsScreen.kt` (interface de Ajustes e página de exportação)
- `app/mobile/src/main/java/com/projetofio/app/domain/LocalImportParser.kt` (capacidade de importação e round-trip)

## DO NOT READ FOR THIS TASK

Tokens visuais Sereno, Room migrations históricas, protótipos de embedding semântico, algoritmos DST do motor de devoluções.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P11.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P11 como READY)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.application.ExportRoundTripTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar a análise técnica e as opções arquiteturais para mitigar o risco crítico K-01 (perda irrevogável de dados em caso de extravio, quebra ou troca de aparelho), definindo a política de backup e recuperação do Fio sob os princípios inegociáveis de soberania local, ausência de servidores próprios e zero tráfego de rede.

## Contract

- Respeitar rigorosamente os invariantes I-01 / I-05 (local-first e offline), I-03 / I-04 (segurança e ausência de vazamento de plaintext), I-06 (nunca perder palavras) e I-11 (`allowBackup="false"` mandatório).
- **Diagnóstico do Risco K-01 (Maior Risco de Disponibilidade do Produto):**
  - O banco SQLite/Room é criptografado com chave mestra AES-GCM gerenciada pelo hardware Android Keystore (`FioKeystoreKeyProvider`).
  - Como a chave reside no Trusted Execution Environment (TEE/StrongBox) do aparelho físico e `android:allowBackup="false"` está ativo no manifesto, qualquer backup de sistema do Google Drive ou migração automática entre dispositivos restaura um arquivo ilegível (bloqueado sem a chave original de hardware).
  - Se o usuário perder o aparelho, o arquivo do Fio é **completamente irrecuperável**, a menos que ele tenha realizado uma exportação manual prévia.
- **Análise das Propostas para Deliberação do Fundador (Decisão D-5):**

| Opção | Mecanismo | UX / Frequência | Privacidade & Segurança | Vantagens / Desvantagens |
|---|---|---|---|---|
| **A (Habituação de Export - Recomendada para V0/V1)** | Registro local e privado do instante do último export (`last_export_instant`). Exibição serena nos Ajustes (ex: *"Última cópia: há 2 meses"* ou *"Nenhuma cópia gerada"*). Sem push notifications nem badges. | O usuário exporta periodicamente arquivos TXT ou Markdown (`fio-export-v1`) com checksum SHA-256 e guarda onde quiser (Google Drive, pendrive, PC). | Máxima. Zero chaves compartilhadas, zero tráfego de rede, zero senha necessária. O arquivo fica legível em qualquer computador. | **Prós:** Imediato de implementar, sem risco de esquecimento de senha, sem dependência de crypto complexa.<br>**Contras:** Não salva estado interno do motor de devoluções (`returns`), apenas o texto e datas originais. |
| **B (Backup Criptografado Portável `.fio-backup`)** | Geração de contêiner criptografado (AES-256-GCM) derivado de senha mestra fornecida na hora pelo usuário (KDF Argon2id / PBKDF2). | Botão *"Criar backup protegido por senha"* nos Ajustes. Fluxo de restauração correspondente *"Restaurar de backup"*. | Alta criptográfica, mas vulnerável se o usuário esquecer a senha (sem recuperação possível por design). | **Prós:** Restauração perfeita de 100% do estado (inclusive histórico de devoluções).<br>**Contras:** Alto atrito cognitivo; risco de perda se o usuário esquecer a senha. |
| **C (Status Quo / Silêncio Total)** | Manter o export como está, puramente reativo e sem nenhuma indicação temporal de quando foi gerado pela última vez. | Usuário só lembra de exportar se tiver a disciplina espontânea de navegar até Ajustes. | Idêntica à A, porém com baixa taxa de adoção real. | **Prós:** Zero esforço de código.<br>**Contras:** K-01 permanece com severidade máxima; perda certa de diários ao trocar de telefone. |

- **Escopo estritamente negativo:**
  - NÃO reativar `android:allowBackup="true"` sem proteção de senha do usuário (vazaria dados para nuvens terceiras em texto claro ou com chave de sessão transitória).
  - NÃO criar infraestrutura de sincronização ou servidores de nuvem do ProjetoFio.
  - NÃO criar notificações abusivas de lembrete (violação da calma do Fio).

## Acceptance

1. Context pack formalizado e integrado ao `packets/INDEX.md`.
2. Proposta clara com comparativo de impacto pronta para apreciação do fundador.
3. Suíte de testes unitários permanece 100% verde (166 testes).

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta sugerir afrouxar a diretiva `allowBackup="false"` no manifesto ou introduzir tráfego de rede para backup.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `RISK-MAP.md`, `OPEN-DECISIONS-PROPOSALS.md` & `ExportCoordinator.kt` | Diagnóstico de K-01 e proposta de política de backup e export formalizados |
