import test from 'node:test'
import assert from 'node:assert/strict'
import { request } from '../src/api.js'

test('explains an empty error response when the backend is unavailable', async () => {
  const originalFetch = globalThis.fetch
  globalThis.fetch = async () => new Response('', { status: 500 })
  try {
    await assert.rejects(request('/posts'), /서버.*연결/)
  } finally { globalThis.fetch = originalFetch }
})

test('preserves unauthorized status so an expired session can return to login', async () => {
  const originalFetch = globalThis.fetch
  globalThis.fetch = async () => new Response('{"message":"로그인이 필요합니다."}', { status: 401 })
  try {
    await assert.rejects(request('/posts'), error => error.status === 401 && error.message === '로그인이 필요합니다.')
  } finally { globalThis.fetch = originalFetch }
})

test('gives a useful message when a network request fails', async () => {
  const originalFetch = globalThis.fetch
  globalThis.fetch = async () => { throw new TypeError('Failed to fetch') }
  try {
    await assert.rejects(request('/posts'), /서버.*연결/)
  } finally { globalThis.fetch = originalFetch }
})
