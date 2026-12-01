<script setup>
import { ref, watch } from 'vue'
import { request } from './api.js'
import { formatDate } from './helpers.js'
import { profileNameError, passwordChangeError } from './profile.js'

const props = defineProps({ user: { type: Object, required: true }, posts: { type: Array, default: () => [] } })
const emit = defineEmits(['updated', 'expired', 'open-post'])
const name = ref(props.user.displayName)
const password = ref({ currentPassword: '', newPassword: '', confirmation: '' })
const nameBusy = ref(false), passwordBusy = ref(false)
const nameError = ref(''), nameNotice = ref(''), passwordError = ref(''), passwordNotice = ref('')
watch(() => props.user.displayName, value => { name.value = value })

function handleError(error, target) {
  if (error.status === 401) emit('expired')
  else target.value = error.message || '요청을 처리하지 못했습니다.'
}
async function saveName() {
  nameError.value = profileNameError(name.value); nameNotice.value = ''
  if (nameError.value) return
  nameBusy.value = true
  try {
    const updated = await request('/account/profile', { method: 'PUT', body: JSON.stringify({ displayName: name.value.trim() }) })
    emit('updated', updated)
    nameNotice.value = '이름이 변경되었습니다.'
  } catch (error) { handleError(error, nameError) } finally { nameBusy.value = false }
}
async function savePassword() {
  passwordError.value = passwordChangeError(password.value); passwordNotice.value = ''
  if (passwordError.value) return
  passwordBusy.value = true
  try {
    const { currentPassword, newPassword } = password.value
    await request('/account/password', { method: 'PUT', body: JSON.stringify({ currentPassword, newPassword }) })
    password.value = { currentPassword: '', newPassword: '', confirmation: '' }
    passwordNotice.value = '비밀번호가 변경되었습니다. 현재 로그인은 유지됩니다.'
  } catch (error) { handleError(error, passwordError) } finally { passwordBusy.value = false }
}
</script>

<template>
  <section class="page-heading"><div><div class="eyebrow">MY ACCOUNT <span>✳</span></div><h1>마이페이지<span class="heading-dot">.</span></h1><p>계정 정보와 내가 쓴 게시글을 확인하세요.</p></div></section>
  <div class="profile-layout">
    <section class="form-card profile-info" aria-labelledby="profile-title">
      <div class="profile-card-heading"><div class="profile-avatar" aria-hidden="true">{{ (user.displayName || user.username).slice(0, 1) }}</div><div><h2 id="profile-title">내 계정</h2><p>나의 기본 정보를 관리합니다.</p></div></div>
      <dl class="profile-details"><div><dt>아이디</dt><dd>{{ user.username }}</dd></div><div><dt>계정 권한</dt><dd>구성원</dd></div></dl>
      <form @submit.prevent="saveName"><label>이름<input v-model="name" maxlength="100" autocomplete="name" required></label><p v-if="nameError" class="profile-message profile-error" role="alert">{{ nameError }}</p><p v-if="nameNotice" class="profile-message profile-success" role="status">{{ nameNotice }}</p><div class="profile-actions"><button class="primary" :disabled="nameBusy || !name.trim()">{{ nameBusy ? '저장 중...' : '이름 저장' }}</button></div></form>
    </section>
    <section class="form-card profile-security" aria-labelledby="security-title"><h2 id="security-title">비밀번호 변경</h2><p>안전한 계정 관리를 위해 현재 비밀번호를 확인합니다.</p>
      <form @submit.prevent="savePassword"><label>현재 비밀번호<input v-model="password.currentPassword" type="password" autocomplete="current-password" required></label><label>새 비밀번호<input v-model="password.newPassword" type="password" minlength="10" autocomplete="new-password" aria-describedby="profile-password-guide" required><small id="profile-password-guide">10자 이상, UTF-8 기준 최대 72바이트</small></label><label>새 비밀번호 확인<input v-model="password.confirmation" type="password" minlength="10" autocomplete="new-password" required></label><p v-if="passwordError" class="profile-message profile-error" role="alert">{{ passwordError }}</p><p v-if="passwordNotice" class="profile-message profile-success" role="status">{{ passwordNotice }}</p><div class="profile-actions"><button class="secondary" :disabled="passwordBusy">{{ passwordBusy ? '변경 중...' : '비밀번호 변경' }}</button></div></form>
    </section>
  </div>
  <section class="board-card profile-posts" aria-labelledby="my-posts-title"><div class="board-toolbar"><div><h2 id="my-posts-title">내가 쓴 게시글 <span>{{ posts.length }}</span></h2><p>직접 작성한 이야기를 모아 보세요.</p></div></div><div v-if="!posts.length" class="profile-empty">아직 작성한 게시글이 없습니다.</div><button v-for="post in posts" :key="post.id" class="profile-post" @click="emit('open-post', post.id)"><span><strong>{{ post.title }}</strong><small>{{ formatDate(post.createdAt) }}</small></span><span aria-hidden="true">↗</span></button></section>
</template>
