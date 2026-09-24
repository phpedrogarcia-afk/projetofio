# Auditoria Visual Read-Only — FIO-SERENO-DEEP-REFINEMENT-01

**Data:** 25/08/2026  
**Branch de Trabalho:** `antigravity/sereno-deep-refinement-v1`  
**Referência Canônica:** `design/sereno/references/CANONICAL_REFERENCE_SERENO_V1.jpeg` (SHA-256: `f7ea62f7f7b8558399ba6fba4415bac21effb3e8be0fa6c30f4efd0c9db2c7b4`)

---

## 1. Avaliação Tela por Tela (12 Perguntas Canônicas)

### A. INÍCIO (Home)
1. **O que parece Material padrão?**
   - Os seletores de Lacre e Validade ainda usam anatomia e padding de `FilterChip`/`OutlinedButton` convencionais.
   - O campo do editor, embora tenha cor creme, comporta-se visualmente como um `TextField` retangular sem textura táctil de folha física.
2. **O que parece simplesmente recolorido?**
   - O botão "Pode voltar · Algum dia" possui formato e comportamento de card genérico recolorido para verde escuro.
3. **Onde falta materialidade?**
   - No papel do editor: falta a granulação sutil de fibra, vinheta de borda envelhecida e linhas guia milimétricas discretas.
   - No botão GUARDAR: falta o chanfro de relevo tátil, borda superior de iluminação e peso de tecla mecânica/âmbar queimado.
4. **Onde falta profundidade?**
   - Entre a folha de papel e o fundo oliva: falta sombra difusa de objeto pousado sobre a mesa de arquivo e iluminação direcional (*Key Light* superior âmbar).
5. **Onde falta hierarquia?**
   - O cabeçalho "Fio" e seu subtítulo precisam de proporção tipográfica editorial mais contida (menos expansiva, mais precisa e poética).
6. **Onde a tipografia parece genérica?**
   - Nos botões de Lacre/Validade e no placeholder do editor ("Escreva quando quiser.").
7. **Onde falta atmosfera?**
   - No backdrop: as linhas da pirâmide blueprint e do astrolábio precisam de um traço mais nítido de desenho técnico/blueprint de observatório, com ponto focal de luz suave âmbar no topo.
8. **Onde a referência canônica está mais sofisticada que o app?**
   - No alinhamento entre o astrolábio e a marca "Fio" no header, na delicadeza dos compartimentos de controle temporal e na folha com aspecto de formulário/fichamento.
9. **Onde há excesso de texto?**
   - O subtítulo "SEUS PENSAMENTOS. GUARDADOS NO TEMPO." estava muito espaçado; deve adotar o ritmo compacto da referência: *"Escreva agora. Guarde no tempo. Suas palavras, no momento certo."*
10. **Onde há excesso de borda?**
    - As bordas dos chips de controle temporal eram muito grossas em relação à fineza dos instrumentos de precisão da referência.
11. **Onde há superfície sem intenção?**
    - O espaçamento entre o editor e os controles de retorno.
12. **Onde existe diferença estrutural para o Céu Noturno?**
    - Nenhuma estrutural (mesma ordem: Header -> Pergunta -> Editor -> Retorno -> Lacre/Validade -> Guardar). A diferença é estritamente material.

**Classificação dos Findings da Home:**
- **P1**: Materialidade da folha de papel (fibra sutil, vinheta, margem de caderno técnico).
- **P1**: Botão GUARDAR com textura de bloco âmbar sólido prensado/tátil.
- **P2**: Controles de retorno/lacre/validade transformados em mostradores de instrumento mecânico/analógico.
- **P3**: Micro-ornamentos e iluminação de topo.

---

### B. ARQUIVO (Archive)
1. **O que parece Material padrão?**
   - A barra de busca interna e os chips de filtro (*Todas, Fixadas, Favoritas, Retornadas*).
2. **O que parece simplesmente recolorido?**
   - As linhas da lista de notas: cards com borda fina genérica.
3. **Onde falta materialidade?**
   - As fichas de memória precisam parecer fichas catalográficas de arquivo físico (cartões de papel rígido creme `#E7D8BA`, texto em tabaco escuro, pequenas ranhuras e marcações de arquivamento).
4. **Onde falta profundidade?**
   - No card "Seu universo": o radar orbital analógico precisa parecer um visor circular embutido em painel de metal/oliva fosco.
5. **Onde falta hierarquia?**
   - A distinção entre a data da ficha, o trecho de texto e os indicadores de status (cadeado/estrela).
6. **Onde a tipografia parece genérica?**
   - Nas abas de filtro e nos contadores numéricos.
7. **Onde falta atmosfera?**
   - Na lista quando vazia ou com poucos itens: falta a sensação de gaveteiro de fichas.
8. **Onde a referência canônica está mais sofisticada que o app?**
   - O radar de órbitas é requintado, com círculos concêntricos pontilhados, eixos ortogonais e corpos planetários analógicos impressos.
9. **Onde há excesso de texto?**
   - Nenhum; os textos são objetivos.
10. **Onde há excesso de borda?**
    - Bordas sólidas que deveriam ser sutilmente oxidadas ou chanfradas.
11. **Onde há superfície sem intenção?**
    - O fundo do campo de busca.
12. **Onde existe diferença estrutural para o Céu Noturno?**
    - Nenhuma (mesmo suporte ao modo Lista e Universo).

**Classificação dos Findings do Arquivo:**
- **P1**: Fichas de arquivo em papel creme encorpado com micro-ícone e tipografia tabaco.
- **P1**: Radar orbital analógico com desenho técnico e pontos planetários impressos.
- **P2**: Filtros no estilo abas de fichário de aço/papel.
- **P3**: Campo de busca como slot de catalogação.

---

### C. VOCÊ (Profile)
1. **O que parece Material padrão?**
   - O botão "COMPLETAR MEU ESPAÇO" / "EDITAR PERFIL".
2. **O que parece simplesmente recolorido?**
   - O card de contadores de estatísticas.
3. **Onde falta materialidade?**
   - O selo do tempo precisa de maior riqueza geométrica (anéis concêntricos graduados, triângulo alquímico interno, monograma central e brilho de ouro oxidado fosco).
   - O cartão de citação precisa de textura de pergaminho antigo com carimbo de relógio vintage.
4. **Onde falta profundidade?**
   - O painel de dados cadastrais (Nome, Sobrenome, E-mail) deve evocar um formulário de registro histórico/departamental.
5. **Onde falta hierarquia?**
   - Os números de fios guardados devem ter tipografia serifada Fraunces com subtítulos em caixa alta espaçada (*SEU ESPAÇO*).
6. **Onde a tipografia parece genérica?**
   - Labels descritivas do perfil.
7. **Onde falta atmosfera?**
   - Transição suave entre o selo superior e o corpo do formulário.
8. **Onde a referência canônica está mais sofisticada que o app?**
   - A composição da ficha com o selo central, os campos de formulário e a distribuição harmônica em 3 colunas de métricas.
9. **Onde há excesso de texto?**
   - A frase de citação deve ser mantida como *Concept Copy* sem inflar o produto.
10. **Onde há excesso de borda?**
    - Molduras grossas sem textura metálica.
11. **Onde há superfície sem intenção?**
    - Espaço inferior antes da bottom bar.
12. **Onde existe diferença estrutural para o Céu Noturno?**
    - Nenhuma.

**Classificação dos Findings de Você:**
- **P1**: Selo do tempo enriquecido com geometria precisa de ouro oxidado e monograma.
- **P2**: Painel de dados pessoais estilizado como ficha/documento burocrático temporal.
- **P2**: Módulo de contagem em 3 colunas com linhas divisórias douradas e discretas.
- **P3**: Botão de ação com moldura dupla em ouro oxidado.

---

### D. AJUSTES (Settings) & NAVEGAÇÃO
1. **O que parece Material padrão?**
   - Os itens da lista de ajustes e seus ícones.
   - Os ícones da Bottom Navigation Bar (eram ícones genéricos do sistema).
2. **O que parece simplesmente recolorido?**
   - A barra de navegação inferior.
3. **Onde falta materialidade?**
   - A barra de navegação precisa ser uma cápsula de vidro fosco verde-oliva com borda de latão oxidado, iluminação âmbar pontual no item ativo e ícones com desenho linear de instrumentos de precisão.
4. **Onde falta profundidade?**
   - Nos grupos de ajustes: falta o cabeçalho em micro-labels uppercase (*APARÊNCIA*, *PRIVACIDADE E DADOS*, *PREFERÊNCIAS*) e painéis foscos com recortes suaves.
5. **Onde falta hierarquia?**
   - O seletor de tema Sereno vs Céu Noturno precisa destacar a materialidade de cada tema.
6. **Onde a tipografia parece genérica?**
   - Textos secundários das opções.
7. **Onde falta atmosfera?**
   - Nos ícones: precisam de traçado coerente de 1.5dp, extremidades arredondadas elegantes e proporção 24×24dp perfeita.
8. **Onde a referência canônica está mais sofisticada que o app?**
   - A barra inferior tem ícones específicos de desenho editorial: Lápis de redação (`ESCREVER`), Pasta de arquivo (`ARQUIVO`), Busto linear (`VOCÊ`), Engrenagem mecânica (`AJUSTES`).
9. **Onde há excesso de texto?**
   - Nenhum.
10. **Onde há excesso de borda?**
    - N/A.
11. **Onde há superfície sem intenção?**
    - N/A.
12. **Onde existe diferença estrutural para o Céu Noturno?**
    - Nenhuma.

**Classificação dos Findings de Ajustes & Nav:**
- **P1**: Família vetorial própria e exclusiva de ícones para a barra inferior e controles (traço 1.5dp, estética de instrumento).
- **P2**: Barra de navegação em cápsula de vidro fosco com realce âmbar quente e borda metálica.
- **P2**: Seções de ajustes com tipografia burocrática refinada e painéis embutidos.

---

## 2. Síntese do Plano de Ação por Ciclos

- **CYCLE 1 — Materialidade, Atmosfera & Home:**
  - Criação do shader/canvas procedural de Papel Creme com granulação, vinheta e pauta sutil.
  - Criação da iluminação *Key Light* âmbar no topo do backdrop.
  - Refinamento do botão GUARDAR como bloco âmbar mecânico prensado.
  - Refinamento dos controles de retorno/lacre/validade como instrumentos analógicos.
  - Captura de `01-home-cycle1.png` e comparação.

- **CYCLE 2 — Arquivo, Você, Ajustes & Família de Ícones:**
  - Fichas de arquivo em papel creme com layout de ficha catalográfica.
  - Radar orbital analógico estilizado.
  - Selo do tempo e documento de perfil em Você.
  - Seções de Ajustes com painéis foscos e micro-labels.
  - Família vetorial coesa de ícones para toda a barra de navegação e controles.
  - Capturas de `03-archive-final.png`, `04-universe-sereno-final.png`, `05-profile-empty-final.png`, `06-profile-filled-final.png`, `07-settings-final.png`.

- **CYCLE 3 — Polish Fino, Paridade & Validação Rigorosa:**
  - Ajuste milimétrico de espaçamentos e contrastes.
  - Verificação de acessibilidade (font scale 130%, TalkBack, contraste).
  - Verificação de não-regressão do tema Céu Noturno (`10-cosmic-regression.png`).
  - Execução dos testes automatizados (`assembleDebug`, `testDebugUnitTest`, `connectedDebugAndroidTest`).
  - Relatório final `FIO-SERENO-DEEP-REFINEMENT-01-FINAL.md`.
