const TOKEN_KEY = 'pft_auth_token';

/**
 * Stores the JWT in sessionStorage so authentication survives page refreshes within the tab
 * while clearing automatically when the tab closes.
 *
 * Security note: Any web storage (sessionStorage or localStorage) is readable by JavaScript
 * if an XSS vulnerability exists. Never store passwords here, never log tokens, and rely on
 * React's default escaping (avoiding dangerouslySetInnerHTML) plus HttpOnly cookies if the
 * backend is later switched to cookie-based token delivery.
 */
export function getStoredToken() {
  try {
    return window.sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token) {
  if (!token) {
    return;
  }
  try {
    window.sessionStorage.setItem(TOKEN_KEY, token);
  } catch {
    // Ignore storage quota / privacy mode errors cleanly
  }
}

export function clearStoredToken() {
  try {
    window.sessionStorage.removeItem(TOKEN_KEY);
  } catch {
    // Ignore storage access errors cleanly
  }
}
