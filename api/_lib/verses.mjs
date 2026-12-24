/*
 * How many verses each sūrah has, 1 to 114. The same table as domain/SurahIndex.kt in the app, and
 * AskReplyTest.kt fails if the two ever differ.
 */
export const VERSES_IN = [
  7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98,
  135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88,
  75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29,
  22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31,
  50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8,
  19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]

/** Whether a key like "2:255" is a real verse. "2:300" and "115:1" are not. */
export function verseExists(key) {
  const [, surah, verse] = /^(\d{1,3}):(\d{1,3})$/.exec(key) ?? []
  return Number(verse) >= 1 && Number(verse) <= (VERSES_IN[surah - 1] ?? 0)
}
