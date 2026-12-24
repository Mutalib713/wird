/*
 * The whole path from the app's request to the reply, with Google and the counter faked.
 * Run with: node --test "api/_lib/*.test.mjs"
 */
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { beforeEach, mock, test } from 'node:test'
import { POST } from '../ask.mjs'
import { checkAnswer } from './answer.mjs'
import { verseExists } from './verses.mjs'

const examples = JSON.parse(readFileSync(new URL('./examples.json', import.meta.url)))
const PHONE = '3f2a9c1e-0b7d-4e55-9a10-6c1d2e3f4a5b'

let counts // the fake counter: { key: number }
let gemini // what the fake Gemini does with a request
let sentToGemini
let logged

beforeEach(() => {
  Object.assign(process.env, {
    GEMINI_API_KEY: 'test-key',
    GEMINI_MODEL: 'test-model',
    DAILY_CEILING: '100',
    KV_REST_API_URL: 'https://counter.test',
    KV_REST_API_TOKEN: 'test-token',
  })
  counts = {}
  sentToGemini = []
  logged = []
  gemini = () => says({ answer: 'It is about patience.', verses: ['2:153'], hadith: [], outOfScope: false })
  mock.restoreAll()
  mock.method(console, 'log', (line) => logged.push(line))
  mock.method(globalThis, 'fetch', async (url, options) => {
    const body = JSON.parse(options.body)
    if (url === 'https://counter.test/pipeline') return Response.json(body.map(count))
    assert.equal(url, 'https://generativelanguage.googleapis.com/v1beta/interactions')
    sentToGemini.push({ headers: options.headers, body })
    return gemini()
  })
})

function count([command, key]) {
  if (command === 'EXPIRE') return { result: 1 }
  counts[key] = (counts[key] ?? 0) + (command === 'INCR' ? 1 : -1)
  return { result: counts[key] }
}

const says = (reply) => Response.json({
  steps: [
    { type: 'thought', summary: [] },
    { type: 'model_output', content: [{ type: 'text', text: typeof reply === 'string' ? reply : JSON.stringify(reply) }] },
  ],
})

async function ask({ question = 'What does the Quran say about patience?', installId = PHONE, country = 'GH', ip = '1.1.1.1' } = {}) {
  const response = await POST(new Request('https://wird.test/api/ask', {
    method: 'POST',
    headers: { 'x-vercel-ip-country': country, 'x-real-ip': ip },
    body: JSON.stringify({ installId, question }),
  }))
  return { status: response.status, body: await response.json() }
}

test('a question is answered, and the reply is the shape the app reads', async () => {
  const { status, body } = await ask()
  assert.equal(status, 200)
  assert.deepEqual(body, { answer: 'It is about patience.', verses: ['2:153'], hadith: [], outOfScope: false, left: 19 })
  assert.deepEqual(Object.keys(body), Object.keys(examples.answered))
})

test('Google is asked not to keep the question', async () => {
  await ask()
  assert.equal(sentToGemini[0].body.store, false)
  assert.equal(sentToGemini[0].headers['x-goog-api-key'], 'test-key')
})

test('verses that do not exist are dropped, and repeats too', () => {
  const { verses } = checkAnswer({ answer: 'a', verses: ['2:300', '115:1', '0:1', '2:0', '2:255', '2:255', 'x', null, '9:129'] })
  assert.deepEqual(verses, ['2:255', '9:129'])
  assert.ok(verseExists('114:6') && !verseExists('114:7') && !verseExists('1:1 '))
})

test('a hadith becomes a link, and an unknown collection is dropped', () => {
  const { hadith } = checkAnswer({
    answer: 'a',
    hadith: [{ collection: 'bukhari', number: 1 }, { collection: 'toString', number: 1 }, { collection: 'muslim', number: -2 }, null],
  })
  assert.deepEqual(hadith, [{ name: 'Sahih al-Bukhari 1', url: 'https://sunnah.com/bukhari:1' }])
})

test('Arabic it wrote is taken out, and other letters are left alone', () => {
  const { answer } = checkAnswer({ answer: 'The word (ٱلصَّبْر) means patience, as in Al-Baqarah. Café, Ṣād and ʿAmma stay.' })
  assert.equal(answer, 'The word means patience, as in Al-Baqarah. Café, Ṣād and ʿAmma stay.')
})

test('the 21st question of the day is refused without asking Google', async () => {
  for (let i = 0; i < 20; i++) assert.equal((await ask({ ip: `1.1.1.${i}` })).status, 200)
  const { status, body } = await ask({ ip: '2.2.2.2' })
  assert.deepEqual([status, body], [429, examples.limit])
  assert.equal(sentToGemini.length, 20)
})

test('the ceiling holds for everybody together', async () => {
  process.env.DAILY_CEILING = '2'
  const phones = [1, 2, 3].map((n) => PHONE.slice(0, -1) + n)
  const replies = []
  for (const [i, installId] of phones.entries()) replies.push(await ask({ installId, ip: `3.3.3.${i}` }))
  assert.deepEqual(replies.map((r) => r.status), [200, 200, 429])
  assert.deepEqual(replies[2].body, examples.full)
  assert.equal(sentToGemini.length, 2)
})

test('a flood from one address is slowed down', async () => {
  const statuses = []
  for (let i = 0; i < 7; i++) statuses.push((await ask({ installId: PHONE.slice(0, -1) + i })).status)
  assert.deepEqual(statuses, [200, 200, 200, 200, 200, 200, 503])
})

test('when Google is busy or unreadable, the question is given back', async () => {
  const problems = [
    () => new Response('quota exceeded, limit: 0', { status: 429 }),
    () => says('not json'),
    () => says({ verses: [] }),
    () => { throw new Error('timed out') },
  ]
  for (const [i, broken] of problems.entries()) {
    gemini = broken
    assert.deepEqual((await ask({ ip: `4.4.4.${i}` })).body, examples.busy)
  }
  assert.match(logged[0], /free limit is 0/)
  gemini = () => says({ answer: 'Fine now.', verses: [], hadith: [], outOfScope: false })
  assert.equal((await ask({ ip: '5.5.5.5' })).body.left, 19)
})

test('with no counter, nothing is asked', async () => {
  mock.method(globalThis, 'fetch', async () => new Response('down', { status: 500 }))
  assert.deepEqual((await ask()).body, examples.busy)
  assert.equal(sentToGemini.length, 0)
})

test('any missing setting means off', async () => {
  for (const name of ['GEMINI_API_KEY', 'GEMINI_MODEL', 'DAILY_CEILING', 'KV_REST_API_URL', 'KV_REST_API_TOKEN']) {
    const value = process.env[name]
    delete process.env[name]
    assert.deepEqual((await ask()).body, examples.off, name)
    process.env[name] = value
  }
  assert.equal(sentToGemini.length, 0)
})

test("countries Google's free service can't cover are told so", async () => {
  assert.deepEqual((await ask({ country: 'GB' })).body, examples.region)
  assert.equal(sentToGemini.length, 0)
})

test('a question that is empty, too long or not from the app is refused', async () => {
  for (const wrong of [{ question: '  ' }, { question: 'a'.repeat(501) }, { question: 5 }, { installId: 'me' }, { installId: null }]) {
    assert.deepEqual((await ask(wrong)).body, examples.bad_question)
  }
  const notJson = await POST(new Request('https://wird.test/api/ask', { method: 'POST', body: 'hello' }))
  assert.equal(notJson.status, 400)
  assert.deepEqual(counts, {})
})

test('the log never holds the question or the answer', async () => {
  await ask({ question: 'something private about me' })
  assert.equal(logged.length, 1)
  assert.doesNotMatch(logged[0], /private|patience/)
})
