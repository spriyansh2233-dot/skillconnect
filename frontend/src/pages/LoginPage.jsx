import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import { useAuth } from '../context/AuthContext';
import { validateEmail } from '../utils/validation';

function validateLoginForm(values) {
  const errors = {};
  const emailError = validateEmail(values.email);
  if (emailError) {
    errors.email = emailError;
  }
  if (!values.password) {
    errors.password = 'Password is required.';
  }
  return errors;
}

export function LoginPage() {
  const { login, isAuthenticated, isAdmin, initializing } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [formValues, setFormValues] = useState({
    email: '',
    password: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!initializing && isAuthenticated) {
    return <Navigate to={isAdmin ? '/admin' : '/courses'} replace />;
  }

  function handleChange(event) {
    const { name, value } = event.target;
    setFormValues((prev) => ({ ...prev, [name]: value }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: '' }));
    }
    if (apiError) {
      setApiError('');
    }
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setApiError('');

    const validationErrors = validateLoginForm(formValues);
    if (Object.keys(validationErrors).length > 0) {
      setFieldErrors(validationErrors);
      return;
    }

    setSubmitting(true);
    try {
      const authData = await login({
        email: formValues.email.trim(),
        password: formValues.password,
      });

      const role = authData?.user?.role;
      if (role === 'ADMIN') {
        navigate('/admin', { replace: true });
        return;
      }

      const from = location.state?.from;
      const previousPath = from?.pathname
        ? `${from.pathname}${from.search || ''}${from.hash || ''}`
        : '';
      const safeTarget =
        previousPath && !['/login', '/register', '/admin'].includes(from.pathname)
          ? previousPath
          : '/courses';

      navigate(safeTarget, { replace: true });
    } catch (error) {
      const parsed = extractApiError(error);
      if (Object.keys(parsed.validationErrors).length > 0) {
        setFieldErrors((prev) => ({ ...prev, ...parsed.validationErrors }));
      }
      setApiError(parsed.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="sc-auth-wrapper">
      <div className="sc-card sc-auth-card">
        <div className="sc-card-header">
          <span className="sc-badge">Account Access</span>
          <h1>Sign in to SkillConnect</h1>
          <p className="sc-subtitle">
            Access your enrolled courses or manage the training catalog.
          </p>
        </div>

        <AlertBanner
          type="error"
          message={apiError}
          onDismiss={() => setApiError('')}
        />

        <form className="sc-form" onSubmit={handleSubmit} noValidate>
          <div className="sc-form-group">
            <label htmlFor="login-email" className="sc-label">
              Email Address
            </label>
            <input
              id="login-email"
              name="email"
              type="email"
              autoComplete="email"
              className={`sc-input ${fieldErrors.email ? 'sc-input-error' : ''}`}
              placeholder="you@example.com"
              value={formValues.email}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.email)}
              aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
              disabled={submitting}
            />
            {fieldErrors.email && (
              <p id="login-email-error" className="sc-field-error">
                {fieldErrors.email}
              </p>
            )}
          </div>

          <div className="sc-form-group">
            <label htmlFor="login-password" className="sc-label">
              Password
            </label>
            <input
              id="login-password"
              name="password"
              type="password"
              autoComplete="current-password"
              className={`sc-input ${fieldErrors.password ? 'sc-input-error' : ''}`}
              placeholder="Enter your password"
              value={formValues.password}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.password)}
              aria-describedby={fieldErrors.password ? 'login-password-error' : undefined}
              disabled={submitting}
            />
            {fieldErrors.password && (
              <p id="login-password-error" className="sc-field-error">
                {fieldErrors.password}
              </p>
            )}
          </div>

          <button
            type="submit"
            className="sc-btn sc-btn-primary sc-btn-block"
            disabled={submitting}
          >
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="sc-demo-hint" role="note">
          <p className="sc-demo-hint-title">Local Demo Accounts</p>
          <p>
            <strong>Seeded Admin:</strong> <code>admin@skillconnect.com</code> /{' '}
            <code>Admin@123</code>
          </p>
          <p>
            <strong>Student Flow:</strong> Create a student account on the{' '}
            <Link to="/register">Register</Link> page.
          </p>
        </div>

        <p className="sc-auth-footer">
          Don&apos;t have an account? <Link to="/register">Create a student account</Link>
        </p>
      </div>
    </section>
  );
}

export default LoginPage;
