# FIO-P09 — FLAG_SECURE por superfície e auditoria do app switcher

**Status:** READY  
**Type:** device/doc  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/PRIVACY-BOUNDARY-MAP.md` (superfície App switcher / recents)
- `docs/atlas/RISK-MAP.md` (risco K-02: plaintext em memória exposto a app switcher/screenshots)
- `app/mobile/src/main/java/com/projetofio/app/MainActivity.kt` (aplicação de FLAG_SECURE e ciclo de vida do PrivacyCover)
- `app/mobile/src/androidTest/java/com/projetofio/app/PrivacySurfacesTest.kt` (teste de conformidade de flags de janela)

## OPTIONAL

- `docs/08-PRIVACY-SECURITY.md` (especificação de superfícies privadas e FLAG_SECURE)
- `plans/DATA-TORTURE-MATRIX.md` (campanha 4: FLAG_SECURE em MainActivity)
- `plans/evidence/2026-08-11-m1-poco-manual-validation.md` (evidência de validação física em POCO M3 Pro)

## DO NOT READ FOR THIS TASK

Busca lexical/semântica, motor de devolução temporal, esquemas Room, parser de importação e ativos vetoriais.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P09.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P09 como READY)
- `plans/PROJECT-STATE.md` (sincronização do status de K-02)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar os requisitos, contratos e procedimentos de auditoria física para a barreira de privacidade visual no Android (`FLAG_SECURE` e `PrivacyCover`), assegurando contratualmente que nenhum texto do usuário, rascunho ou notificação de devolução seja exposto a miniaturas do alternador de aplicativos (*app switcher* / *Recents*), capturas de tela do sistema operacional ou espelhamento de vídeo (*screencast*).

## Contract

- Respeitar rigorosamente os invariantes I-02 (zero vazamento de plaintext), I-03 (privacidade visual por padrão) e I-04 (isolamento local).
- Mitigar o risco registrado **K-02** (`docs/atlas/RISK-MAP.md`): defesa em duas camadas ortogonais e redundantes:
  1. **Camada de Janela (`WindowManager.LayoutParams.FLAG_SECURE`):** Aplicada incondicionalmente no `onCreate` da `MainActivity` (exceto quando explicitamente desativada por flag de compilação restrita `BuildConfig.SCREEN_CAPTURE_ALLOWED` para testes instrumentados de UI). Bloqueia capturas de tela do sistema, assistentes de IA com OCR de tela e visualização no app switcher.
  2. **Camada de Composição (`PrivacyCover`):** Componente Compose neutro ativado imediatamente em `onPause`/`onStop` e mantido antes de qualquer autenticação biométrica ou carregamento de banco, garantindo que mesmo se um OEM falhar na aplicação de `FLAG_SECURE` na miniatura de recentes, apenas o título "Fio" seja exibido.
- **Fronteira adversarial:** O usuário alterna rapidamente de aplicativo no meio da escrita de uma reflexão sensível, ou o sistema operacional tira um snapshot para o switcher de multitarefa. A visualização no switcher deve ser totalmente opaca/preta ou exibir exclusivamente a tela neutra `PrivacyCover`.
- **Escopo estritamente negativo:** NÃO remover `FLAG_SECURE` em compilações de distribuição/uso diário; NÃO armazenar em cache bitmaps de telas de usuário; NÃO introduzir coletores de telemetria ou logs visuais.

## Protocolo de Auditoria Física em Aparelho Real (Device Gate)

Para execução no aparelho físico do fundador (ex: POCO M3 Pro 5G / Samsung OneUI / Pixel):

1. **Validação de Captura de Tela:**
   - Com o aplicativo aberto no editor contendo texto de teste, tentar captura de tela nativa (Power + Volume Menos).
   - **Critério de Aceitação:** O sistema deve recusar a captura exibindo mensagem do SO ("Não é possível capturar a tela devido à política de segurança") ou salvar uma imagem totalmente preta.
2. **Validação do Alternador de Aplicativos (Recents):**
   - Abrir o Fio, digitar texto no editor e acionar o botão/gesto de Recents (App Switcher).
   - **Critério de Aceitação:** A miniatura do Fio no carrossel de aplicativos recentes deve aparecer completamente preta ou exibir unicamente o `PrivacyCover` ("Fio"), sem qualquer caractere do editor visível.
3. **Validação de Transmissão / Espelhamento:**
   - Ao iniciar transmissão de tela (Cast / Gravação de tela do sistema), a área correspondente à janela do Fio deve ser apresentada em preto.

## Acceptance

1. Context pack formalizado e alinhado com o Atlas e `RISK-MAP.md`.
2. Protocolo de auditoria física documentado com critérios claros para diferentes OEMs.
3. A suite de testes unitários permanece 100% verde (166 testes).
4. `PROJECT-STATE.md` atualizado com o status de `FIO-P09`.

## Risks and stop conditions

- **Parar imediatamente** se qualquer proposta solicitar a remoção de `FLAG_SECURE` na variante padrão de produção.
- **Parar com SCOPE EXPANSION REQUIRED** se a proteção exigir a divisão da `MainActivity` em múltiplas Activities com políticas divergentes.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `ActivityPrivacyFlagTest` & `MainActivity.kt` | Análise estática de flags de janela e ciclo de vida do PrivacyCover; conformidade com I-02 e I-03 |
