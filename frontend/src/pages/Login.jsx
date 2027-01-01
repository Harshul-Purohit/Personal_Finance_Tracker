import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import AuthLayout from '../components/auth/AuthLayout';
import AlertMessage from '../components/common/AlertMessage';
import FormField from '../components/common/FormField';
import { useAuth } from '../hooks/useAuth';
import { parseApiError } from '../utils/errorParser';
import { validateLoginForm } from '../utils/validation';

export default function Login() {
  const { login, authNotice, clearAuthNotice } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const initialEmail = location.state?.registeredEmail || '';
  const registrationSuccess = location.state?.successMessage || '';
  const redirectTarget = location.state?.from?.pathname || '/dashboard';

  const [formData, setFormData] = useState({
    email: initialEmail,
    password: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: '' }));
    }
    if (submitError) {
      setSubmitError('');
    }
    if (authNotice) {
      clearAuthNotice();
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) {
      return;
    }

    const validation = validateLoginForm(formData);
    if (!validation.isValid) {
      setFieldErrors(validation.errors);
      setSubmitError('');
      return;
    }

    setIsSubmitting(true);
    setFieldErrors({});
    setSubmitError('');

    try {
      await login(formData);
      navigate(redirectTarget === '/login' || redirectTarget === '/register' ? '/dashboard' : redirectTarget, {
        replace: true,
      });
    } catch (error) {
      const parsed = parseApiError(error);
      setFieldErrors(parsed.fieldErrors);
      setSubmitError(parsed.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      title="Sign in to your account"
      subtitle="Welcome back. Enter your credentials to continue."
    >
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <AlertMessage type="success" message={registrationSuccess} />
        <AlertMessage type="error" message={submitError || authNotice} />

        <FormField
          id="email"
          name="email"
          type="email"
          label="Email address"
          placeholder="Enter your email"
          autoComplete="email"
          value={formData.email}
          onChange={handleChange}
          error={fieldErrors.email}
          disabled={isSubmitting}
        />

        <FormField
          id="password"
          name="password"
          type="password"
          label="Password"
          placeholder="Enter your password"
          autoComplete="current-password"
          value={formData.password}
          onChange={handleChange}
          error={fieldErrors.password}
          disabled={isSubmitting}
        />

        <button
          type="submit"
          disabled={isSubmitting}
          className="w-full rounded-md bg-slate-900 px-4 py-2.5 text-sm font-medium text-white hover:bg-slate-800 focus:outline-none focus:ring-2 focus:ring-slate-900/20 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
        >
          {isSubmitting ? 'Signing in...' : 'Sign in'}
        </button>

        <p className="text-center text-sm text-slate-600 pt-1">
          Do not have an account?{' '}
          <Link to="/register" className="font-medium text-slate-900 hover:underline">
            Create an account
          </Link>
        </p>
      </form>
    </AuthLayout>
  );
}
