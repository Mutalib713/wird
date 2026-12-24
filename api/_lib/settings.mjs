/*
 * What Mutalib sets on Vercel (Project > Settings > Environment Variables). None of it is in this repo.
 *
 *   GEMINI_API_KEY    from Google AI Studio, on a project without billing
 *   GEMINI_MODEL      which Gemini answers
 *   DAILY_CEILING     questions a day for everybody together, below Google's own free limit
 *   KV_REST_API_URL, KV_REST_API_TOKEN    where the questions are counted (Upstash Redis fills these in)
 */

/** Questions a day for one phone. PLAN task 27: the 21st is refused. */
export const PER_PHONE = 20

/** Null until every setting is there: a half-finished setup must not reach Google uncounted. */
export function readSettings(env) {
  const settings = {
    key: env.GEMINI_API_KEY,
    model: env.GEMINI_MODEL,
    ceiling: Number(env.DAILY_CEILING),
    counterUrl: env.KV_REST_API_URL,
    counterToken: env.KV_REST_API_TOKEN,
  }
  return Object.values(settings).every(Boolean) ? settings : null
}
