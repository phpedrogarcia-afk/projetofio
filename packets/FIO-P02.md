# FIO-P02 — privacy surfaces reais (PrivacyCover, TalkBack e preview de notificação em aparelho multi-OEM)

**Status:** READY  
**Type:** device/a11y/privacy  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/PRIVACY-BOUNDARY-MAP.md` (superfícies visíveis de privacidade)
- `docs/atlas/RISK-MAP.md` (riscos K-02 e K-05)
- `app/mobile/src/main/java/com/projetofio/app/MainActivity.kt` (controle de ciclo de vida do PrivacyCover)
- `app/mobile/src/main/java/com/projetofio/app/returns/AndroidTimeReturns.kt` (configuração do canal e notificação discreta)
- `app/mobile/src/androidTest/java/com/projetofio/app/PrivacySurfacesTest.kt`

## OPTIONAL

- `docs/03-UX.md` (diretrizes táteis, semântica e TalkBack)
- `docs/08-PRIVACY-SECURITY.md` (isolamento em lockscreen e recents)
- `app/mobile/src/androidTest/java/com/projetofio/app/M2AndroidContractTest.kt` (teste de canal de notificação)

## DO NOT READ FOR THIS TASK

Criptografia interna (AES-GCM/Keystore), busca lexical em escala, importadores SAF, Room schema migrations e pesquisas de modelo semântico.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P02.md` (este context pack)
- `packets/INDEX.md` (registro de FIO-P02 como READY)
- `plans/PROJECT-STATE.md` (sincronização do status de K-02 e K-05)

## TESTS TO RUN

1. **Pré-requisito unitário local (offline):**
   ```powershell
   cd app
   .\gradlew.bat :mobile:testDebugUnitTest --offline
   ```

2. **Execução no dispositivo ou AVD para superfícies de privacidade:**
   ```powershell
   cd app
   .\gradlew.bat :mobile:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.projetofio.app.PrivacySurfacesTest,com.projetofio.app.M2AndroidContractTest
   ```

## Objective

Formalizar os contratos, procedimentos de teste e critérios de aceitação para as três superfícies visíveis de privacidade e acessibilidade em dispositivos físicos multi-OEM: (1) ativação do `PrivacyCover` sem vazamento de texto do editor; (2) navegação por TalkBack com semântica adequada em componentes Compose do Tema Sereno; (3) discrição da notificação de devolução na tela de bloqueio (*lockscreen preview*), garantindo que personalizações de fabricantes (ex: Samsung OneUI, Xiaomi MIUI, Pixel) não exponham reflexões íntimas.

## Contract

- Respeitar rigorosamente os invariantes I-02 (zero plaintext em superfícies não protegidas), I-03 (privacidade por padrão), I-21 e I-27 (notificações discretas, silenciosas e sem conteúdo).
- **Três eixos de proteção real:**
  1. **PrivacyCover no Ciclo de Vida:** Na transição `onPause`/`onStop` (ou quando o usuário aciona o app switcher), o estado Compose é substituído imediatamente pela tela opaca `PrivacyCover` com a identidade "Fio", antes de qualquer snapshot do SO.
  2. **TalkBack e Acessibilidade Semântica:** Elementos decorativos (linhas de pauta, fundos de papel, pátina e radares orbitais) utilizam `clearAndSetSemantics { }` para evitar ruído. Instrumentos e botões de ação usam `contentDescription` sucinto em linguagem natural (ex: "Guardar reflexão", "Abrir arquivo", "Alternar modo temporal").
  3. **Discrição de Notificações em Lockscreen:** O canal de notificação é configurado com `IMPORTANCE_LOW`, `setShowBadge(false)` e `lockscreenVisibility = Notification.VISIBILITY_PRIVATE`. O título é sempre o texto canônico e neutro `"Algo seu voltou."`, com corpo ausente ou genérico, sem menção a datas, palavras escritas ou sentimentos.
- **Fronteira adversarial:** Um observador próximo olha para a tela de bloqueio do celular ou para o alternador de aplicativos. O usuário cego utiliza o TalkBack com fones ou alto-falante. Em nenhum momento o sistema anuncia ou renderiza palavras do diário sem autorização e desbloqueio prévio.
- **Escopo estritamente negativo:** NÃO adicionar botões de ação rápida na notificação; NÃO usar vibração invasiva ou notificações com heads-up/pop-up; NÃO incluir trechos da nota na prévia da notificação.

## Protocolo de Auditoria Física em Aparelho Real (Device Gate)

Para validação em dispositivo físico (POCO M3 Pro / Samsung / Pixel):

1. **Auditoria de Tela de Bloqueio (Lockscreen Preview):**
   - Disparar uma notificação de devolução temporal sintética.
   - Bloquear o aparelho e verificar a exibição na tela de bloqueio.
   - **Critério:** A notificação deve exibir unicamente "Algo seu voltou." e o nome "Fio". Com a opção "Ocultar conteúdo sensível" ativada nas configurações do Android, o sistema deve mascarar qualquer detalhe.
2. **Auditoria de Acessibilidade com TalkBack:**
   - Ativar o TalkBack do sistema operacional (`Configurações > Acessibilidade > TalkBack`).
   - Navegar por gestos pelas telas Guardar, Encontrar e Arquivo.
   - **Critério:** O foco de acessibilidade percorre os botões e campos de texto com clareza; ícones e vetores decorativos são ignorados sem cliques fantasmas; o leitor pronuncia as ações de forma natural sem jargões técnicos.
3. **Auditoria de Troca Rápida de Aplicativos:**
   - Alternar rapidamente entre o Fio e outro app (gesto na barra inferior do Android).
   - **Critério:** Não há lampejo (*flicker*) de texto do editor durante a animação de transição; o `PrivacyCover` protege a visão intermediária.

## Acceptance

1. Context pack formalizado e alinhado com o Atlas e `RISK-MAP.md`.
2. Protocolo de auditoria multi-OEM documentado com passos e critérios de aceitação verificáveis.
3. Suíte de testes unitários permanece 100% verde (166 testes).
4. `PROJECT-STATE.md` atualizado com o status de `FIO-P02`.

## Risks and stop conditions

- **Parar imediatamente** se qualquer comportamento de fabricante exibir o corpo de notas em notificações ou desativar o bloqueio visual do `PrivacyCover`.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `AndroidTimeReturns.kt` & `PrivacySurfacesTest.kt` | Auditoria de canal de notificação, visibilidade privada e semântica TalkBack formalizadas |
