import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function ProtectedRoute({ allowedRoles, children }) {
  const { user, initializing, isAuthenticated } = useAuth();
  const location = useLocation();

  if (initializing) {
    return (
      <section className="sc-page-center" aria-busy="true" aria-live="polite">
        <div className="sc-loading-card">
          <span className="sc-spinner" aria-hidden="true" />
          <p className="sc-loading-text">Verifying your session...</p>
        </div>
      </section>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (Array.isArray(allowedRoles) && allowedRoles.length > 0 && !allowedRoles.includes(user?.role)) {
    return (
      <Navigate
        to="/courses"
        replace
        state={{
          authMessage: `Access restricted: this page requires ${allowedRoles.join(' or ')} permissions.`,
        }}
      />
    );
  }

  return children;
}

export default ProtectedRoute;
