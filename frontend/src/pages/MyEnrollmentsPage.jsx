import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { enrollmentApi } from '../api/enrollmentApi';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import { useAuth } from '../context/AuthContext';
import { formatDate, formatFee } from '../utils/formatters';

export function MyEnrollmentsPage() {
  const { user } = useAuth();

  const [enrollments, setEnrollments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchEnrollments = useCallback(async () => {
    if (!user?.id) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError('');
    try {
      const data = await enrollmentApi.getEnrollmentsByStudent(user.id);
      setEnrollments(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    fetchEnrollments();
  }, [fetchEnrollments]);

  return (
    <section className="sc-page">
      <div className="sc-page-header">
        <div>
          <span className="sc-badge">Student Portal</span>
          <h1 className="sc-page-title">My Enrollments</h1>
          <p className="sc-subtitle">
            Track your active course enrollments and review program details, {user?.fullName}.
          </p>
        </div>
        {!loading && !error && (
          <div className="sc-count-pill" aria-live="polite">
            {enrollments.length} {enrollments.length === 1 ? 'Enrollment' : 'Enrollments'}
          </div>
        )}
      </div>

      {error && (
        <div className="sc-error-stack">
          <AlertBanner type="error" title="Could not load enrollments" message={error} />
          <div>
            <button
              type="button"
              className="sc-btn sc-btn-outline sc-btn-sm"
              onClick={fetchEnrollments}
            >
              Retry
            </button>
          </div>
        </div>
      )}

      {loading ? (
        <div className="sc-page-center" aria-busy="true" aria-live="polite">
          <div className="sc-loading-card">
            <span className="sc-spinner" aria-hidden="true" />
            <p className="sc-loading-text">Loading your enrollments...</p>
          </div>
        </div>
      ) : !error && enrollments.length === 0 ? (
        <div className="sc-card sc-empty-state">
          <h2>You have not enrolled in any courses yet</h2>
          <p className="sc-subtitle">
            Explore the SkillConnect catalog to find courses in Spring Boot, React, Cloud, and
            more.
          </p>
          <div>
            <Link to="/courses" className="sc-btn sc-btn-primary">
              Browse Courses
            </Link>
          </div>
        </div>
      ) : (
        <div className="sc-enrollments-list">
          {enrollments.map((enrollment) => {
            const course = enrollment.course;
            const statusClass =
              enrollment.status === 'ENROLLED'
                ? 'sc-status-enrolled'
                : 'sc-status-neutral';

            return (
              <article key={enrollment.id} className="sc-card sc-enrollment-card">
                <div className="sc-enrollment-main">
                  <div className="sc-enrollment-badges">
                    <span className={`sc-status-badge ${statusClass}`}>
                      {enrollment.status || 'ENROLLED'}
                    </span>
                    {course?.category && (
                      <span className="sc-category-badge">{course.category}</span>
                    )}
                  </div>

                  <h2 className="sc-enrollment-title">
                    {course?.title ||
                      `Course #${enrollment.courseId} (Details currently unavailable)`}
                  </h2>

                  <dl className="sc-enrollment-meta">
                    <div>
                      <dt>Enrolled On</dt>
                      <dd>{formatDate(enrollment.enrollmentDate)}</dd>
                    </div>
                    {course ? (
                      <>
                        <div>
                          <dt>Trainer</dt>
                          <dd>{course.trainer}</dd>
                        </div>
                        <div>
                          <dt>Duration</dt>
                          <dd>{course.duration}</dd>
                        </div>
                        <div>
                          <dt>Fee</dt>
                          <dd>{formatFee(course.fee)}</dd>
                        </div>
                      </>
                    ) : (
                      <div>
                        <dt>Course ID</dt>
                        <dd>#{enrollment.courseId}</dd>
                      </div>
                    )}
                  </dl>
                </div>

                <div className="sc-enrollment-actions">
                  <Link
                    to={`/courses/${enrollment.courseId}`}
                    className="sc-btn sc-btn-outline sc-btn-sm"
                  >
                    View Course
                  </Link>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}

export default MyEnrollmentsPage;
