// Same rules as the server, checked first in the browser for quick feedback.
// The server still checks everything; these messages match the server's.

const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/
const PH_MOBILE = /^09\d{9}$/

export function validateRegistration({ fullName, email, mobile }) {
  const errors = {}
  if (!fullName.trim()) errors.fullName = 'Enter your full name.'
  else if (fullName.trim().length > 100) errors.fullName = 'Full name must be 100 characters or fewer.'

  if (!email.trim()) errors.email = 'Enter your email address.'
  else if (!EMAIL.test(email.trim())) errors.email = 'Enter a valid email, like name@example.com.'

  if (!mobile.trim()) errors.mobile = 'Enter your mobile number.'
  else if (!PH_MOBILE.test(mobile.trim()))
    errors.mobile = 'Enter an 11-digit mobile number starting with 09, like 09171234567.'

  return errors
}
