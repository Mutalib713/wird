/* What the app sent: read, checked, and refused if it isn't a short question from an install of Wird. */

export const MAX_QUESTION = 500

/** A random id the phone makes when the reader turns this on. Not tied to a name, number or account. */
const INSTALL_ID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/

/** { installId, question }, or null when the request isn't usable. */
export async function readQuestion(request) {
  let sent
  try {
    sent = await request.json()
  } catch {
    return null // Not JSON, so not from the app.
  }
  const installId = sent?.installId
  const question = typeof sent?.question === 'string' ? sent.question.trim() : ''
  const usable = typeof installId === 'string' && INSTALL_ID.test(installId) &&
    question.length > 0 && question.length <= MAX_QUESTION
  return usable ? { installId, question } : null
}
