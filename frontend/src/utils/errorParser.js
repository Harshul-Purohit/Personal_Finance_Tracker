/**
 * Normalizes Axios HTTP and network errors into safe user-facing messages and field errors.
 */
export function parseApiError(error) {
  if (!error?.response) {
    if (error?.code === 'ECONNABORTED') {
      return {
        status: 0,
        message: 'The request timed out. Please try again.',
        fieldErrors: {},
      };
    }
    return {
      status: 0,
      message: 'Unable to connect to the server. Please verify the backend is running.',
      fieldErrors: {},
    };
  }

  const { status, data } = error.response;
  const fieldErrors =
    data?.fieldErrors && typeof data.fieldErrors === 'object' ? data.fieldErrors : {};

  if (status === 503) {
    return {
      status,
      message: data?.message || 'Service is temporarily unavailable. Please try again shortly.',
      fieldErrors,
    };
  }

  if (status >= 500) {
    return {
      status,
      message: 'An unexpected server error occurred. Please try again.',
      fieldErrors: {},
    };
  }

  return {
    status,
    message: data?.message || 'Request could not be completed.',
    fieldErrors,
  };
}
