# FIO-P05 — DST real na janela de devolução (spring-forward e fall-back)

**Status:** READY  
**Type:** device/test  
**Context:** SMALL (4 files)  
**Branch:** `antigravity/sereno-deep-refinement-v1`  

## READ FIRST

- `docs/atlas/TIME-MAP.md` (regras temporais, lacuna G-08 / E5)
- `docs/07-RETURNS-ENGINE.md` (especificação do motor de devoluções e quiet hours)
- `app/mobile/src/main/java/com/projetofio/app/domain/TimeReturnEngine.kt`
- `app/mobile/src/test/java/com/projetofio/app/domain/EngineTortureTest.kt`

## OPTIONAL

- `app/mobile/src/test/java/com/projetofio/app/domain/TimeReturnEngineTest.kt`
- `docs/atlas/KNOWLEDGE-GAPS.md` (gap G-08)
- `plans/DATA-TORTURE-MATRIX.md` (campanhas 2 e 9)

## DO NOT READ FOR THIS TASK

Busca lexical/semântica, ativos visuais Sereno, esquemas de banco Room, importação e exportação SAF.

## FILES EXPECTED TO CHANGE

- `packets/FIO-P05.md` (este context pack)
- `packets/INDEX.md` (promoção de FIO-P05 para READY)
- `app/mobile/src/test/java/com/projetofio/app/domain/EngineTortureTest.kt` (asserções de limite temporal para o salto 02:00→03:00 e janela de 24h)

## TESTS TO RUN

```powershell
cd app
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.domain.EngineTortureTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --tests "com.projetofio.app.domain.TimeReturnEngineTest" --offline
.\gradlew.bat :mobile:testDebugUnitTest --offline
```

## Objective

Formalizar o contrato e os critérios de validação para transições de horário de verão (Daylight Saving Time - DST spring-forward e fall-back) no motor de devoluções, garantindo que notificações nunca ocorram durante horas de repouso (quiet hours), que a janela de devolução seja tratada com precisão pela `java.time` sem exceções (`DateTimeException`), e definindo o roteiro para validação final em aparelho/emulador (device gate E5 / G-08).

## Contract

- Respeitar rigorosamente os invariantes I-05 (local-first/offline) e I-21 a I-32 (motor de devolução temporal determinístico e quiet hours).
- **Spring-Forward (salto adiante / hora inexistente):** Em fusos como `America/New_York` (março) onde 02:00 salta para 03:00, nenhum instante de entrega gerado pode ser inválido. Se o horário limite de quiet hours incidir sobre a hora inexistente, `ZonedDateTime.of` deve resolver deterministicamente para o primeiro instante civil válido após o salto.
- **Fall-Back (retorno / hora ambígua):** Em transições de outono onde 01:00 a 02:00 ocorre duas vezes, o cálculo de quiet hours e delivery não deve produzir instantes duplicados ou violar a janela permitida.
- **Janela de oportunidade:** `windowEnd` é calculado como `deliveryAt.plus(24, ChronoUnit.HOURS)`. Em dias de 23 ou 25 horas, a duração física de 86.400 segundos é preservada na camada de instante (`Instant`).
- **Escopo negativo:** NÃO implementar ajustes manuais de offset ou tabelas de fuso caseiras no código Kotlin; confiar na biblioteca padrão `java.time` (IANA TZDB).

## Protocolo para Execução no Aparelho / Emulador (Device Gate)

Para execução com aparelho físico ou AVD Android (`Fio_API_36_Primary` ou `Fio_API26`):

1. **Configurar fuso no dispositivo:**
   ```bash
   adb shell service call alarm 3 s16 "America/New_York"
   ```
2. **Ajustar relógio para a véspera do salto de primavera:**
   Configurar data para sábado de março anterior à transição (ex: 2027-03-13 23:50:00).
3. **Disparar reconciliação do motor de devoluções via WorkManager:**
   Observar que o agendamento de notificação ocorre dentro da janela permitida e que a notificação dispara normalmente sem travamentos quando o relógio do sistema atravessa as 02:00→03:00.
4. **Verificar log de integridade:**
   Garantir ausência de qualquer `DateTimeException` ou travamento de alarme.

## Acceptance

1. Context pack formalizado e referenciado em `packets/INDEX.md`.
2. Asserções rigorosas de spring-forward às 02:30 em dia de transição incorporadas na suite de testes unitários.
3. Suíte de testes unitários permanece 100% verde (>= 165 testes).
4. Procedimento de device gate documentado para execução com hardware.

## Risks and stop conditions

- **Parar imediatamente** se for proposta qualquer manipulação direta de offsets manuais fora da API padrão `java.time`.
- Manter o status como `READY` para engenharia/testes locais, e documentar o gate de hardware pendente para encerramento completo.

## Evidence log

| Date | Evidence | Output |
|---|---|---|
| 2026-09-26 | `EngineTortureTest.kt` & `TimeReturnEngineTest.kt` | Validação de transições de salto e sobreposição de DST e resolução de hora civil em fusos com gap |
