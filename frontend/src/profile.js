export function profileNameError(name) {
  if (!name.trim() || name.trim().length > 100) return '이름은 공백을 제외하고 1~100자로 입력해 주세요.'
  return ''
}

export function passwordChangeError({ currentPassword, newPassword, confirmation }) {
  if (!currentPassword) return '현재 비밀번호를 입력해 주세요.'
  if (newPassword.length < 10 || new TextEncoder().encode(newPassword).length > 72) return '새 비밀번호는 10자 이상, UTF-8 기준 72바이트 이하여야 합니다.'
  if (newPassword !== confirmation) return '새 비밀번호 확인이 일치하지 않습니다.'
  return ''
}

export function postsByUser(posts, userId) {
  if (userId == null) return []
  return posts.filter(post => post.author?.id === userId)
}
