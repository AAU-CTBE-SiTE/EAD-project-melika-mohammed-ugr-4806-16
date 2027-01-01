// The login session. The token is the only thing we store.
// sessionStorage survives a page refresh and is cleared when the tab closes.

export type Role = 'ADMIN' | 'USER'
export type SessionUser = { username: string; role: Role }

const TOKEN_KEY = 'equb.token'

export function saveToken(token: string) {
  sessionStorage.setItem(TOKEN_KEY, token)
}

export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY)
}

// Reads the username and role from the token. Returns null when nobody is logged in.
// This only decides what to show. The backend checks the signature and the role again.
export function getUser(): SessionUser | null {
  const token = getToken()
  if (!token) return null
  try {
    const claims = readClaims(token)
    const expired = claims.exp * 1000 <= Date.now() // exp is in seconds
    return expired ? null : { username: claims.username, role: claims.role }
  } catch {
    return null // The stored text is not a token.
  }
}

// Deletes the token and opens /login with a full page load,
// so no data of the old user stays in the memory of the page.
export function logOut(reason?: 'expired') {
  sessionStorage.removeItem(TOKEN_KEY)
  window.location.assign(reason ? `/login?reason=${reason}` : '/login')
}

// The first page of each role.
export function homePath() {
  const user = getUser()
  if (!user) return '/login'
  return user.role === 'ADMIN' ? '/admin' : '/dashboard'
}

// A token has three parts: header.claims.signature. The claims are JSON in base64url.
function readClaims(token: string): { username: string; role: Role; exp: number } {
  const base64 = token.split('.')[1].replaceAll('-', '+').replaceAll('_', '/')
  const bytes = Uint8Array.from(atob(base64), (letter) => letter.charCodeAt(0))
  // TextDecoder reads UTF-8, so an Amharic username is also correct.
  return JSON.parse(new TextDecoder().decode(bytes))
}
