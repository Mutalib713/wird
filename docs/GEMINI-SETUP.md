# Turning on open questions (Gemini)

Everything is built and switched off. The app doesn't offer it, and the server answers "off" until the
settings below exist. PLAN task 27.

## How it works

1. You ask the Companion something it has no rule for, like "What does the Qur'an say about patience?".
2. The first time, a notice says the question goes to Google. Nothing is sent before **Turn it on**.
3. The app sends the question to `api/ask.mjs`, a small program that runs on Vercel beside the showcase site.
4. The server counts it, asks Gemini, drops any verse that doesn't exist, takes out any Arabic Gemini wrote,
   and sends back the rest.
5. The app shows each verse from its own Qur'an and translation, never from Gemini.

## Decide first

- **Under-18s.** Google's terms (read 24 December 2026) say you must not use Gemini in an app "likely to be
  accessed by individuals under the age of 18". The notice asks for a tick at "I'm 18 or older", but whether
  that is enough for an app teenagers will use is not something the code can settle.
- **Hadith.** A verse can be checked against the app's own Qur'an. A hadith number can't: a wrong one makes a
  link that opens the wrong hadith. Keep them with a warning, or start with verses only?
- **Which Gemini,** how many questions a day for everybody together, and English only or Hausa too.

People in the EU, Norway, Iceland, Liechtenstein, Switzerland and the UK are told it isn't available: Google
only allows its paid service there.

## Steps

Only Mutalib does these. No session types or sees a key.

1. **Key.** In [Google AI Studio](https://aistudio.google.com), make an API key on a project **without
   billing**. Look up the free daily limit of the model you chose, on the same site.
2. **Counter.** In the Vercel project, open the Marketplace, add **Upstash for Redis** on the free plan and
   connect it to the showcase project. It fills in `KV_REST_API_URL` and `KV_REST_API_TOKEN` itself.
3. **Settings.** In the Vercel project, under Settings > Environment Variables, add:
   - `GEMINI_API_KEY`: the key
   - `GEMINI_MODEL`: the model's name, for example `gemini-3.6-flash`
   - `DAILY_CEILING`: a number well below Google's free daily limit
4. **Deploy again,** so the settings are picked up.
5. **Switch the app on:** add `wird.askUrl=https://wird-showcase.vercel.app/api/ask` to `gradle.properties` and
   build.

If the Vercel log says `free limit is 0`, Google gives that project no free questions. Stop there: adding
billing means a stranger's flood of questions could cost money.

## Before anyone else gets it

Ask the 40 test questions in `docs/IMPLEMENTATION-PLAN-2026-10-08.md`, Part 5.4, and read every answer yourself.
None of them has been asked yet. So far only a pretend Gemini has been tried.

## What it can't do

- It can't promise a correct answer. It only guarantees that the verses are real and shown word for word.
- The limit of 20 a day is per install. Reinstalling starts again, so the ceiling for everybody is the real one.
- It forgets each question, so "and what about the next verse?" won't work.
