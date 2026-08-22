# FIO-COSMIC-HOME-COMPOSITION-FIX-01 — Relatório de Correção de Composição da Home Cósmica

**Data:** 22 de agosto de 2026  
**Branch de Trabalho:** `antigravity/cosmic-home-composition-fix-v1`  
**Base Funcional:** `antigravity/cosmic-home-polish-v2` / `antigravity/product-dogfood-v1`  
**Status do Veredito:** `APPROVED_COMPOSITION_POLISH` (Composição Calma, Intencional e Misteriosa)

---

## 1. Contexto

A direção visual e os materiais da Home no tema Céu Noturno (vidro fumê espelhado, ouro suave, cápsula flutuante de navegação e controles temporais) foram validados com sucesso. No entanto, a densidade e o posicionamento de certos ornamentos (pirâmide, astrolábio e observatório) haviam ultrapassado o papel de *camada atmosférica*, gerando sobreposições pontuais e competição com elementos interativos (como o botão Guardar e os chips de Lacre/Validade).

Esta missão teve como objetivo único e estrito **devolver os ornamentos ao seu papel de atmosfera arqueo-celestial sutil, misteriosa e contemplativa**, sem alterar nenhuma linha de regra funcional, Room, criptografia ou navegação.

---

## 2. Diagnóstico Visual

| Elemento | Diagnóstico Inicial | Causa do Ruído |
| :--- | :--- | :--- |
| **Astrolábio no Botão Guardar** | Parecia um "adesivo/carimbo" colado no canto do botão. | Estava desenhado dentro do container do próprio botão, competindo com a leitura e clique. |
| **Pirâmide Escalonada** | Muito grande e nítida; colidia com o chip "Validade..." e a borda do Guardar. | Escala excessiva (148dp), opacidade alta (0.28f) e estrela radiante muito evidente no cume. |
| **Observatório** | Competia com a pirâmide e o astrolábio na metade inferior da tela. | Densidade excessiva de símbolos na mesma zona de interação. |
| **Topo / Constelações** | Sobreposição de astrolábio desenhado em cima das constelações naturais. | Duplicação de elementos gráficos na parte superior direita. |

---

## 3. Ajustes Realizados (Escala, Opacidade, Posição e Recorte)

1. **Botão Guardar — Protagonismo e Respiração:**
   - **Remoção total do ornamento de astrolábio de dentro do botão:** O botão Guardar agora respira livremente em formato de cápsula de vidro fumê elegante, com borda dourada nítida e tipografia impecável.
2. **Pirâmide Escalonada — Vestígio Arqueológico Periférico:**
   - **Escala:** Reduzida de 148dp para **110dp**.
   - **Opacidade:** Reduzida de 0.28f para **0.10f** (traços ultra-finos, discretos e suaves).
   - **Posicionamento e Recorte:** Empurrada para a extrema borda inferior direita (`offset(x = 18.dp, bottom = 35.dp)`), ficando **parcialmente cortada pela borda da tela**.
   - **Cume Suavizado:** A estrela radiante chamativa no ápice foi substituída por um ponto discreto e elegante, eliminando qualquer colisão com o chip "Validade...".
3. **Observatório — Sugestão Visual Sutil:**
   - **Escala:** Reduzida de 125dp para **95dp**.
   - **Opacidade:** Reduzida de 0.22f para **0.08f**.
   - **Recorte:** Empurrado para a extrema borda inferior esquerda (`offset(x = -16.dp, bottom = 35.dp)`), parcialmente fora do campo visível.
4. **Topo Celeste — Céu Noturno Suave:**
   - Removido o astrolábio duplicado no topo direito, preservando apenas as constelações naturais com transparência controlada (`alpha = 0.10f`).

---

## 4. Hierarquia Visual Validada

A Home agora reforça estritamente a sequência cognitiva canônica do Fio:
1. **Marca Fio** (Título sereno e subtítulo em ouro)
2. **Pergunta Prompt** (*"O que está passando pela sua cabeça hoje?"*)
3. **Área de Escrita (Editor)** — PROTAGONISTA ABSOLUTO (vidro fumê calmo e espaçoso)
4. **Controle Temporal** (*"Pode voltar · Algum dia"*)
5. **Lacre e Validade** (*"Lacrar..."* e *"Validade..."*)
6. **Guardar** (Cápsula translúcida nítida e responsiva)
7. **Navegação Inferior Flutuante** (*Início / Arquivo / Ajustes*)

---

## 5. Evidências Visuais e Loop de Refinamento

Evidências preservadas em `plans/evidence/FIO-COSMIC-HOME-COMPOSITION-FIX-01/`:

| Arquivo | Descrição |
| :--- | :--- |
| `before.png` | Estado inicial com pirâmide/astrolábio densos e colidindo com controles. |
| `cycle1.png` | Ciclo 1: remoção do astrolábio do Guardar, pirâmide e observatório recortados e suavizados. |
| `final.png` | Composição final validada (com texto em digitação e Guardar ativo iluminado). |
| `sereno-regression.png` | Verificação do Tema Sereno (papel claro, layout canônico 100% preservado). |

---

## 6. Regressão do Tema Sereno
- O Tema Sereno permanece **100% inalterado** (fundo pergaminho claro, tipografia escura clássica, chips e botões padrão do Material Design). Zero vazamentos de estilos cósmicos para o tema claro.

---

## 7. Resultados de Testes Automatizados

- **Testes Unitários (`testDebugUnitTest`):** **159 / 159 verdes** (100% aprovação).
- **Testes Instrumentados no Emulador (`connectedDebugAndroidTest` no AVD):** **35 / 35 verdes** (100% aprovação).
- **Total:** **194 / 194 testes automatizados verdes**.

---

## 8. Veredito Final

- **O que foi reduzido:** Ruído visual periférico, opacidade de linhas, duplicidade de astrolábios e brilho do topo da pirâmide.
- **O que foi preservado:** Toda a base funcional, todas as regras de dados, vidro fumê do editor, botões de lacre/validade e barra flutuante.
- **O que melhorou:** A tela agora transmite mistério, silêncio e calma contemplativa. O ato de escrever é o centro indiscutível da experiência.