# Open questions

Things a session hit that need Mutalib's decision rather than a guess. Rewritten 2026-10-04; the
August list was mostly settled (task 11 deleted, the companion's engine decided, the icon made).
Settled 2026-10-07: word search keeps its 911 KB, Gumi's broken Ƙ/Ɗ/Ɓ are fixed, the Gemini
server runs on Vercel.

## Needs a decision

- **Gemini and under-18s.** Google's terms forbid using Gemini in an app that under-18s are likely to use.
  The notice asks for a tick at "I'm 18 or older". Is that enough for Wird, or should Gemini stay off?
- **Gemini, the rest.** Hadith with a warning, or verses only (a hadith number can't be checked)? Which
  model, how many questions a day for everybody together, and English only or Hausa too? A "Report this
  answer" button isn't built: where should reports go? Then the steps in docs/GEMINI-SETUP.md.
- **What Gumi's 59:23 means by "Mai t஛astãwa".** A Tamil letter sits inside the word in
  Quran.com's file and in the fawazahmed0 copy. It is left as published (PROFILE § 5z) until
  someone who reads Hausa, or a printed Gumi, says which letter belongs there.
- **Release signing.** The app is still signed with the debug key, and the showcase site offers a
  debug build. A real key is a one-way door: lose it and the app can never be updated in place.
- **Task 17, tester feedback.** The showcase is live, with the feedback form removed. How testers
  should reach him is his call.
- **Task 23, WhatsApp for himself.** Needs his Meta developer console setup. ⚠ Never link his
  personal number to an unofficial gateway.

- **The percentage on a track's overview** (Wird tab). On 19 August he asked for the percentage to finish
  the *sūrah*, because starting at page 442 read 73% on day one (PROFILE § 5au). The new look's card shows
  the whole Qur'an again. Go back to the sūrah, or keep it as the new look has it?

- **The look: his mocks or the app?** On 24 December he said the app doesn't match his mocks. Compared with
  `design-source/new-look/proto-shots/` (7 and 8 October), the layouts match but these don't:
  - Home: a streak with a flame instead of "5 days read", one chip instead of two. (The header picture is
    settled: he chose the lake the same day, PROFILE § 5bm.)
  - The tab bar floats over the page; in the mock it is fixed to the bottom.
  - Companion suggests questions it can't answer yet; the mock lists what works offline.
  - Settings has more on it than the mock, and its boxes (daily amount, track editor, verse picker, reminders)
    still have the look from before October.
  The floating bar and the flame came in later, on 7 and 9 October. Which wins, and is there a newer mock?
- **Two pictures in the prototype have no known source:** `header_day.webp` and `header_sunset.webp` in
  `design-source/new-look/prototype/img/`. The app stopped using them on 24 December, but the repo is public.
  Where did they come from, or should they be deleted?

## Only a real phone can answer

- **The fixes of 24 December** (docs/CODE-REVIEW-2026-10-07.md, "Where it stands"). They work on the
  emulator, which had no sound. On the phone: listen to a range, then record while the reciter plays and
  check only your own voice was kept.
- **Saved sūrahs.** Save one, turn on flight mode and listen to it.
- **Task 14:** how accurate Recite & Review is, recited in his voice, in his room.
- **Tasks 10 and 15:** whether reminders and the widget survive overnight on a Tecno, Infinix or
  itel phone. The emulator proves only the easy case.
- **Reminders for several tracks at once,** firing on the Pixel.
- **Madrasa order (§ 5bf)** over real days: unit tests replay the whole mushaf, and one day was
  checked on the emulator.
