const SESSION_KEY = 'mn_uploader_session'

const VALID_USERNAME = import.meta.env.VITE_UPLOAD_USERNAME || 'admin'
const VALID_PASSWORD = import.meta.env.VITE_UPLOAD_PASSWORD || 'admin123'

export function attemptLogin(username, password) {
  const ok = username === VALID_USERNAME && password === VALID_PASSWORD
  if (ok) {
    sessionStorage.setItem(SESSION_KEY, username)
  }
  return ok
}

export function logout() {
  sessionStorage.removeItem(SESSION_KEY)
}

export function currentUploader() {
  return sessionStorage.getItem(SESSION_KEY)
}
