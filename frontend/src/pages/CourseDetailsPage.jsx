import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { courseApi } from '../api/courseApi';
import { enrollmentApi } from '../api/enrollmentApi';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import { useAuth } from '../context/AuthContext';
import { formatDate, formatFee } from '../utils/formatters';

export function CourseDetailsPage() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { user, isAuthenticated, isStudent, isAdmin } = useAuth();

  const [course, setCourse] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [enrolled, setEnrolled] = useState(false);
  const [checkingEnrollment, setCheckingEnrollment] = useState(false);
  const [enrolling, setEnrolling] = useState(false);
  const [enrollSuccess, setEnrollSuccess] = useState('');
  const [enrollError, setEnrollError] = useState('');

  const fetchCourseDetails = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await courseApi.getCourseById(id);
      setCourse(data);
    } catch (err) {
      setCourse(null);
      setLoadError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    fetchCourseDetails();
  }, [fetchCourseDetails]);

  useEffect(() => {
    if (!isStudent || !user?.id || !course?.id) {
      setEnrolled(false);
      return;
    }

    let cancelled = false;

    async function loadEnrollmentStatus() {
      setCheckingEnrollment(true);
      try {
        const result = await enrollmentApi.checkEnrollment(user.id, course.id);
        if (!cancelled) {
          setEnrolled(Boolean(result?.enrolled));
        }
      } catch {
        if (!cancelled) {
          setEnrolled(false);
        }
      } finally {
        if (!cancelled) {
          setCheckingEnrollment(false);
        }
      }
    }

    loadEnrollmentStatus();

    return () => {
      cancelled = true;
    };
  }, [isStudent, user?.id, course?.id]);

  async function handleEnroll() {
    setEnrollError('');
    setEnrollSuccess('');
    setEnrolling(true);

    try {
      await enrollmentApi.enrollInCourse(id);
      setEnrolled(true);
      setEnrollSuccess(`Successfully enrolled in "${course?.title}".`);
    } catch (err) {
      const parsed = extractApiError(err);
      if (parsed.status === 409) {
        setEnrolled(true);
      }
      setEnrollError(parsed.message);
    } finally {
      setEnrolling(false);
    }
  }

  function handleLoginToEnroll() {
    navigate('/login', { state: { from: location } });
  }

  if (loading) {
    return (
      <section className="sc-page-center" aria-busy="true" aria-live="polite">
        <div className="sc-loading-card">
          <span className="sc-spinner" aria-hidden="true" />
          <p className="sc-loading-text">Loading course details...</p>
        </div>
      </section>
    );
  }

  if (loadError || !course) {
    return (
      <section className="sc-page">
        <div>
          <Link to="/courses" className="sc-back-link">
            ← Back to Courses
          </Link>
        </div>
        <div className="sc-card sc-stub-card">
          <AlertBanner
            type="error"
            title="Unable to load course"
            message={loadError || 'Course not found.'}
          />
          <div className="sc-stub-actions" style={{ marginTop: '1rem' }}>
            <Link to="/courses" className="sc-btn sc-btn-primary sc-btn-sm">
              Back to Courses
            </Link>
            <button
              type="button"
              className="sc-btn sc-btn-outline sc-btn-sm"
              onClick={fetchCourseDetails}
            >
              Retry
            </button>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="sc-page">
      <div>
        <Link to="/courses" className="sc-back-link">
          ← Back to Courses
        </Link>
      </div>

      {enrollSuccess && (
        <AlertBanner
          type="success"
          message={enrollSuccess}
          onDismiss={() => setEnrollSuccess('')}
        />
      )}

      {enrollError && (
        <AlertBanner
          type="error"
          message={enrollError}
          onDismiss={() => setEnrollError('')}
        />
      )}

      <div className="sc-details-layout">
        <article className="sc-card sc-details-main">
          <div className="sc-details-header">
            <span className="sc-category-badge">{course.category}</span>
            <h1>{course.title}</h1>
          </div>

          <div className="sc-details-section">
            <h2>About This Course</h2>
            <p className="sc-details-description">{course.description}</p>
          </div>

          <dl className="sc-details-specs">
            <div className="sc-spec-item">
              <dt>Trainer</dt>
              <dd>{course.trainer}</dd>
            </div>
            <div className="sc-spec-item">
              <dt>Duration</dt>
              <dd>{course.duration}</dd>
            </div>
            <div className="sc-spec-item">
              <dt>Course Fee</dt>
              <dd>{formatFee(course.fee)}</dd>
            </div>
            {course.createdAt && (
              <div className="sc-spec-item">
                <dt>Published</dt>
                <dd>{formatDate(course.createdAt)}</dd>
              </div>
            )}
          </dl>
        </article>

        <aside className="sc-card sc-details-sidebar">
          <div className="sc-sidebar-price-row">
            <span className="sc-sidebar-label">Program Fee</span>
            <strong className="sc-sidebar-price">{formatFee(course.fee)}</strong>
          </div>

          <ul className="sc-sidebar-highlights">
            <li>Instructor-led training by {course.trainer}</li>
            <li>Duration: {course.duration}</li>
            <li>Category: {course.category}</li>
          </ul>

          <div className="sc-enrollment-action">
            {!isAuthenticated && (
              <>
                <button
                  type="button"
                  className="sc-btn sc-btn-primary sc-btn-block"
                  onClick={handleLoginToEnroll}
                >
                  Login to Enroll
                </button>
                <p className="sc-helper-text">
                  Sign in with a student account to enroll in this course.
                </p>
              </>
            )}

            {isStudent && (
              <>
                {checkingEnrollment ? (
                  <div className="sc-inline-status">
                    <span className="sc-spinner sc-spinner-sm" aria-hidden="true" />
                    <span>Checking enrollment status...</span>
                  </div>
                ) : enrolled ? (
                  <div className="sc-enrolled-box">
                    <span className="sc-status-badge sc-status-enrolled">Already Enrolled</span>
                    <p className="sc-helper-text">
                      You have an active enrollment for this course.
                    </p>
                    <Link to="/my-enrollments" className="sc-btn sc-btn-outline sc-btn-block">
                      Go to My Enrollments
                    </Link>
                  </div>
                ) : (
                  <button
                    type="button"
                    className="sc-btn sc-btn-primary sc-btn-block"
                    onClick={handleEnroll}
                    disabled={enrolling}
                  >
                    {enrolling && <span className="sc-spinner sc-spinner-light" aria-hidden="true" />}
                    <span>{enrolling ? 'Enrolling...' : 'Enroll Now'}</span>
                  </button>
                )}
              </>
            )}

            {isAdmin && (
              <div className="sc-admin-enroll-note">
                <AlertBanner
                  type="info"
                  message="Administrators manage the course catalog rather than enroll in courses."
                />
                <Link to="/admin" className="sc-btn sc-btn-outline sc-btn-block">
                  Go to Admin Dashboard
                </Link>
              </div>
            )}
          </div>
        </aside>
      </div>
    </section>
  );
}

export default CourseDetailsPage;
