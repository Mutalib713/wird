/*
 * Nothing Gemini says goes back unchecked. Sacred Rule 2: Qur'anic text is never generated, so the answer
 * only points at verses, and the app shows them from its own copy.
 */
import { hadithLink } from './hadith.mjs'
import { verseExists } from './verses.mjs'

const MAX_VERSES = 6
const MAX_HADITH = 3
const ARABIC = /[\p{Script=Arabic}\p{Mn}]+/gu

/** What the app gets: { answer, verses, hadith, outOfScope }. Throws when there is no answer in it. */
export function checkAnswer(said) {
  const answer = withoutArabic(typeof said?.answer === 'string' ? said.answer : '')
  if (!answer) throw new Error('empty answer')
  const list = (value) => (Array.isArray(value) ? value : [])
  return {
    answer,
    verses: [...new Set(list(said.verses).filter(verseExists))].slice(0, MAX_VERSES),
    hadith: list(said.hadith).map(hadithLink).filter(Boolean).slice(0, MAX_HADITH),
    outOfScope: said.outOfScope === true,
  }
}

/** Arabic it wrote anyway is taken out, with the brackets and gaps it leaves behind. */
function withoutArabic(text) {
  return text
    .normalize('NFC') // so é stays a letter, and isn't an e with a mark that looks like a vowel sign
    .replace(ARABIC, '')
    .replace(/[(["'“‘﴿]\s*[)\]"'”’﴾]/g, '')
    .replace(/[^\S\n]{2,}/g, ' ')
    .replace(/ +([.,;:!?])/g, '$1')
    .trim()
}
