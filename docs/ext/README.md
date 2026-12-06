# External hardware documentation

Manufacturer documents about the FCC central unit, the Selectrix bus and the decoders. They are **not** part of this
repository (`docs/ext/*.pdf` is git-ignored), download them from the sources below into this folder. The `hardware-docs`
skill (`.claude/skills/hardware-docs/SKILL.md`) explains how to find things in them.

All documents are published by Doehler & Haass, see the download area https://doehler-haass.de/cms/pages/downloads.php
(sub pages: `downloads/digitalsystem.php`, `downloads/digitalsystem/archiv.php`, `downloads/fahrzeugdecoder.php`).

| File name                     | Content                                                                | Download                                                                          |
|-------------------------------|------------------------------------------------------------------------|-----------------------------------------------------------------------------------|
| `FCC_Interface_Doku.pdf`      | USB/serial interface protocol of the FCC (archive, edition 20.08.2011) | https://doehler-haass.de/cms/media/pdf/FCC_Interface_Doku.pdf?dh_download=1       |
| `FCC_Bedienungsanleitung.pdf` | FCC user manual (archive, version 03/2014)                             | https://doehler-haass.de/cms/media/pdf2/FCC_Bedienungsanleitung.pdf?dh_download=1 |
| `BM_Bedienungsanleitung.pdf`  | 8-fold occupancy detector (BM) (archive, version 1.01 of 16.05.2012)   | https://doehler-haass.de/cms/media/pdf2/BM_Bedienungsanleitung.pdf?dh_download=1  |
| `DH05C_DH10C_DH16A.pdf`       | Vehicle decoders DH05C ... FH22A (edition 01/2026)                     | https://doehler-haass.de/cms/media/pdf/DH05C_DH10C_DH16A.pdf?dh_download=1        |

Download all (from the repository root):

```bash
cd docs/ext
base=https://doehler-haass.de/cms/media
curl -L -o FCC_Interface_Doku.pdf "$base/pdf/FCC_Interface_Doku.pdf?dh_download=1"
curl -L -o FCC_Bedienungsanleitung.pdf "$base/pdf2/FCC_Bedienungsanleitung.pdf?dh_download=1"
curl -L -o BM_Bedienungsanleitung.pdf "$base/pdf2/BM_Bedienungsanleitung.pdf?dh_download=1"
curl -L -o DH05C_DH10C_DH16A.pdf "$base/pdf/DH05C_DH10C_DH16A.pdf?dh_download=1"
```

Notes:

- The facts and page numbers in the `hardware-docs` skill were checked against the editions listed above. The
  interface documentation (29 pages, firmware >= 1.05) of 20.08.2011 has the same programming chapter and page numbers
  as the earlier edition of 4 March 2011, only other chapters were reworded. For other editions search for the
  headings instead of relying on page numbers.
- D&H writes on the site that current versions of the interface documentation are not published, contact the company
  for newer ones.
- The Businterface document (`Businterface_v1-2008_13_Feb_11.pdf`, Modellbahn Digital Peter Staerz,
  www.firma-staerz.de) is a third party document and not offered by D&H.
- Other D&H documents of the download area (programmer, feedback module RM, older decoders in the archive) can be put
  into this folder too, the files are ignored by git.
