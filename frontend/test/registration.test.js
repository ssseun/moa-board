import test from 'node:test'
import assert from 'node:assert/strict'
import * as auth from '../src/auth.js'

const valid = { username: 'member-1', displayName: '홍길동', password: 'password1234', confirmation: 'password1234' }

test('회원가입 양식은 정상 입력을 허용한다', () => {
  assert.equal(auth.registrationError(valid), '')
})

test('허용하지 않는 아이디와 공백 이름을 거부한다', () => {
  assert.match(auth.registrationError({ ...valid, username: '한글아이디' }), /아이디/)
  assert.match(auth.registrationError({ ...valid, displayName: '   ' }), /이름/)
})

test('비밀번호 확인 불일치와 바이트 길이 초과를 거부한다', () => {
  assert.match(auth.registrationError({ ...valid, confirmation: 'different' }), /일치/)
  assert.match(auth.registrationError({ ...valid, password: '가'.repeat(25), confirmation: '가'.repeat(25) }), /72/)
})
