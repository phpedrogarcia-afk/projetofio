# FIO-EMAIL-CAPSULE-SPEC: Cápsulas do Tempo por E-mail (Futuro / Isolado)

**Status:** ESPECIFICAÇÃO DE DESIGN / PESQUISA (NÃO IMPLEMENTADO EM PRODUÇÃO V1)  
**Data:** 22 de Agosto de 2026  
**Contexto:** Missão `FIO-PRODUCT-COMPLETION-01`

---

## 1. Visão Geral

O envio de uma "cápsula temporal" para o próprio e-mail (ou para um terceiro de confiança) no futuro é uma extensão natural do princípio do Fio: *re-encontrar suas palavras exatas em outro momento da vida*.

Contudo, como o Fio é um aplicativo estritamente **local-first, sem conta de usuário e sem servidores intermediários com acesso ao texto**, o design de e-mail precisa preservar integralmente esses princípios de privacidade e criptografia.

---

## 2. Invariantes de Privacidade e Segurança

1. **Zero Servidor Central de Texto:** O backend de envio nunca deve receber, armazenar ou intermediar texto em claro (plaintext) nem metadados autobiográficos do usuário.
2. **Criptografia de Ponta a Ponta na Origem (E2EE):**
   - O payload da carta/cápsula é cifrado localmente no dispositivo (AES-256-GCM) antes de qualquer agendamento de saída.
   - Opcionalmente, pode ser gerado um envelope cifrado com chave derivada de senha (PBKDF2/Argon2id) que apenas o destinatário conhece.
3. **Agendamento Local vs Agendamento Descentralizado:**
   - **Opção A (Local-First Scheduling via WorkManager / Notificação):** O app guarda o envio agendado e, na data definida, aciona a intent de e-mail nativa do dispositivo (`mailto:` ou API cliente do usuário) com a devida confirmação física.
   - **Opção B (Serviço de Relé Cego Criptografado):** Caso o usuário deseje entrega mesmo com app desinstalado, o servidor relé recebe apenas um envelope cifrado opaco (`ciphertext`, `nonce`, `recipient_email_hash`, `delivery_timestamp`), sem chaves nem conteúdo. Na data, dispara o e-mail contendo o arquivo HTML/cifrado auto-descriptografável com a senha que o usuário memorizou.

---

## 3. Modelo de Dados da Cápsula Futura

```kotlin
data class EmailCapsuleDraft(
    val id: String,
    val entryId: String,
    val recipientEmail: String,
    val deliverAt: Instant,
    val encryptedPayload: ByteArray,
    val iv: ByteArray,
    val status: CapsuleStatus, // DRAFT, SCHEDULED_LOCAL, SENT, CANCELLED
    val createdAt: Instant,
)
```

---

## 4. Próximos Passos para Ativação Futura

- Submeter ADR formal quando for decidida a infraestrutura de relé cego ou intenção de envio pelo cliente local.
- Manter o ecossistema offline atual intacto.
