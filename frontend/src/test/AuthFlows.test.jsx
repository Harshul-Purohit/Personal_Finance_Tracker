import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AppRoutes } from '../App';
import { AuthProvider } from '../context/AuthContext';
import * as authService from '../services/authService';
import { getStoredToken, setStoredToken } from '../utils/authStorage';

vi.mock('../services/authService', () => ({
  registerUser: vi.fn(),
  loginUser: vi.fn(),
  fetchCurrentUser: vi.fn(),
}));

function renderApp(initialPath = '/dashboard') {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('Frontend Authentication Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    window.sessionStorage.clear();
  });

  it('redirects unauthenticated users from /dashboard to /login', async () => {
    renderApp('/dashboard');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in to your account/i })).toBeInTheDocument();
    });
    expect(authService.fetchCurrentUser).not.toHaveBeenCalled();
  });

  it('validates registration form and displays duplicate email error from backend', async () => {
    authService.registerUser.mockRejectedValueOnce({
      response: {
        status: 409,
        data: { message: 'An account with this email already exists' },
      },
    });

    renderApp('/register');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /create your account/i })).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: /create account/i }));
    expect(screen.getByText('Name is required')).toBeInTheDocument();
    expect(authService.registerUser).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/full name/i), { target: { value: 'Alice Rivera' } });
    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'alice@example.com' } });
    fireEvent.change(screen.getByLabelText(/^password$/i), { target: { value: 'StrongPassword123' } });
    fireEvent.change(screen.getByLabelText(/confirm password/i), { target: { value: 'StrongPassword123' } });
    fireEvent.click(screen.getByRole('button', { name: /create account/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('An account with this email already exists');
    });
  });

  it('registers a user and navigates to login with success notice', async () => {
    authService.registerUser.mockResolvedValueOnce({
      id: 'user-1',
      name: 'Alice Rivera',
      email: 'alice@example.com',
    });

    renderApp('/register');

    fireEvent.change(screen.getByLabelText(/full name/i), { target: { value: 'Alice Rivera' } });
    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'alice@example.com' } });
    fireEvent.change(screen.getByLabelText(/^password$/i), { target: { value: 'StrongPassword123' } });
    fireEvent.change(screen.getByLabelText(/confirm password/i), { target: { value: 'StrongPassword123' } });
    fireEvent.click(screen.getByRole('button', { name: /create account/i }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in to your account/i })).toBeInTheDocument();
    });
    expect(screen.getByText(/account created successfully/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/email address/i)).toHaveValue('alice@example.com');
  });

  it('logs in, accesses protected dashboard, and logs out cleanly', async () => {
    authService.loginUser.mockResolvedValueOnce({
      token: 'jwt-token-123',
      tokenType: 'Bearer',
      user: { id: 'user-1', name: 'Alice Rivera', email: 'alice@example.com' },
    });

    renderApp('/login');

    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'alice@example.com' } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'StrongPassword123' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /welcome, alice rivera/i })).toBeInTheDocument();
    });
    expect(getStoredToken()).toBe('jwt-token-123');

    const logoutButtons = screen.getAllByRole('button', { name: /log out/i });
    fireEvent.click(logoutButtons[0]);

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in to your account/i })).toBeInTheDocument();
    });
    expect(getStoredToken()).toBeNull();
  });

  it('handles invalid credentials and backend unavailable errors on login', async () => {
    authService.loginUser.mockRejectedValueOnce({
      response: { status: 401, data: { message: 'Invalid email or password' } },
    });

    renderApp('/login');

    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'alice@example.com' } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'WrongPassword' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Invalid email or password');
    });

    authService.loginUser.mockRejectedValueOnce({ message: 'Network Error' });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/unable to connect to the server/i);
    });
  });

  it('restores session on refresh when token is valid and clears invalid tokens', async () => {
    setStoredToken('valid-stored-jwt');
    authService.fetchCurrentUser.mockResolvedValueOnce({
      id: 'user-1',
      name: 'Alice Rivera',
      email: 'alice@example.com',
    });

    renderApp('/login');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /welcome, alice rivera/i })).toBeInTheDocument();
    });

    window.sessionStorage.clear();
    setStoredToken('expired-jwt');
    authService.fetchCurrentUser.mockRejectedValueOnce({
      response: { status: 401, data: { message: 'Invalid or expired authentication token' } },
    });

    renderApp('/dashboard');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in to your account/i })).toBeInTheDocument();
    });
    expect(getStoredToken()).toBeNull();
  });
});
