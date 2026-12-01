import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { courseApi } from '../api/courseApi';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import { formatFee, truncateText } from '../utils/formatters';

function extractUniqueCategories(courseList) {
  const unique = new Set();
  for (const course of courseList) {
    if (course?.category) {
      unique.add(course.category.trim());
    }
  }
  return Array.from(unique).sort((a, b) => a.localeCompare(b));
}

export function CoursesPage() {
  const location = useLocation();
  const navigate = useNavigate();

  const [authMessage, setAuthMessage] = useState(() => location.state?.authMessage || '');
  const [courses, setCourses] = useState([]);
  const [categories, setCategories] = useState([]);
  const [searchTitle, setSearchTitle] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [hasActiveFilter, setHasActiveFilter] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (location.state?.authMessage) {
      setAuthMessage(location.state.authMessage);
    }
  }, [location.state?.authMessage]);

  function handleDismissAuthMessage() {
    setAuthMessage('');
    if (location.state?.authMessage) {
      navigate(location.pathname, { replace: true, state: {} });
    }
  }

  const fetchCourses = useCallback(async ({ title = '', category = '' } = {}) => {
    setLoading(true);
    setError('');
    const trimmedTitle = title.trim();
    const trimmedCategory = category.trim();
    const filtering = Boolean(trimmedTitle || trimmedCategory);

    try {
      const data = filtering
        ? await courseApi.searchCourses({ title: trimmedTitle, category: trimmedCategory })
        : await courseApi.getAllCourses();

      const list = Array.isArray(data) ? data : [];
      setCourses(list);
      setHasActiveFilter(filtering);

      if (!filtering) {
        setCategories(extractUniqueCategories(list));
      } else {
        setCategories((prev) => {
          const merged = new Set([...prev, ...extractUniqueCategories(list)]);
          return Array.from(merged).sort((a, b) => a.localeCompare(b));
        });
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchCourses();
  }, [fetchCourses]);

  function handleSearchSubmit(event) {
    event.preventDefault();
    fetchCourses({ title: searchTitle, category: selectedCategory });
  }

  function handleReset() {
    setSearchTitle('');
    setSelectedCategory('');
    fetchCourses({ title: '', category: '' });
  }

  function handleRetry() {
    fetchCourses({ title: searchTitle, category: selectedCategory });
  }

  return (
    <section className="sc-page">
      {authMessage && (
        <AlertBanner type="info" message={authMessage} onDismiss={handleDismissAuthMessage} />
      )}

      <div className="sc-page-header">
        <div>
          <span className="sc-badge">Course Catalog</span>
          <h1 className="sc-page-title">Explore SkillConnect Courses</h1>
          <p className="sc-subtitle">
            Browse industry-aligned training programs and enroll in your next cohort.
          </p>
        </div>
        {!loading && !error && (
          <div className="sc-count-pill" aria-live="polite">
            {courses.length} {courses.length === 1 ? 'Course' : 'Courses'}
          </div>
        )}
      </div>

      <form className="sc-search-bar" onSubmit={handleSearchSubmit}>
        <div className="sc-search-field sc-search-field-grow">
          <label htmlFor="course-search-title" className="sc-label">
            Title
          </label>
          <input
            id="course-search-title"
            type="text"
            className="sc-input"
            placeholder="Search by course title (e.g., Spring Boot, React)..."
            value={searchTitle}
            onChange={(event) => setSearchTitle(event.target.value)}
            disabled={loading}
          />
        </div>

        <div className="sc-search-field">
          <label htmlFor="course-search-category" className="sc-label">
            Category
          </label>
          <select
            id="course-search-category"
            className="sc-input sc-select"
            value={selectedCategory}
            onChange={(event) => setSelectedCategory(event.target.value)}
            disabled={loading}
          >
            <option value="">All Categories</option>
            {categories.map((category) => (
              <option key={category} value={category}>
                {category}
              </option>
            ))}
          </select>
        </div>

        <div className="sc-search-actions">
          <button type="submit" className="sc-btn sc-btn-primary" disabled={loading}>
            Search
          </button>
          <button
            type="button"
            className="sc-btn sc-btn-outline"
            onClick={handleReset}
            disabled={loading || (!searchTitle && !selectedCategory && !hasActiveFilter)}
          >
            Clear
          </button>
        </div>
      </form>

      {error && (
        <div className="sc-error-stack">
          <AlertBanner type="error" title="Could not load courses" message={error} />
          <div>
            <button type="button" className="sc-btn sc-btn-outline sc-btn-sm" onClick={handleRetry}>
              Retry
            </button>
          </div>
        </div>
      )}

      {loading ? (
        <div className="sc-page-center" aria-busy="true" aria-live="polite">
          <div className="sc-loading-card">
            <span className="sc-spinner" aria-hidden="true" />
            <p className="sc-loading-text">Loading courses...</p>
          </div>
        </div>
      ) : !error && courses.length === 0 ? (
        <div className="sc-card sc-empty-state">
          <h2>{hasActiveFilter ? 'No matching courses found' : 'No courses available yet'}</h2>
          <p className="sc-subtitle">
            {hasActiveFilter
              ? 'Try clearing or adjusting your title and category filters.'
              : 'Check back soon or ask an administrator to publish new courses.'}
          </p>
          {hasActiveFilter && (
            <div>
              <button type="button" className="sc-btn sc-btn-outline" onClick={handleReset}>
                Reset Filters
              </button>
            </div>
          )}
        </div>
      ) : (
        <div className="sc-courses-grid">
          {courses.map((course) => (
            <article key={course.id} className="sc-card sc-course-card">
              <div className="sc-course-card-top">
                <span className="sc-category-badge">{course.category}</span>
                <span className="sc-course-fee">{formatFee(course.fee)}</span>
              </div>

              <h2 className="sc-course-title">{course.title}</h2>
              <p className="sc-course-description">{truncateText(course.description, 130)}</p>

              <dl className="sc-course-meta">
                <div className="sc-course-meta-item">
                  <dt>Trainer</dt>
                  <dd>{course.trainer}</dd>
                </div>
                <div className="sc-course-meta-item">
                  <dt>Duration</dt>
                  <dd>{course.duration}</dd>
                </div>
              </dl>

              <div className="sc-course-card-footer">
                <Link to={`/courses/${course.id}`} className="sc-btn sc-btn-primary sc-btn-block">
                  View Details
                </Link>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default CoursesPage;
