/*
 * POST /api/ask: a question from the Wird app, answered by Gemini and checked before it goes back.
 *
 * It exists so the Gemini key never sits in the app, where anyone could copy it out. Until the settings
 * in _lib/settings.mjs are filled in on Vercel, it answers "off" and calls nobody.
 *
 * Nothing here writes a question or an answer to the log.
 */
import { checkAnswer } from './_lib/answer.mjs'
import { askGemini } from './_lib/gemini.mjs'
import { countQuestion, giveBack } from './_lib/limits.mjs'
import { readQuestion } from './_lib/question.mjs'
import { canServe } from './_lib/regions.mjs'
import { readSettings } from './_lib/settings.mjs'

export const config = { maxDuration: 30 }

/** What each problem is as an HTTP status. The app reads the word, not the number. */
const STATUS = { bad_question: 400, region: 403, limit: 429, full: 429, busy: 503, off: 503 }

export async function POST(request) {
  const started = Date.now()
  const { body, note } = await answer(request)
  // Only the outcome and the time taken. Never the question.
  console.log(JSON.stringify({ outcome: body.problem ?? 'answered', note, ms: Date.now() - started }))
  return Response.json(body, {
    status: STATUS[body.problem] ?? 200,
    headers: { 'Cache-Control': 'no-store' },
  })
}

async function answer(request) {
  const settings = readSettings(process.env)
  if (!settings) return problem('off', 'settings missing')
  if (!canServe(request.headers.get('x-vercel-ip-country'))) return problem('region')

  const asked = await readQuestion(request)
  if (!asked) return problem('bad_question')

  let counted
  try {
    counted = await countQuestion(settings, asked.installId, request.headers.get('x-real-ip') ?? '')
  } catch (error) {
    // Without a count there is no limit, so nothing is asked.
    return problem('busy', `counter: ${error.message}`)
  }
  if (counted.problem) return problem(counted.problem)

  try {
    const reply = checkAnswer(await askGemini(settings, asked.question))
    return { body: { ...reply, left: counted.left } }
  } catch (error) {
    // No answer, so it shouldn't cost them one of today's questions.
    await giveBack(settings, asked.installId)
    return problem('busy', `gemini: ${error.message}`)
  }
}

const problem = (name, note) => ({ body: { problem: name }, note })
