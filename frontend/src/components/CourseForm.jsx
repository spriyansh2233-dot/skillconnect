import { useEffect, useState } from 'react';
import { extractApiError } from '../api/httpClients';
import AlertBanner from './AlertBanner';

const EMPTY_FORM = {
  title: '',
  category: '',
  trainer: '',
  duration: '',
  fee: '',
  description: '',
};

function toFormValues(course) {
  if (!course) {
    return { ...EMPTY_FORM };
  }
  return {
    title: course.title ?? '',
    category: course.category ?? '',
    trainer: course.trainer ?? '',
    duration: course.duration ?? '',
    fee: course.fee !== null && course.fee !== undefined ? String(course.fee) : '',
    description: course.description ?? '',
  };
}

function validateCourseForm(values) {
  const errors = {};
  const title = values.title.trim();
  const category = values.category.trim();
  const trainer = values.trainer.trim();
  const duration = values.duration.trim();
  const description = values.description.trim();
  const feeText = String(values.fee).trim();

  if (!title) {
    errors.title = 'Course title is required.';
  } else if (title.length < 3 || title.length > 150) {
    errors.title = 'Title must be between 3 and 150 characters.';
  }

  if (!category) {
    errors.category = 'Category is required.';
  } else if (category.length < 2 || category.length > 100) {
    errors.category = 'Category must be between 2 and 100 characters.';
  }

  if (!trainer) {
    errors.trainer = 'Trainer name is required.';
  } else if (trainer.length < 2 || trainer.length > 100) {
    errors.trainer = 'Trainer name must be between 2 and 100 characters.';
  }

  if (!duration) {
    errors.duration = 'Duration is required.';
  } else if (duration.length < 2 || duration.length > 50) {
    errors.duration = 'Duration must be between 2 and 50 characters.';
  }

  if (!feeText) {
    errors.fee = 'Course fee is required.';
  } else {
    const parsedFee = Number(feeText);
    if (!Number.isFinite(parsedFee) || parsedFee < 0) {
      errors.fee = 'Fee must be a valid number greater than or equal to 0.';
    }
  }

  if (!description) {
    errors.description = 'Description is required.';
  } else if (description.length < 10 || description.length > 5000) {
    errors.description = 'Description must be between 10 and 5000 characters.';
  }

  return errors;
}

export function CourseForm({ initialCourse = null, onSubmit, onCancel }) {
  const isEditMode = Boolean(initialCourse);

  const [values, setValues] = useState(() => toFormValues(initialCourse));
  const [fieldErrors, setFieldErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setValues(toFormValues(initialCourse));
    setFieldErrors({});
    setApiError('');
  }, [initialCourse]);

  function handleChange(event) {
    const { name, value } = event.target;
    setValues((prev) => ({ ...prev, [name]: value }));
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

    const validationErrors = validateCourseForm(values);
    if (Object.keys(validationErrors).length > 0) {
      setFieldErrors(validationErrors);
      return;
    }

    setSubmitting(true);
    try {
      await onSubmit({
        title: values.title.trim(),
        category: values.category.trim(),
        trainer: values.trainer.trim(),
        duration: values.duration.trim(),
        fee: Number(values.fee),
        description: values.description.trim(),
      });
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
    <div className="sc-card sc-form-card">
      <div className="sc-form-card-header">
        <div>
          <span className="sc-badge">{isEditMode ? 'Edit Course' : 'New Course'}</span>
          <h2>{isEditMode ? `Update "${initialCourse.title}"` : 'Add a New Course'}</h2>
        </div>
        {onCancel && (
          <button
            type="button"
            className="sc-btn sc-btn-ghost sc-btn-sm"
            onClick={onCancel}
            disabled={submitting}
          >
            Cancel
          </button>
        )}
      </div>

      <AlertBanner
        type="error"
        message={apiError}
        onDismiss={() => setApiError('')}
      />

      <form className="sc-form" onSubmit={handleSubmit} noValidate>
        <div className="sc-form-grid">
          <div className="sc-form-group">
            <label htmlFor="course-title" className="sc-label">
              Course Title
            </label>
            <input
              id="course-title"
              name="title"
              type="text"
              className={`sc-input ${fieldErrors.title ? 'sc-input-error' : ''}`}
              placeholder="e.g., Spring Boot Microservices Mastery"
              value={values.title}
              onChange={handleChange}
              disabled={submitting}
            />
            {fieldErrors.title && <p className="sc-field-error">{fieldErrors.title}</p>}
          </div>

          <div className="sc-form-group">
            <label htmlFor="course-category" className="sc-label">
              Category
            </label>
            <input
              id="course-category"
              name="category"
              type="text"
              className={`sc-input ${fieldErrors.category ? 'sc-input-error' : ''}`}
              placeholder="e.g., Backend Development"
              value={values.category}
              onChange={handleChange}
              disabled={submitting}
            />
            {fieldErrors.category && <p className="sc-field-error">{fieldErrors.category}</p>}
          </div>

          <div className="sc-form-group">
            <label htmlFor="course-trainer" className="sc-label">
              Trainer Name
            </label>
            <input
              id="course-trainer"
              name="trainer"
              type="text"
              className={`sc-input ${fieldErrors.trainer ? 'sc-input-error' : ''}`}
              placeholder="e.g., Ananya Verma"
              value={values.trainer}
              onChange={handleChange}
              disabled={submitting}
            />
            {fieldErrors.trainer && <p className="sc-field-error">{fieldErrors.trainer}</p>}
          </div>

          <div className="sc-form-group">
            <label htmlFor="course-duration" className="sc-label">
              Duration
            </label>
            <input
              id="course-duration"
              name="duration"
              type="text"
              className={`sc-input ${fieldErrors.duration ? 'sc-input-error' : ''}`}
              placeholder="e.g., 8 Weeks"
              value={values.duration}
              onChange={handleChange}
              disabled={submitting}
            />
            {fieldErrors.duration && <p className="sc-field-error">{fieldErrors.duration}</p>}
          </div>

          <div className="sc-form-group">
            <label htmlFor="course-fee" className="sc-label">
              Course Fee (INR)
            </label>
            <input
              id="course-fee"
              name="fee"
              type="number"
              min="0"
              step="0.01"
              className={`sc-input ${fieldErrors.fee ? 'sc-input-error' : ''}`}
              placeholder="e.g., 4999"
              value={values.fee}
              onChange={handleChange}
              disabled={submitting}
            />
            {fieldErrors.fee && <p className="sc-field-error">{fieldErrors.fee}</p>}
          </div>
        </div>

        <div className="sc-form-group">
          <label htmlFor="course-description" className="sc-label">
            Description
          </label>
          <textarea
            id="course-description"
            name="description"
            rows={4}
            className={`sc-input sc-textarea ${fieldErrors.description ? 'sc-input-error' : ''}`}
            placeholder="Describe the curriculum, key takeaways, and target learners (minimum 10 characters)..."
            value={values.description}
            onChange={handleChange}
            disabled={submitting}
          />
          {fieldErrors.description && (
            <p className="sc-field-error">{fieldErrors.description}</p>
          )}
        </div>

        <div className="sc-form-actions">
          {onCancel && (
            <button
              type="button"
              className="sc-btn sc-btn-outline"
              onClick={onCancel}
              disabled={submitting}
            >
              Cancel
            </button>
          )}
          <button type="submit" className="sc-btn sc-btn-primary" disabled={submitting}>
            {submitting
              ? isEditMode
                ? 'Saving Changes...'
                : 'Creating Course...'
              : isEditMode
                ? 'Save Changes'
                : 'Create Course'}
          </button>
        </div>
      </form>
    </div>
  );
}

export default CourseForm;
