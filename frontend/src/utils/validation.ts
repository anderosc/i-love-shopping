export function validatePassword(password: string, repeatedPassword?: string) {
  if (repeatedPassword !== undefined && password !== repeatedPassword) {
    return 'Passwords do not match.'
  }

  if (password.length < 8) {
    return 'Password must be 8 characters long.'
  }

  if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+$/.test(password)) {
    return 'Password must contain at least one uppercase letter, one lowercase letter and one number.'
  }

  return ''
}
