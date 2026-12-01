export function formatBytes(size) {
  if (!size) return '0 B'
  const unit = Math.min(Math.floor(Math.log(size) / Math.log(1024)), 3)
  return `${Number((size / 1024 ** unit).toFixed(1))} ${['B', 'KB', 'MB', 'GB'][unit]}`
}
export function canManage(user, author) {
  return !!user && (user.role === 'ADMIN' || user.id === author?.id)
}
export function errorMessage(data) { return data?.message || '요청을 처리하지 못했습니다.' }
export function formatDate(value) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat('ko-KR', { year: 'numeric', month: 'short', day: 'numeric' }).format(date)
}
