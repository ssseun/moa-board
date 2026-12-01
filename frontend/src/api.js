import { errorMessage } from './helpers.js'
function csrfToken() {
  const value = document.cookie.split('; ').find(part => part.startsWith('XSRF-TOKEN='))
  return value ? decodeURIComponent(value.slice('XSRF-TOKEN='.length)) : ''
}
export async function request(path, options = {}) {
  const method = options.method || 'GET'
  const headers = { ...(options.headers || {}) }
  if (options.body && !(options.body instanceof FormData)) headers['Content-Type'] = 'application/json'
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) headers['X-XSRF-TOKEN'] = csrfToken()
  let response
  try {
    response = await fetch(`/api${path}`, { credentials: 'include', ...options, headers })
  } catch {
    throw new Error('서버에 연결할 수 없습니다. 서버가 실행 중인지 확인해 주세요.')
  }
  if (!response.ok) {
    let data = {}
    try { data = await response.json() } catch { /* Some errors have no JSON body. */ }
    const message = data?.message || (response.status >= 500
      ? '서버 오류가 발생했거나 연결이 끊겼습니다. 서버 상태를 확인해 주세요.'
      : errorMessage(data))
    const error = new Error(message)
    error.status = response.status
    throw error
  }
  if (response.status === 204) return null
  const text = await response.text()
  return text ? JSON.parse(text) : null
}
export const csrf = () => request('/auth/csrf')
