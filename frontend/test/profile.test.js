import test from 'node:test'
import assert from 'node:assert/strict'
import { profileNameError, passwordChangeError, postsByUser } from '../src/profile.js'

test('이름은 앞뒤 공백을 제외하고 입력해야 한다', () => {
  assert.match(profileNameError('   '), /이름/)
  assert.equal(profileNameError('  홍길동  '), '')
  assert.match(profileNameError('가'.repeat(101)), /100/)
})

test('비밀번호 변경은 현재 비밀번호와 일치하는 확인값이 필요하다', () => {
  assert.match(passwordChangeError({ currentPassword: '', newPassword: 'newpassword1', confirmation: 'newpassword1' }), /현재/)
  assert.match(passwordChangeError({ currentPassword: 'old', newPassword: 'short', confirmation: 'short' }), /10자/)
  assert.match(passwordChangeError({ currentPassword: 'old', newPassword: 'newpassword1', confirmation: 'mismatch' }), /일치/)
  assert.match(passwordChangeError({ currentPassword: 'old', newPassword: '가'.repeat(25), confirmation: '가'.repeat(25) }), /72/)
  assert.equal(passwordChangeError({ currentPassword: 'old', newPassword: 'newpassword1', confirmation: 'newpassword1' }), '')
})

test('작성한 게시글은 로그인한 사용자의 글만 표시한다', () => {
  const posts = [{ id: 1, author: { id: 7 } }, { id: 2, author: { id: 8 } }, { id: 3, author: null }]
  assert.deepEqual(postsByUser(posts, 7).map(post => post.id), [1])
})
