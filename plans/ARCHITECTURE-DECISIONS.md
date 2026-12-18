# ARCHITECTURE DECISIONS & HARVEST LEDGER — ProjetoFio

> **Fonte de autoridade canônica:** [`docs/DECISIONS.md`](../docs/DECISIONS.md) (ADR-001 até ADR-053).  
> Este documento consolida o mapa arquitetural vivo e as decisões de engenharia/harvest da missão `FIO-ASCENSION-001` sem reescrever ou sobrescrever ADRs aceitos.

---

## 1. Pilares Arquiteturais Ativos (Código Verificado)

```text
MainActivity (AppLock + PrivacyCover + FLAG_SECURE release + ACTION_SEND/OPEN_RETURN + SAF)
  └── FioApp (4 abas HorizontalPager: Início · Arquivo · Você · Ajustes; Temas Sereno / Céu Noturno)
        └── FioViewModel (StateFlow único, debounce 700ms + flushDraft onPause, cold-start share merge)
              ├── FioService ─────────────► RoomFioRepository ──► AesGcmContentCipher (AES-256-GCM + Keystore)
              │                                    │                   └── Room Schema 5 (SQLite FK CASCADE/SET NULL)
              ├── LocalSearchService ──────► SearchRepository (read-only, scan-on-demand em memória, Clock injetado)
              ├── TimeReturnsService ──────► TimeReturnEngine (V0 puro temporal) + WorkManager + NotificationGateway
              ├── ImportService ───────────► LocalImportParser (TXT/MD/Generic, SHA-256 dedup, rollback 30d)
              └── ExportCoordinator ───────► AndroidDocumentWriter (SAF explícito, Export v1.0 + SHA-256)
```

---

## 2. Classificação Harvest (`KEEP / ADAPT / DEPEND / REPLACE / DELETE`)

Avaliação técnica aplicada durante `FIO-ASCENSION-001` comparando o Fio contra referências maduras offline-first (Standard Notes, Notesnook, Joplin, Obsidian, SQLite FTS5):

| Mecanismo / Padrão | Origem / Referência | Classificação | Decisão e Justificativa |
|---|---|---|---|
| **Criptografia de conteúdo em repouso (AES-256-GCM + AAD + Keystore)** | Standard Notes / Notesnook / ADR-035 | **KEEP** | Implementação limpa, testada em `AesGcmContentCipherTest` e `AndroidKeystorePersistenceTest`. Sem dependências proprietárias. |
| **Scan-on-demand em memória para busca criptografada (Option A)** | Standard Notes / ADR-040 | **KEEP** | Evita índice FTS5 em texto claro no disco (preserva Invariante I-01). Validado `< 200ms` em 10k notas com early-exit e passe único de normalização. |
| **SQLite FTS5 em disco** | Joplin / Evernote | **DELETE (Rejeitado para V0)** | FTS5 nativo persiste tokens/termos em texto claro no SQLite, violando diretamente Invariante I-01. Só seria cogitável sobre banco integralmente cifrado (SQLCipher) com ADR dedicado. |
| **Recebimento Android `ACTION_SEND` (`text/plain`)** | Obsidian / Joplin / Notesnook | **ADAPT** | Implementado em `7f0c224` (`SharedTextIngress.kt` + `MainActivity` + `FioViewModel`), adaptado ao modelo de privacidade do Fio: respeita `AppLock`/`PrivacyCover`, nunca salva automaticamente, nunca sobrescreve rascunho existente. |
| **Flush imediato de rascunho em `onPause()`** | Padrão offline-first Android | **ADAPT** | Implementado em `7f0c224`: fecha a janela de 700ms do debounce com `withContext(NonCancellable)`, comprovado vivo após `am force-stop`. |
| **Barras de sistema do Tema Sereno** | Material 3 Edge-to-Edge API 35/36 | **REPLACE** | Substituída a regra legada `LightBackground`/`useLightIcons=false` por `SerenoOliveDark` + `useLightIcons=true` (`579d636`), restaurando contraste WCAG AAA na barra de status. |
| **Protótipo semântico híbrido (`HybridSearchService` / RRF k=60)** | Pesquisa M4 / ADR-041 | **KEEP (Isolado)** | Mantido desconectado de produção e de Returns; pronto para avaliação futura em hardware NPU (`FIO-P12`). |
| **Room + KSP + Jetpack Compose + WorkManager + BiometricPrompt** | Android Jetpack oficial | **DEPEND** | Stack madura, Apache 2.0, zero dependências de rede/analytics. |

---

## 3. Decisões Técnicas Reversíveis Registradas em FIO-ASCENSION-001

1. **AD-ASC-01 (Gradle 9.5.0 Verification Metadata):** Adicionados hashes SHA-256 verificados dos 4 artefatos de classpath que bloqueavam o build reproduzível (`91e400f`). Nenhuma dependência nova foi introduzida.
2. **AD-ASC-02 (Zero-Loss Draft Flush):** `FioViewModel.flushDraft()` usa controle `lastPersistedDraft` e `NonCancellable` para fechar a janela de 700ms em `onPause()` sem duplicar escritas nem competir com `saveEntry()`.
3. **AD-ASC-03 (`ACTION_SEND` Privacy-Safe Queue):** Intents `ACTION_SEND` (`text/plain`) são enfileirados em `MainActivity` e só chegam ao `FioViewModel` após resolução do `AppLock`/`PrivacyCover`; em arranque frio, são mesclados sobre o rascunho carregado do disco antes de liberar `loading = false`.
4. **AD-ASC-04 (Archive Search Fidelity):** `ArchiveScreen` passa a compor `ArchiveFilter` com `matchingIds` e exibir `searchHitsCountSummary` + `searchSealedCountSummary` (Invariante I-16), já que `FioApp` usa 4 abas com busca integrada ao Arquivo.
5. **AD-ASC-05 (Sereno System Bars Contrast):** Como `SerenoColors` é um esquema escuro oliva-espresso em qualquer modo do sistema, `resolveSystemBarsConfiguration` sempre entrega `useLightIcons = true` sobre `SerenoOliveDark`.
6. **AD-ASC-06 / ADR-053 (Additive `EntryObservation` Export):** `FioService.export()` serializa observações posteriores (`createdAt ASC, id ASC`) após os exatos `<N>` bytes UTF-8 de `entry.content` em Markdown (`### Observações posteriores`) e Texto Puro (`--- Observações posteriores ---`), incluindo-as no `bodyChecksum` SHA-256 quando presentes e preservando 100% de retrocompatibilidade byte a byte com `fio-export-v1` e `LocalImportParser` (`ae4a32f`).
7. **AD-ASC-07 (SAF Export Reentrancy & Stream Flush):** `ExportCoordinator` usa `AtomicBoolean` liberado em `finally` para impedir gravações SAF concorrentes sem alterar o enum `ExportOutcome`, e `writeToStream` faz `flush()` explícito antes de fechar (`2a437b7`).
8. **AD-ASC-08 (Observation Search, Quoted Exact Phrases & 1-Typo Fallback):** `SearchRepository.loadSearchableObservations()` usa uma única query `INNER JOIN ... WHERE e.deleted_at IS NULL` (nunca expõe lixeira ou notas lacradas); aspas sem pontuação quebradora de cláusula exigem frase contígua; fallback Damerau-Levenshtein distância ≤ 1 (O(L), zero alocações) só roda quando a busca exata retorna 0 hits, sem aspas e com tokens ≥ 5 chars, exibindo sempre trechos verbatim (I-01) (`ce721e5`).
9. **AD-ASC-09 (Calm Local Last-Export Status — K-01/D-5):** `LastExportStore` persiste apenas um `Long` epoch-millis em `SharedPreferences` local quando `ExportOutcome.SUCCESS` ocorre (zero conteúdo, URI ou nome de arquivo), alimentando um aviso factual calmo em `ExportSettingsPage` (`05fa315`).
