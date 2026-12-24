# Open questions

Things a session hit that need Mutalib's decision rather than a guess. Rewritten 2026-10-04; the
August list was mostly settled (task 11 deleted, the companion's engine decided, the icon made).
Settled 2026-10-07: word search keeps its 911 KB, Gumi's broken Ƙ/Ɗ/Ɓ are fixed, the Gemini
server runs on Vercel.

## Needs a decision

- **The new onboarding, four items.** Quick start from An-Nās instead of An-Naba'; "which way"
  and "where to start" on one screen; the splash button "See how Wird works"; the phone's own
  fonts instead of Literata and Amiri. Details at the end of
  [design-source/onboarding/IMPLEMENT.md](../design-source/onboarding/IMPLEMENT.md).
- **What Gumi's 59:23 means by "Mai t஛astãwa".** A Tamil letter sits inside the word in
  Quran.com's file and in the fawazahmed0 copy. It is left as published (PROFILE § 5z) until
  someone who reads Hausa, or a printed Gumi, says which letter belongs there.
- **Dark mode for the new onboarding.** Not designed. The brief says to build the light version
  only for now.
- **Release signing.** The app is still signed with the debug key, and the showcase site offers a
  debug build. A real key is a one-way door: lose it and the app can never be updated in place.
- **Task 17, tester feedback.** The showcase is live, with the feedback form removed. How testers
  should reach him is his call.
- **Task 23, WhatsApp for himself.** Needs his Meta developer console setup. ⚠ Never link his
  personal number to an unofficial gateway.

- **Earlier designs still in the code.** About 3,400 lines draw things no screen shows any more: the old
  Home cards (`ui/OldHomeCards.kt`), `AtmosphericHeader.kt`, `FloatingIslandDock.kt`, `SurahsTab.kt`, the
  old About pop-up and overflow menu, and `PaletteTokens`. Delete them, or keep them for reference? Git
  history keeps them either way.
- **Faint icons in dark mode.** The green icons in round circles (Home, Qur'an, Settings, Wird) are
  `#397150` on `#1E483A`, a contrast of 1.8 to 1; 3 to 1 is the usual minimum for icons. Two colours already
  in the palette would do: the soft grey-green `#8FA597` (3.9 to 1) or the light ink `#E4E9E5` (8.4 to 1).
- **Downloading whole sūrahs for offline listening.** The button claimed to do it and didn't, so it is gone.
  Audio kept on the phone stops at about 50 MB a voice, and the whole Qur'an is about 650 MB. Is it worth
  building, and with what limit?

## Only a real phone can answer

- **The fixes of 24 December** (docs/CODE-REVIEW-2026-10-07.md, "Where it stands"). They work on the
  emulator, which had no sound. On the phone: listen to a range, then record while the reciter plays and
  check only your own voice was kept.
- **Task 14:** how accurate Recite & Review is, recited in his voice, in his room.
- **Tasks 10 and 15:** whether reminders and the widget survive overnight on a Tecno, Infinix or
  itel phone. The emulator proves only the easy case.
- **Reminders for several tracks at once,** firing on the Pixel.
- **Madrasa order (§ 5bf)** over real days: unit tests replay the whole mushaf, and one day was
  checked on the emulator.
