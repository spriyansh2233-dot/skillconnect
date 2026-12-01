import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import { useAuth } from '../context/AuthContext';
import { validateEmail } from '../utils/validation';

function validateRegisterForm(values) {
  const errors = {};
  const trimmedName = values.fullName.trim();

  if (!trimmedName) {
    errors.fullName = 'Full name is required.';
  } else if (trimmedName.length < 2) {
    errors.fullName = 'Full name must be at least 2 characters.';
  } else if (trimmedName.length > 100) {
    errors.fullName = 'Full name must not exceed 100 characters.';
  }

  const emailError = validateEmail(values.email);
  if (emailError) {
    errors.email = emailError;
  }

  if (!values.password) {
    errors.password = 'Password is required.';
  } else if (values.password.length < 6) {
    errors.password = 'Password must be at least 6 characters.';
  } else if (values.password.length > 64) {
    errors.password = 'Password must not exceed 64 characters.';
  }

  if (!values.confirmPassword) {
    errors.confirmPassword = 'Please confirm your password.';
  } else if (values.password !== values.confirmPassword) {
    errors.confirmPassword = 'Passwords do not match.';
  }

  return errors;
}

export function RegisterPage() {
  const { register, isAuthenticated, isAdmin, initializing } = useAuth();
  const navigate = useNavigate();

  const [formValues, setFormValues] = useState({
    fullName: '',
    email: '',
    password: '',
    confirmPassword: '',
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

    const validationErrors = validateRegisterForm(formValues);
    if (Object.keys(validationErrors).length > 0) {
      setFieldErrors(validationErrors);
      return;
    }

    setSubmitting(true);
    try {
      await register({
        fullName: formValues.fullName.trim(),
        email: formValues.email.trim(),
        password: formValues.password,
      });
      navigate('/courses', { replace: true });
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
          <span className="sc-badge">Student Registration</span>
          <h1>Create your account</h1>
          <p className="sc-subtitle">
            Register as a student to browse courses and enroll in training programs.
          </p>
        </div>

        <AlertBanner
          type="error"
          message={apiError}
          onDismiss={() => setApiError('')}
        />

        <form className="sc-form" onSubmit={handleSubmit} noValidate>
          <div className="sc-form-group">
            <label htmlFor="register-full-name" className="sc-label">
              Full Name
            </label>
            <input
              id="register-full-name"
              name="fullName"
              type="text"
              autoComplete="name"
              className={`sc-input ${fieldErrors.fullName ? 'sc-input-error' : ''}`}
              placeholder="Aarav Sharma"
              value={formValues.fullName}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.fullName)}
              aria-describedby={fieldErrors.fullName ? 'register-fullname-error' : undefined}
              disabled={submitting}
            />
            {fieldErrors.fullName && (
              <p id="register-fullname-error" className="sc-field-error">
                {fieldErrors.fullName}
              </p>
            )}
          </div>

          <div className="sc-form-group">
            <label htmlFor="register-email" className="sc-label">
              Email Address
            </label>
            <input
              id="register-email"
              name="email"
              type="email"
              autoComplete="email"
              className={`sc-input ${fieldErrors.email ? 'sc-input-error' : ''}`}
              placeholder="aarav@example.com"
              value={formValues.email}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.email)}
              aria-describedby={fieldErrors.email ? 'register-email-error' : undefined}
              disabled={submitting}
            />
            {fieldErrors.email && (
              <p id="register-email-error" className="sc-field-error">
                {fieldErrors.email}
              </p>
            )}
          </div>

          <div className="sc-form-group">
            <label htmlFor="register-password" className="sc-label">
              Password
            </label>
            <input
              id="register-password"
              name="password"
              type="password"
              autoComplete="new-password"
              className={`sc-input ${fieldErrors.password ? 'sc-input-error' : ''}`}
              placeholder="At least 6 characters"
              value={formValues.password}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.password)}
              aria-describedby={fieldErrors.password ? 'register-password-error' : undefined}
              disabled={submitting}
            />
            {fieldErrors.password && (
              <p id="register-password-error" className="sc-field-error">
                {fieldErrors.password}
              </p>
            )}
          </div>

          <div className="sc-form-group">
            <label htmlFor="register-confirm-password" className="sc-label">
              Confirm Password
            </label>
            <input
              id="register-confirm-password"
              name="confirmPassword"
              type="password"
              autoComplete="new-password"
              className={`sc-input ${fieldErrors.confirmPassword ? 'sc-input-error' : ''}`}
              placeholder="Re-enter your password"
              value={formValues.confirmPassword}
              onChange={handleChange}
              aria-invalid={Boolean(fieldErrors.confirmPassword)}
              aria-describedby={
                fieldErrors.confirmPassword ? 'register-confirm-error' : undefined
              }
              disabled={submitting}
            />
            {fieldErrors.confirmPassword && (
              <p id="register-confirm-error" className="sc-field-error">
                {fieldErrors.confirmPassword}
              </p>
            )}
          </div>

          <button
            type="submit"
            className="sc-btn sc-btn-primary sc-btn-block"
            disabled={submitting}
          >
            {submitting ? 'Creating account...' : 'Create Account'}
          </button>
        </form>

        <p className="sc-auth-footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </section>
  );
}

export default RegisterPage;
