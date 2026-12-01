import test from 'node:test'
import assert from 'node:assert/strict'
import { formatBytes, canManage, errorMessage } from '../src/helpers.js'

test('formats attachment sizes for display', () => {
  assert.equal(formatBytes(0), '0 B')
  assert.equal(formatBytes(1536), '1.5 KB')
})
test('allows authors and admins to manage content', () => {
  assert.equal(canManage({ id: 1, role: 'USER' }, { id: 1 }), true)
  assert.equal(canManage({ id: 2, role: 'ADMIN' }, { id: 1 }), true)
  assert.equal(canManage({ id: 2, role: 'USER' }, { id: 1 }), false)
})
test('surfaces useful server errors with a safe fallback', () => {
  assert.equal(errorMessage({ message: '오류' }), '오류')
  assert.equal(errorMessage({}), '요청을 처리하지 못했습니다.')
})
