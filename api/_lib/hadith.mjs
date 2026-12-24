/*
 * The hadith collections an answer may point to, by their address on sunnah.com.
 *
 * ⚠ A verse can be checked against the app's own Qur'an. A hadith can't: this only makes a link, and the
 * reader has to open it to see whether it says what the answer claims.
 */
export const COLLECTIONS = {
  bukhari: 'Sahih al-Bukhari',
  muslim: 'Sahih Muslim',
  abudawud: 'Sunan Abi Dawud',
  tirmidhi: "Jami' at-Tirmidhi",
  nasai: "Sunan an-Nasa'i",
  ibnmajah: 'Sunan Ibn Majah',
}

/** { name, url }, or null for a collection we don't know or a number that can't be one. */
export function hadithLink(said) {
  const { collection, number } = said ?? {}
  if (!Object.hasOwn(COLLECTIONS, collection) || !Number.isInteger(number) || number < 1) return null
  return { name: `${COLLECTIONS[collection]} ${number}`, url: `https://sunnah.com/${collection}:${number}` }
}
