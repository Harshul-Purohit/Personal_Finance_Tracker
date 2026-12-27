import api from './api';

/**
 * Registers a new user account via POST /api/auth/register.
 * Returns UserResponse: { id, name, email }
 */
export async function registerUser({ name, email, password }) {
  const response = await api.post('/auth/register', {
    name: name.trim(),
    email: email.trim(),
    password,
  });
  return response.data;
}

/**
 * Authenticates credentials via POST /api/auth/login.
 * Returns AuthResponse: { token, tokenType, user: { id, name, email } }
 */
export async function loginUser({ email, password }) {
  const response = await api.post('/auth/login', {
    email: email.trim(),
    password,
  });
  return response.data;
}

/**
 * Retrieves the currently authenticated user's profile via GET /api/auth/me.
 * Returns UserResponse: { id, name, email }
 */
export async function fetchCurrentUser() {
  const response = await api.get('/auth/me');
  return response.data;
}
