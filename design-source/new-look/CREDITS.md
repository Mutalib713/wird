# Credits for the new-look prototype

## Header photos

The app itself has no photos in it since 24 December 2026: its lake is painted by `design-source/lake/paint_lake.py`.
These are only for the prototype in this folder.

The two portrait photos show the Ghana National Mosque in Kawukudi, Accra. Both are under
[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0). They were cropped to 780 × 1040 and saved as
WebP. Those edited copies are under the same licence.

| File | Photographer | Source |
|---|---|---|
| `prototype/img/welcome_sunset.webp` (portrait crop, first-time welcome) | Warmglow | [Ghana National Mosque front view after sunset.jpg](https://commons.wikimedia.org/wiki/File:Ghana_National_Mosque_front_view_after_sunset.jpg) |
| `prototype/img/ready_day.webp` (portrait crop, first-time ready screen) | Amuzujoe | [National Mosque of Ghana1.jpg](https://commons.wikimedia.org/wiki/File:National_Mosque_of_Ghana1.jpg) |

`prototype/img/header_day.webp` and `prototype/img/header_sunset.webp` are not photos of that mosque. They replaced
the two above on 7 October 2026 (`e4ce8f3`), and nobody wrote down where they came from.

## Fonts

Literata, Roboto and Noto Naskh Arabic, from Google Fonts, under the SIL Open Font Licence
(Roboto: Apache 2.0 or OFL).

## Text

The prototype reads all sūrah names, juz' pages and verse text from `prototype/data.js`. That file
was generated from the app's own `SurahIndex.kt`, `assets/arabic` and `assets/translations/20`
(Saheeh International). The Arabic sūrah names come from Quran.com's chapter list. None of it
was typed by hand.
