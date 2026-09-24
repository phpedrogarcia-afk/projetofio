# Sistema de Design Visual — Tema Sereno

**Referência Canônica:** `CANONICAL_REFERENCE_SERENO_V1` (`design/sereno/references/CANONICAL_REFERENCE_SERENO_V1.jpeg`)  
**Data de Extração:** 25 de agosto de 2026  
**Status:** APROVADO / OFICIAL  

---

## 1. Princípios do Tema

1. **Mesma Estrutura do Cósmico:** A hierarquia espacial, proporção de grid (`FioSpace.s5`), posicionamento de controles e fluxo cognitivo são idênticos aos do Céu Noturno.
2. **Tom Cinematográfico Verde-Âmbar:** O ambiente é banhado por tons de verde oliva profundo e espresso, aquecidos por detalhes em âmbar e ouro oxidado.
3. **Elegância Analógica e Burocrática:** Inspiração em fichários atemporais, cartões de arquivo com papel fibrado, selos postais do tempo e instrumentos de medição clássicos.
4. **Contraste Suave, sem Brutalidade Visual:** Superfícies de escrita com contraste nítido e relaxante para leitura e redação prolongadas.
5. **Aparência Pronta para Assets Vetoriais:** Elementos line-art limpos, geométricos e elegantes.

---

## 2. Paleta de Cores e Tokens Visuais

| Nome | Hex | Papel no Sistema |
|---|---|---|
| **Sálvia Atenuada** | `#8FA87B` | Detalhes botânicos, divisores serenos, ícones secundários e realces suaves |
| **Âmbar Dim** | `#C98B43` | Ação primária (`GUARDAR`), seleções ativas, badges e pontos de luz quente |
| **Marrom Tabaco** | `#6E4427` | Tinta de texto secundário em papel creme, contornos de cartões de arquivo |
| **Ouro Oxidado** | `#C9A86A` | Astrolábios, monograma 'F', selos circulares, ponteiros de relógio e molduras |
| **Papel Creme** | `#E7D8BA` | Superfície do editor de texto, corpo das fichas do Arquivo e papéis elevados |
| **Cinza Fumaça** | `#606B6B` | Labels discretos, placeholders, metadados de baixa prioridade e traços inativos |
| **Verde Oliva Escuro** | `#2A3A2C` | Fundo principal da aplicação, cards estruturais e base da bottom bar |
| **Espresso Profundo** | `#1F1914` | Camada base de profundidade, sombras suaves e bordas de vinheta perimétrica |

---

## 3. Tipografia e Clima

- **Fraunces (Serif):**
  - Marca `Fio` no topo da Home (`displayLarge`).
  - Cabeçalhos de tela e títulos editoriais (`headlineMedium`).
  - Datas de memória e carimbos temporais (`FioDisplayDate`).
- **Inter (Grotesk):**
  - Corpo da escrita no editor (`bodyMedium` / `bodyLarge`).
  - Rótulos de campos, botões, chips e controles de navegação.
- **Clima do Tema:** Sereno, analógico, íntimo, retro-futurista, silencioso e atemporal.

---

## 4. Materiais e Texturas

1. **Papel Fibrado:** Aplicado como superfície da área de escrita principal e nas fichas do Arquivo. Transmite a sensação tátil de papel artesanal.
2. **Metal Escovado:** Aplicado aos cartões de controle (seletores de retorno, lacre e validade) e contornos da bottom bar.
3. **Vidro Fosco:** Camada intermediária suave com refração verde-oliva.
4. **Madeira Nobre:** Calor orgânico expresso nos tons de tabaco e espresso.
5. **Sombra Suave:** Difusão suave que separa os cartões sem produzir recortes agressivos.

---

## 5. Especificação de Telas

### Início (Escrita e Selamento)
- **Cabeçalho:** Marca `Fio` centralizada com compasso/astrolábio superior em Ouro Oxidado (`#C9A86A`) e lema *"Escreva agora. Guarde no tempo. Suas palavras, no momento certo."*
- **Editor de Escrita:** Card em Papel Creme (`#E7D8BA`), cantos arredondados (`FioRadius.md`), texto em tinta escura de alto contraste e placeholder *"Escreva sua mensagem... O que você deseja guardar para o futuro?"*.
- **Controles Temporais:** Painel em Verde Oliva Escuro com borda fina em Ouro Oxidado / Sálvia, campos de data e hora analógicos.
- **Botão Principal:** `GUARDAR` em Âmbar Dim (`#C98B43`), cantos suaves e texto em marrom profundo/branco quente.

### Arquivo (Fichário do Tempo)
- **Painel de Resumo:** Card "Seu universo" com contadores (universos / fios guardados) e gráfico orbital analógico em ouro e sálvia.
- **Filtros:** Pílulas de seleção *"Todos | Por data | Por universo"*.
- **Lista de Fios:** Cartões em formato de fichas de papel creme vintage, com título da mensagem, tag de universo, data analógica e ícone discreto de cadeado.

### Você (Observatório Pessoal e Memória)
- **Selo Central:** Carimbo circular com diagrama alquímico/geométrico em Ouro Oxidado.
- **Identificação:** Campos discretos de Nome, Sobrenome e E-mail.
- **Métricas:** Card "Seu espaço" com contadores de Universos, Fios guardados e Mensagens.
- **Citação do Tempo:** Placa burocrática *"O tempo não é inimigo. É o guardião do que importa."* acompanhada de carimbo analógico de relógio.
- **Ação:** Botão `EDITAR PERFIL` em verde oliva com moldura nobre.

### Ajustes (Configuração e Privacidade)
- **Categorias:** `APARÊNCIA`, `PRIVACIDADE E DADOS`, `PREFERÊNCIAS`.
- **Linhas de Ajuste:** Ícones de linha fina em ouro oxidado, títulos legíveis, valores atuais e chevrons em sálvia.
- **Bottom Bar:** Barra flutuante integrada com 4 abas em ícones lineares analógicos (**Início**, **Arquivo**, **Você**, **Ajustes**) e iluminação sutil no item selecionado.
