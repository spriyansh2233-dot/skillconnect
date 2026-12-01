import axios from 'axios';

export const TOKEN_STORAGE_KEY = 'skillconnect_token';
export const USER_STORAGE_KEY = 'skillconnect_user';

export const API_URLS = {
  AUTH: import.meta.env.VITE_AUTH_API_URL || 'http://localhost:8081',
  COURSE: import.meta.env.VITE_COURSE_API_URL || 'http://localhost:8082',
  ENROLLMENT: import.meta.env.VITE_ENROLLMENT_API_URL || 'http://localhost:8083',
};

/**
 * Creates a pre-configured Axios client for a SkillConnect microservice.
 * Attaches the stored JWT Bearer token on every outgoing request when present.
 */
export function createApiClient(baseURL) {
  const client = axios.create({
    baseURL,
    timeout: 10000,
    headers: {
      'Content-Type': 'application/json',
    },
  });

  client.interceptors.request.use(
    (config) => {
      const token = localStorage.getItem(TOKEN_STORAGE_KEY);
      if (token) {
        config.headers = config.headers ?? {};
        config.headers.Authorization = `Bearer ${token}`;
      }
      return config;
    },
    (error) => Promise.reject(error)
  );

  return client;
}

export const authClient = createApiClient(API_URLS.AUTH);
export const courseClient = createApiClient(API_URLS.COURSE);
export const enrollmentClient = createApiClient(API_URLS.ENROLLMENT);

/**
 * Normalizes Axios and Spring Boot ErrorResponse / ApiErrorResponse payloads
 * into a consistent { message, validationErrors, status, isNetworkError } object.
 */
export function extractApiError(error) {
  if (!error) {
    return {
      message: 'An unexpected error occurred.',
      validationErrors: {},
      status: null,
      isNetworkError: false,
    };
  }

  if (error.code === 'ECONNABORTED') {
    return {
      message: 'Request timed out. Please verify the backend service is running and try again.',
      validationErrors: {},
      status: null,
      isNetworkError: true,
    };
  }

  if (!error.response) {
    return {
      message: 'Unable to reach the server. Please check that the service is running on localhost.',
      validationErrors: {},
      status: null,
      isNetworkError: true,
    };
  }

  const { status, data } = error.response;
  const validationErrors =
    data && typeof data === 'object' && data.validationErrors && typeof data.validationErrors === 'object'
      ? data.validationErrors
      : {};

  let message =
    (data && typeof data === 'object' && typeof data.message === 'string' && data.message.trim()) ||
    '';

  if (!message) {
    if (status === 401) {
      message = 'Invalid credentials or expired session. Please sign in again.';
    } else if (status === 403) {
      message = 'You do not have permission to perform this action.';
    } else if (status === 404) {
      message = 'The requested resource was not found.';
    } else if (status === 409) {
      message = 'This action conflicts with an existing record.';
    } else if (status === 503) {
      message = 'A required downstream service is currently unavailable. Please try again shortly.';
    } else {
      message = `Request failed with status ${status}.`;
    }
  } else if (message === 'Validation failed' && Object.keys(validationErrors).length > 0) {
    message = 'Please fix the highlighted validation errors and try again.';
  }

  return {
    message,
    validationErrors,
    status,
    isNetworkError: false,
  };
}
