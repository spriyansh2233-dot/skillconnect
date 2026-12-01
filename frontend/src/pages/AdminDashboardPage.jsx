import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { courseApi } from '../api/courseApi';
import { extractApiError } from '../api/httpClients';
import AlertBanner from '../components/AlertBanner';
import CourseForm from '../components/CourseForm';
import { formatFee } from '../utils/formatters';

export function AdminDashboardPage() {
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [formMode, setFormMode] = useState(null); // null | 'create' | 'edit'
  const [editingCourse, setEditingCourse] = useState(null);

  const [confirmDeleteId, setConfirmDeleteId] = useState(null);
  const [deletingId, setDeletingId] = useState(null);

  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const fetchCourses = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await courseApi.getAllCourses();
      setCourses(Array.isArray(data) ? data : []);
    } catch (err) {
      setLoadError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchCourses();
  }, [fetchCourses]);

  function handleOpenCreate() {
    if (formMode === 'create') {
      setFormMode(null);
      setEditingCourse(null);
      return;
    }
    setFeedback({ type: '', message: '' });
    setEditingCourse(null);
    setFormMode('create');
  }

  function handleOpenEdit(course) {
    setFeedback({ type: '', message: '' });
    setConfirmDeleteId(null);
    setEditingCourse(course);
    setFormMode('edit');
  }

  function handleCancelForm() {
    setFormMode(null);
    setEditingCourse(null);
  }

  async function handleFormSubmit(payload) {
    if (formMode === 'edit' && editingCourse) {
      const updated = await courseApi.updateCourse(editingCourse.id, payload);
      setFeedback({
        type: 'success',
        message: `Updated course "${updated.title}".`,
      });
    } else {
      const created = await courseApi.createCourse(payload);
      setFeedback({
        type: 'success',
        message: `Created course "${created.title}".`,
      });
    }
    setFormMode(null);
    setEditingCourse(null);
    await fetchCourses();
  }

  async function handleConfirmDelete(course) {
    setFeedback({ type: '', message: '' });
    setDeletingId(course.id);
    try {
      await courseApi.deleteCourse(course.id);
      if (editingCourse?.id === course.id) {
        setFormMode(null);
        setEditingCourse(null);
      }
      setConfirmDeleteId(null);
      setFeedback({
        type: 'success',
        message: `Deleted course "${course.title}".`,
      });
      await fetchCourses();
    } catch (err) {
      setFeedback({
        type: 'error',
        message: extractApiError(err).message,
      });
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <section className="sc-page">
      <div className="sc-page-header">
        <div>
          <span className="sc-badge">Admin Console</span>
          <h1 className="sc-page-title">Course Management</h1>
          <p className="sc-subtitle">
            Create, update, and remove courses across the SkillConnect catalog.
          </p>
        </div>

        <div className="sc-admin-header-actions">
          {!loading && !loadError && (
            <div className="sc-count-pill">
              {courses.length} {courses.length === 1 ? 'Total Course' : 'Total Courses'}
            </div>
          )}
          <button type="button" className="sc-btn sc-btn-primary" onClick={handleOpenCreate}>
            {formMode === 'create' ? 'Close Form' : '+ Add New Course'}
          </button>
        </div>
      </div>

      {feedback.message && (
        <AlertBanner
          type={feedback.type || 'info'}
          message={feedback.message}
          onDismiss={() => setFeedback({ type: '', message: '' })}
        />
      )}

      {formMode && (
        <CourseForm
          initialCourse={formMode === 'edit' ? editingCourse : null}
          onSubmit={handleFormSubmit}
          onCancel={handleCancelForm}
        />
      )}

      {loadError && (
        <div className="sc-error-stack">
          <AlertBanner type="error" title="Could not load courses" message={loadError} />
          <div>
            <button
              type="button"
              className="sc-btn sc-btn-outline sc-btn-sm"
              onClick={fetchCourses}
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
            <p className="sc-loading-text">Loading course inventory...</p>
          </div>
        </div>
      ) : !loadError && courses.length === 0 ? (
        <div className="sc-card sc-empty-state">
          <h2>No courses found</h2>
          <p className="sc-subtitle">
            Click &ldquo;+ Add New Course&rdquo; above to publish the first course in the catalog.
          </p>
        </div>
      ) : (
        <div className="sc-card sc-table-card">
          <div className="sc-table-wrapper">
            <table className="sc-table">
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Category</th>
                  <th>Trainer</th>
                  <th>Duration</th>
                  <th>Fee</th>
                  <th className="sc-table-actions-col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {courses.map((course) => {
                  const isConfirming = confirmDeleteId === course.id;
                  const isDeleting = deletingId === course.id;

                  return (
                    <tr key={course.id}>
                      <td>
                        <Link to={`/courses/${course.id}`} className="sc-table-title-link">
                          {course.title}
                        </Link>
                      </td>
                      <td>
                        <span className="sc-category-badge">{course.category}</span>
                      </td>
                      <td>{course.trainer}</td>
                      <td>{course.duration}</td>
                      <td className="sc-table-fee">{formatFee(course.fee)}</td>
                      <td className="sc-table-actions-cell">
                        {isConfirming ? (
                          <div className="sc-inline-confirm">
                            <button
                              type="button"
                              className="sc-btn sc-btn-danger sc-btn-sm"
                              onClick={() => handleConfirmDelete(course)}
                              disabled={isDeleting}
                            >
                              {isDeleting ? 'Deleting...' : 'Confirm Delete'}
                            </button>
                            <button
                              type="button"
                              className="sc-btn sc-btn-outline sc-btn-sm"
                              onClick={() => setConfirmDeleteId(null)}
                              disabled={isDeleting}
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <div className="sc-table-row-actions">
                            <button
                              type="button"
                              className="sc-btn sc-btn-outline sc-btn-sm"
                              onClick={() => handleOpenEdit(course)}
                              disabled={deletingId !== null}
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              className="sc-btn sc-btn-danger-outline sc-btn-sm"
                              onClick={() => setConfirmDeleteId(course.id)}
                              disabled={deletingId !== null}
                            >
                              Delete
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  );
}

export default AdminDashboardPage;
