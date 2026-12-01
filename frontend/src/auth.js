export function registrationError({ username, displayName, password, confirmation }) {
  if (!/^[A-Za-z0-9._-]{3,80}$/.test(username.trim())) return '아이디는 영문, 숫자, 점, 밑줄, 하이픈으로 3~80자여야 합니다.'
  if (!displayName.trim() || displayName.trim().length > 100) return '이름은 공백을 제외하고 1~100자로 입력해 주세요.'
  const passwordBytes = new TextEncoder().encode(password).length
  if (password.length < 10 || passwordBytes > 72) return '비밀번호는 10자 이상, UTF-8 기준 72바이트 이하여야 합니다.'
  if (password !== confirmation) return '비밀번호 확인이 일치하지 않습니다.'
  return ''
}
