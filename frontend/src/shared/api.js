// Small fetch wrapper for the backend API. Sends the session cookie and the CSRF token,
// and turns error responses into a thrown ApiError with the server's message and field errors.

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || `Request failed (${status})`)
    this.status = status
    this.fieldErrors = body?.fieldErrors || {}
    this.code = body?.code
  }
}

function csrfToken() {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return match ? decodeURIComponent(match[1]) : null
}

// `body` is sent as JSON; `form` (an object) is sent as a normal form post (used for sign-in).
export async function api(path, { method = 'GET', body, form } = {}) {
  const headers = {}
  let payload
  if (form !== undefined) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded'
    payload = new URLSearchParams(form).toString()
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }
  if (method !== 'GET') {
    const token = csrfToken()
    if (token) headers['X-XSRF-TOKEN'] = token
  }

  let response
  try {
    response = await fetch(`/api${path}`, {
      method,
      credentials: 'same-origin',
      headers,
      body: payload,
    })
  } catch {
    throw new ApiError(0, { message: 'Cannot reach the server. Check your connection and try again.' })
  }

  const text = await response.text()
  let data = null
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    data = null
  }
  if (!response.ok) throw new ApiError(response.status, data)
  return data
}
