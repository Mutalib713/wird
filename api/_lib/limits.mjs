/*
 * Counts questions, so nobody can use up everyone's share. Kept in Upstash Redis, reached over plain HTTPS.
 *
 * Reinstalling the app makes a new id and a new 20 questions. The ceiling for everybody together is the
 * limit that really holds.
 */
import { createHash } from 'node:crypto'
import { PER_PHONE } from './settings.mjs'

const A_DAY = 60 * 60 * 24
const PER_MINUTE = 6

const today = () => new Date().toISOString().slice(0, 10)
const phoneKey = (installId) => `ask:${today()}:phone:${installId}`

/** { left } when the question may be asked, or { problem }. Throws when the counter can't be reached. */
export async function countQuestion(settings, installId, ip) {
  const [mine, burst] = await add(settings, [phoneKey(installId), A_DAY], [minuteKey(ip), 60])
  if (mine > PER_PHONE) return { problem: 'limit' }
  if (burst > PER_MINUTE) return { problem: 'busy' }
  // Counted last, so refused questions don't eat into everybody's share.
  const [everyone] = await add(settings, [`ask:${today()}:everyone`, A_DAY])
  return everyone > settings.ceiling ? { problem: 'full' } : { left: PER_PHONE - mine }
}

/** Hashed, and gone after a minute: enough to slow a flood down, not a record of who asked. */
function minuteKey(ip) {
  const minute = Math.floor(Date.now() / 60_000)
  return `ask:burst:${createHash('sha256').update(`${ip}:${minute}`).digest('hex').slice(0, 24)}`
}

/** For a question that got no answer. */
export async function giveBack(settings, installId) {
  // Best effort: failing to give a question back must not hide the problem that caused it.
  await run(settings, [['DECR', phoneKey(installId)]]).catch((error) => console.warn(`not given back: ${error.message}`))
}

/** Adds one to each counter, and has it forgotten after its time. Returns the new counts. */
async function add(settings, ...counters) {
  const results = await run(settings, counters.flatMap(([key, seconds]) => [['INCR', key], ['EXPIRE', key, seconds]]))
  return counters.map((_, i) => {
    const count = results[i * 2]?.result
    if (!Number.isInteger(count)) throw new Error('no count came back')
    return count
  })
}

async function run(settings, commands) {
  const response = await fetch(`${settings.counterUrl}/pipeline`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${settings.counterToken}` },
    body: JSON.stringify(commands),
    signal: AbortSignal.timeout(4_000),
  })
  if (!response.ok) throw new Error(`HTTP ${response.status}`)
  return response.json()
}
