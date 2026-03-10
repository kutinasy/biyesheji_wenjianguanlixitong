interface ApiErrorBody {
  message?: string
}

const parseJsonMessage = (text: string): string | null => {
  if (!text) return null
  try {
    const parsed = JSON.parse(text) as ApiErrorBody
    if (parsed?.message && typeof parsed.message === 'string' && parsed.message.trim()) {
      return parsed.message.trim()
    }
  } catch {
    // Ignore JSON parse error and fallback to raw text.
  }
  const normalized = text.trim()
  return normalized || null
}

const readBlobMessage = async (blob: Blob): Promise<string | null> => {
  try {
    const text = await blob.text()
    return parseJsonMessage(text)
  } catch {
    return null
  }
}

export const resolveErrorMessage = async (error: unknown, fallback: string): Promise<string> => {
  const e = error as {
    message?: string
    response?: {
      data?: unknown
      status?: number
      statusText?: string
    }
  }

  const data = e?.response?.data
  if (typeof data === 'string') {
    const message = parseJsonMessage(data)
    if (message) return message
  } else if (data instanceof Blob) {
    const message = await readBlobMessage(data)
    if (message) return message
  } else if (data && typeof data === 'object') {
    const message = (data as ApiErrorBody).message
    if (message && message.trim()) return message.trim()
  }

  if (e?.message && e.message.trim()) return e.message.trim()
  if (e?.response?.statusText && e.response.statusText.trim()) return e.response.statusText.trim()
  return fallback
}
