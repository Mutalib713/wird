/*
 * One question to Gemini, through Google's Interactions API.
 * https://ai.google.dev/gemini-api/docs/interactions-overview, read 24 December 2026.
 */
import { INSTRUCTIONS, SHAPE } from './instructions.mjs'

const ADDRESS = 'https://generativelanguage.googleapis.com/v1beta/interactions'
const WAIT_MS = 20_000

/** Gemini's reply as an object, not yet checked. Throws when it is busy, slow or says something unreadable. */
export async function askGemini(settings, question) {
  const response = await fetch(ADDRESS, {
    method: 'POST',
    headers: {
      'x-goog-api-key': settings.key,
      'Content-Type': 'application/json',
      'Api-Revision': '2026-05-20',
    },
    body: JSON.stringify({
      model: settings.model,
      // Google otherwise keeps every question for a day so a chat can carry on. Wird asks one at a time.
      store: false,
      system_instruction: INSTRUCTIONS,
      input: question,
      response_format: { type: 'text', mime_type: 'application/json', schema: SHAPE },
      generation_config: { max_output_tokens: 2_000 },
    }),
    signal: AbortSignal.timeout(WAIT_MS),
  })
  if (!response.ok) throw new Error(await whyNot(response))
  return JSON.parse(textOf(await response.json()))
}

/** "limit: 0" means Google gives this project no free questions at all, which needs Mutalib, not patience. */
async function whyNot(response) {
  const said = await response.text().catch(() => '')
  return `HTTP ${response.status}${/limit:\s*0\b/.test(said) ? ', free limit is 0' : ''}`
}

/** The words of the reply, without the thinking steps around them. */
function textOf(interaction) {
  return (interaction.steps ?? [])
    .filter((step) => step.type === 'model_output')
    .flatMap((step) => step.content ?? [])
    .map((part) => part.text ?? '')
    .join('')
}
