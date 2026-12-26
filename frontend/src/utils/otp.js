/** OTP 输入清洗工具（input-otp 风格组件使用） */
export function sanitizeOtp(value, { length = 6, numeric = true } = {}) {
  let text = String(value ?? '')
  if (numeric) text = text.replace(/\D+/g, '')
  else text = text.replace(/[^a-zA-Z0-9]+/g, '').toUpperCase()
  return text.slice(0, Math.max(0, length))
}
