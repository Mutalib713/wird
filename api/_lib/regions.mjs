/*
 * Google's terms allow only its paid service for users in the European Economic Area, Switzerland and the
 * United Kingdom. Wird uses the free one, so those countries get "not available where you are".
 * https://ai.google.dev/gemini-api/terms, read 24 December 2026.
 */
const PAID_ONLY = new Set(
  ('AT BE BG HR CY CZ DK EE FI FR DE GR HU IE IT LV LT LU MT NL PL PT RO SK SI ES SE ' + // EU
    'IS LI NO ' + // the rest of the EEA
    'CH GB').split(' '),
)

/** Vercel says which country a request came from. An unknown one is served. */
export const canServe = (country) => !PAID_ONLY.has(country)
