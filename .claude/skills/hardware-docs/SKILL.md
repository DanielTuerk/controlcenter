---
name: hardware-docs
description: Look up the FCC interface protocol, the Selectrix bus and the Doehler & Haass decoder/occupancy detector specs in docs/ext before implementing, changing or debugging anything that talks to the hardware (serial commands, decoder programming SX1/SX2/DCC/MM, bus channels, feedback blocks). Use it instead of guessing bytes, bit layouts or value ranges.
---

# Hardware documentation (FCC, Selectrix, decoders)

**Rule: look it up, don't guess.** Command bytes, bit layouts and value ranges come from the manufacturer documents
below, never from assumptions, naming patterns (`0xC1`/`0xC9` do *not* imply `0xC3`/`0xCB` for the next feature) or
trial and error against the real central unit. If a document doesn't answer the question, say so and ask the user
before sending unknown commands to the hardware. Writing to a decoder can overwrite its settings.

Protocol knowledge belongs into `selectrix4java` (sibling repo `../selectrix4java`, typed API), not into ControlCenter.

## Documents (`docs/ext/`)

The PDFs are not in git (git-ignored). If `docs/ext/*.pdf` is missing, download them first with the commands and links
in `docs/ext/README.md` (source: https://doehler-haass.de/cms/pages/downloads.php). The facts and page numbers below
were checked against the editions listed in that README (interface doc of 20.08.2011, decoder manual 01/2026). If you
use another edition, search for the headings instead of trusting page numbers.

| File                                 | Content                                                                                 | Key pages (PDF)                                                                                                                 |
|--------------------------------------|-----------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------|
| `FCC_Interface_Doku.pdf`             | USB/serial interface protocol of the FCC central unit (firmware >= 1.05), 29 pages      | rail voltage 7, SX1 channel read/write 8, register SX2/DCC/MM loco 9, block query 14, programming track 21-25, system format 26 |
| `DH05C_DH10C_DH16A.pdf`              | Doehler & Haass vehicle decoder manual, 116 pages, German                               | SX1 chapter 11 on 59-61, DCC chapter 12 from 63, parameter list SX2 14.2.1 on 86                                                |
| `FCC_Bedienungsanleitung.pdf`        | FCC user manual 03/2014, 7 pages (technical data, supported formats and address ranges) |                                                                                                                                 |
| `BM_Bedienungsanleitung.pdf`         | D&H 8-fold occupancy detector (BM), version 1.01, 11 pages, loco number feedback        |                                                                                                                                 |
| `Businterface_v1-2008_13_Feb_11.pdf` | Staerz bus interface (RS232) for the Selectrix bus, third party, not on the D&H site    |                                                                                                                                 |

The files are in German.

## How to read them

Only `pdftotext` (poppler) is available, there is **no** page renderer (`pdftoppm` is missing, the Read tool can't
show PDF pages). The text is Latin-1.

```bash
# whole document as text, keep the layout (good for the interface doc)
pdftotext -layout docs/ext/FCC_Interface_Doku.pdf - | iconv -f latin1 -t utf-8 > "$TMP/fcc.txt"
# single pages, content-stream order (use this when a table is garbled by -layout, e.g. decoder settings tables)
pdftotext -f 60 -l 61 -raw docs/ext/DH05C_DH10C_DH16A.pdf - | iconv -f latin1 -t utf-8
```

Write the extracted text to the scratchpad directory, then `grep -n` it, e.g. `grep -nE 'Vom PC|Zum PC' fcc.txt`.
The interface doc describes every command as `Vom PC:` (command, 5 bytes) and `Zum PC:` (reply, 3 bytes).

## Verified facts: FCC programming track (interface doc p. 21-25)

Commands are 5 bytes, replies 3 bytes. Error reply is always `0xFF 0xFF 0xFF`, success of a write is `0x00 0x00 0x00`.

| Action                       | Command               | Success reply |
|------------------------------|-----------------------|---------------|
| read SX1 decoder (base)      | `83 C1 00 00 00`      | `02 AS VAI`   |
| write SX1 decoder (base)     | `83 C9 AS VAI 00`     | `00 00 00`    |
| read SX1 extended            | `83 C7 00 00 00`      | `02 00 PAR`   |
| write SX1 extended           | `83 CF 80 PAR 00`     | `00 00 00`    |
| read SX2 parameter           | `83 C2 High Low 00`   | `01 Wert 00`  |
| write SX2 parameter          | `83 CA High Low Wert` | `00 00 00`    |
| read DCC CV                  | `83 C6 High Low 00`   | `01 Wert 00`  |
| write DCC CV                 | `83 CE High Low Wert` | `00 00 00`    |
| guess MM address (very slow) | `83 C3 00 00 00`      | `01 Wert 00`  |
| write MM (very slow)         | `83 CB High Low Wert` | `00 00 00`    |
| leave programmer mode        | `83 00 00 00 00`      | `00 00 00`    |

- High = thousands and hundreds digit of the parameter/CV number, Low = tens and ones (decimal, 1234 -> 12, 34).
- The programmer mode is built up automatically by the first command and **stays active** until it is left
  explicitly. It pauses the normal driving operation, so it must always be left again.
- MM decoders can't be read at all, only written (or the address guessed).
- Other commands in the doc: rail voltage on/off (p. 7), read/write SX1 channel (p. 8), register/unregister
  SX2/DCC/MM locos and driving (p. 9-13), block query of both bus systems (p. 14 ff), POM (p. 18-21),
  system format switch `83 A0 ...` and firmware version query `81` (p. 26), FAQ (p. 27 ff).

## Verified facts: D&H decoder (decoder manual chapter 11, p. 59-61)

Base settings (`AS`, `VAI` bytes): address 1-111 (default 01), vmax 1-7 (5), acceleration/braking AFB 1-7 (3),
pulse width 1-4 (2), signal stop section 1- or 2-part (1-part). Factory settings: `01-532`.

- AS: bit 0-6 address, bit 7 two-part stop. VAI: bit 0-2 vmax, bit 3-5 AFB, bit 6-7 pulse width - 1.

Extended settings ("00=VAI", the digits V, A, I), `PAR` has the same bit layout as the VAI byte (bit 0-2 V, bit 3-5 A,
bit 6-7 I - 1). The doc names the three digits, it doesn't print the bit layout of `PAR`
itself: the layout is inferred from the identical notation. Factory settings V=4, A=1, I=3 -> `PAR` = `0x8C`.

- **V** swapped connections, 0-7 (default 4): 1 = motor, 2 = light, 4 = rail (sum of the swapped ones).
- **A** AFB and auxiliary channel (ZK, address = loco address + 1), 1-7 (default 1):
  1 no ZK, with AFB / 2 no ZK, without AFB / 3 ZK without function mapping, AFB / 4 same, no AFB /
  5 ZK with function mapping, AFB / 6 same, no AFB / 7 function mapping without ZK (AFB only).
- **I** motor control variant, 1-4 (default 3): 1 = by parameter 56 ff, 2 = hard, 3 = soft, 4 = very soft.
  Variant 4 and pulse width 1 are recommended for coreless motors.
- **Reading and writing the extended settings overwrites the base settings** of the decoder (a behavior of the D&H
  decoder itself, stated in its manual, not of the FCC or the bus). Always write the base
  settings again afterwards.
- Motor swap, variant and pulse width are not relevant for FH05B/FH16A/FH18A/FH22A. PD05A/PD06A don't support SX1
  programming (use SX2 parameters).
- SX1 programming: disconnect a SUSI module powered via VS during programming. "Lesefehler" (read error) -> check
  wiring and programming track connection, don't run the loco.

SX2 parameters: list in 14.2.1 (p. 86 ff). Parameters 101-106 are the read-only identification, writing 101 resets the
decoder.

## Where it is implemented

`selectrix4java`, package `...selectrix4java.device`: `FccSx1Programmer`, `FccSx2Programmer` (commands),
`Sx1Codec` (bit layouts), `Sx1Decoder`, `Sx1ExtendedDecoder` (typed settings), `FirmwareVersion` (query `0x81`,
`Programmer.readFirmwareVersion()`), `FccProtocol` (reply checks),
`test/TestDevice` (simulated central unit, needs the same commands). ControlCenter only maps them in
`TrainProgrammerService` and the `api/train/programmer` DTOs.

## Adding a hardware feature

1. Find the command and field layout in the documents above, note the page.
2. Implement it in `selectrix4java` (typed API, range checks before anything is sent, javadoc with the manual's
   wording), extend `TestDevice` and add tests with the exact command bytes from the doc.
3. `./mvnw install -DskipTests` in `selectrix4java`, then restart the ControlCenter backend (a changed dependency isn't
   hot-reloaded in dev mode).
4. Only then map it in ControlCenter (service, DTO), run `/regen-api`, adapt the frontend.
5. Mention in the javadoc/UI what the documents warn about (e.g. overwritten base settings).
6. Let the user test against the real FCC (COM port) and compare with the documented factory values.
