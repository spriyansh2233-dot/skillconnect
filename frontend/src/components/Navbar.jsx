import { Link, NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function Navbar() {
  const { user, isAuthenticated, isAdmin, isStudent, logout } = useAuth();

  return (
    <header className="sc-navbar">
      <div className="sc-navbar-inner">
        <div className="sc-navbar-left">
          <Link to="/courses" className="sc-brand">
            <span className="sc-brand-mark" aria-hidden="true">
              SC
            </span>
            <span className="sc-brand-text">SkillConnect</span>
          </Link>

          <nav className="sc-nav-links" aria-label="Primary navigation">
            <NavLink
              to="/courses"
              className={({ isActive }) =>
                isActive ? 'sc-nav-link sc-nav-link-active' : 'sc-nav-link'
              }
            >
              Courses
            </NavLink>

            {isStudent && (
              <NavLink
                to="/my-enrollments"
                className={({ isActive }) =>
                  isActive ? 'sc-nav-link sc-nav-link-active' : 'sc-nav-link'
                }
              >
                My Enrollments
              </NavLink>
            )}

            {isAdmin && (
              <NavLink
                to="/admin"
                className={({ isActive }) =>
                  isActive ? 'sc-nav-link sc-nav-link-active' : 'sc-nav-link'
                }
              >
                Admin Dashboard
              </NavLink>
            )}
          </nav>
        </div>

        <div className="sc-navbar-right">
          {isAuthenticated ? (
            <div className="sc-user-bar">
              <div className="sc-user-info">
                <span className="sc-user-name">{user.fullName}</span>
                <span
                  className={`sc-role-pill ${
                    isAdmin ? 'sc-role-pill-admin' : 'sc-role-pill-student'
                  }`}
                >
                  {user.role}
                </span>
              </div>
              <button type="button" className="sc-btn sc-btn-outline sc-btn-sm" onClick={logout}>
                Logout
              </button>
            </div>
          ) : (
            <div className="sc-auth-actions">
              <Link to="/login" className="sc-btn sc-btn-ghost sc-btn-sm">
                Login
              </Link>
              <Link to="/register" className="sc-btn sc-btn-primary sc-btn-sm">
                Register
              </Link>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}

export default Navbar;
