import axios from 'axios'

// Errors already written to the console. getErrorMessage is often called while rendering, which can
// happen many times for the same error; a WeakSet lets us log each one only once (and doesn't keep it alive).
const reported = new WeakSet()

// Turns an error into a message for the user.
// messagesByStatus lets each form say what a given HTTP status means in its context, e.g. { 409: 'Email taken' }.
export function getErrorMessage(error, messagesByStatus = {}) {
  if (!axios.isAxiosError(error)) {
    // Not an HTTP problem at all, but a bug in our code (e.g. a TypeError) that ended up in a catch.
    // Logged so it can be found in DevTools. Axios errors are never logged: they contain the request config,
    // including the Authorization header with the JWT.
    if (error instanceof Object && !reported.has(error)) {
      reported.add(error)
      console.error('Unexpected error:', error)
    }
    return 'Something went wrong. Please try again.'
  }
  if (!error.response) {
    // The request was sent, but no response came back: server down, no network, blocked by an extension...
    return "Can't reach the server. Check your connection and try again."
  }
  return messagesByStatus[error.response.status] ?? 'Something went wrong. Please try again.'
}

// Validation errors from the backend (400 ProblemDetail with an "errors" map, see GlobalExceptionHandler),
// e.g. { amount: 'must be greater than 0' }. Empty object for any other error.
export function getFieldErrors(error) {
  if (error.response?.status !== 400) return {}
  return error.response.data?.errors ?? {}
}
