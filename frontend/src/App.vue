<script setup>
import { computed, onMounted, ref } from 'vue'
import { csrf, request } from './api.js'
import { canManage, formatBytes, formatDate } from './helpers.js'
import { registrationError } from './auth.js'
import { postsByUser } from './profile.js'
import ProfilePage from './ProfilePage.vue'

const user = ref(null), loading = ref(true), busy = ref(false), error = ref(''), notice = ref('')
const view = ref('board'), posts = ref([]), post = ref(null), users = ref([]), search = ref(''), draftSearch = ref('')
const loginForm = ref({ username: '', password: '' })
const registrationForm = ref({ username: '', displayName: '', password: '', confirmation: '' })
const authMode = ref('login')
const editor = ref({ title: '', content: '' }), files = ref([]), comment = ref('')
const myPosts = ref([]), detailOrigin = ref('board')
const newUser = ref({ username: '', password: '', displayName: '', role: 'USER' })
const isEditing = ref(false)
const isAdmin = computed(() => user.value?.role === 'ADMIN')
const initials = computed(() => (user.value?.displayName || user.value?.username || '사').slice(0, 1))

function clearMessages() { error.value = ''; notice.value = '' }
function showAuth(mode) { authMode.value = mode; clearMessages() }
function sessionExpired() {
  user.value = null; posts.value = []; post.value = null; users.value = []; myPosts.value = []; view.value = 'board'; loginForm.value.password = ''
  error.value = '로그인 시간이 만료되었습니다. 다시 로그인해 주세요.'
}
async function run(action) {
  busy.value = true; clearMessages()
  try { await action() } catch (e) {
    if (e.status === 401 && user.value) {
      sessionExpired()
    } else error.value = e.message || '요청을 처리하지 못했습니다.'
  } finally { busy.value = false }
}
async function loadPosts() { posts.value = await request(`/posts${search.value ? `?search=${encodeURIComponent(search.value)}` : ''}`) }
async function loadAdmin() {
  const [members, allPosts] = await Promise.all([request('/admin/users'), request('/posts')])
  users.value = members; posts.value = allPosts; search.value = ''; draftSearch.value = ''; view.value = 'admin'
}
async function showBoard() { view.value = 'board'; post.value = null; clearMessages(); await run(loadPosts) }
async function showProfile() { await run(async () => { const allPosts = await request('/posts'); myPosts.value = postsByUser(allPosts, user.value.id); view.value = 'profile' }) }
async function showPost(id, origin = 'board') { await run(async () => { post.value = await request(`/posts/${id}`); detailOrigin.value = origin; view.value = 'detail' }) }
async function login() {
  await run(async () => {
    await csrf()
    await request('/auth/login', { method: 'POST', body: JSON.stringify(loginForm.value) })
    await csrf()
    user.value = await request('/auth/me')
    loginForm.value.password = ''
    if (isAdmin.value) await loadAdmin()
    else { view.value = 'board'; await loadPosts() }
  })
}
async function register() {
  const validation = registrationError(registrationForm.value)
  if (validation) { error.value = validation; notice.value = ''; return }
  await run(async () => {
    const { username, displayName, password } = registrationForm.value
    await csrf()
    await request('/auth/register', { method: 'POST', body: JSON.stringify({ username: username.trim(), displayName: displayName.trim(), password }) })
    loginForm.value = { username: username.trim(), password: '' }
    registrationForm.value = { username: '', displayName: '', password: '', confirmation: '' }
    authMode.value = 'login'
    notice.value = '회원가입이 완료되었습니다. 아이디와 비밀번호로 로그인해 주세요.'
  })
}
async function logout() {
  await run(async () => {
    await request('/auth/logout', { method: 'POST' })
    user.value = null; posts.value = []; post.value = null; users.value = []; myPosts.value = []; view.value = 'board'
    loginForm.value.password = ''; authMode.value = 'login'; notice.value = '로그아웃되었습니다.'
  })
}
function startNew() { clearMessages(); isEditing.value = false; editor.value = { title: '', content: '' }; files.value = []; view.value = 'editor' }
function startEdit() { clearMessages(); isEditing.value = true; editor.value = { title: post.value.title, content: post.value.content }; files.value = []; view.value = 'editor' }
async function savePost() {
  await run(async () => {
    const payload = JSON.stringify({ title: editor.value.title.trim(), content: editor.value.content.trim() })
    const saved = isEditing.value
      ? await request(`/posts/${post.value.id}`, { method: 'PUT', body: payload })
      : await request('/posts', { method: 'POST', body: payload })
    const id = saved?.id || post.value?.id
    if (!id) throw new Error('게시글은 저장되었지만 상세 정보를 불러오지 못했습니다. 목록에서 확인해 주세요.')
    post.value = await request(`/posts/${id}`); view.value = 'detail'
    for (const file of files.value) {
      const body = new FormData(); body.append('file', file)
      try { await request(`/posts/${id}/attachments`, { method: 'POST', body }) }
      catch (e) { post.value = await request(`/posts/${id}`); throw new Error(`게시글은 저장되었지만 ${file.name} 첨부에 실패했습니다: ${e.message}`) }
    }
    post.value = await request(`/posts/${id}`); notice.value = '게시글을 저장했습니다.'
  })
}
async function deletePost() {
  if (!window.confirm('이 게시글을 삭제하시겠습니까?')) return
  await run(async () => { await request(`/posts/${post.value.id}`, { method: 'DELETE' }); view.value = 'board'; post.value = null; await loadPosts(); notice.value = '게시글을 삭제했습니다.' })
}
async function addComment() {
  if (!comment.value.trim()) return
  await run(async () => { await request(`/posts/${post.value.id}/comments`, { method: 'POST', body: JSON.stringify({ content: comment.value.trim() }) }); comment.value = ''; post.value = await request(`/posts/${post.value.id}`) })
}
async function deleteComment(id) {
  if (!window.confirm('댓글을 삭제하시겠습니까?')) return
  await run(async () => { await request(`/posts/${post.value.id}/comments/${id}`, { method: 'DELETE' }); post.value = await request(`/posts/${post.value.id}`) })
}
async function deleteAttachment(id) {
  if (!window.confirm('첨부파일을 삭제하시겠습니까?')) return
  await run(async () => { await request(`/attachments/${id}`, { method: 'DELETE' }); post.value = await request(`/posts/${post.value.id}`) })
}
async function showAdmin() { await run(loadAdmin) }
async function createUser() {
  await run(async () => { await request('/admin/users', { method: 'POST', body: JSON.stringify(newUser.value) }); newUser.value = { username: '', password: '', displayName: '', role: 'USER' }; users.value = await request('/admin/users'); notice.value = '사용자를 추가했습니다.' })
}
async function changeRole(item, event) {
  const role = event.target.value
  await run(async () => { await request(`/admin/users/${item.id}/role`, { method: 'PUT', body: JSON.stringify({ role }) }); users.value = await request('/admin/users'); if (item.id === user.value.id) { user.value = await request('/auth/me'); if (!isAdmin.value) { view.value = 'board'; await loadPosts() } } notice.value = '권한을 변경했습니다.' })
  event.target.value = users.value.find(u => u.id === item.id)?.role || item.role
}
onMounted(async () => {
  try { await csrf(); user.value = await request('/auth/me'); if (isAdmin.value) await loadAdmin(); else if (user.value) await loadPosts() }
  catch (e) { user.value = null; if (e.status !== 401) error.value = e.message || '서버에 연결할 수 없습니다.' }
  finally { loading.value = false }
})
</script>

<template>
  <div v-if="loading" class="loading" role="status">모아를 불러오는 중입니다.</div>
  <div v-else-if="!user" class="login-shell">
    <div class="login-brand"><div class="brand-mark">m<span>.</span></div><span>MOA <small>WORKSPACE</small></span></div>
    <div class="login-layout">
      <section class="login-intro"><div class="login-intro-inner"><div class="eyebrow light"><span class="intro-status"></span> TEAM WORKSPACE</div><h1>일하는 이야기가<br>한곳에 모입니다<span>.</span></h1><p>필요한 소식을 공유하고 동료와 연결되는<br>우리 팀을 위한 워크스페이스입니다.</p><div class="intro-preview" aria-hidden="true"><div class="intro-preview-head"><span class="intro-preview-icon">▤</span><div><strong>팀 게시판</strong><small>WORKSPACE / BOARD</small></div><span class="intro-preview-tag">함께 공유하는 공간</span></div><div class="intro-preview-row"><span class="preview-dot"></span><div><strong>업무 소식을 한눈에</strong><small>중요한 정보와 새로운 이야기를 확인하세요</small></div><span>↗</span></div><div class="intro-preview-row"><span class="preview-dot blue"></span><div><strong>동료와 간편하게 소통</strong><small>게시글과 댓글로 생각을 나눠보세요</small></div><span>↗</span></div></div><div class="intro-footnote"><span>●</span> 우리 팀의 연결을 더 가깝게</div></div></section>
      <section class="login-panel">
        <div class="login-card">
          <div class="eyebrow">{{ authMode === 'login' ? 'WELCOME BACK' : 'JOIN MOA' }}</div>
          <h2>{{ authMode === 'login' ? '다시 만나서 반가워요.' : '함께할 준비가 되셨나요?' }}</h2>
          <p>{{ authMode === 'login' ? '계정으로 로그인하고 이야기를 나눠보세요.' : '일반 구성원 계정을 만들고 이야기에 참여해 보세요.' }}</p>
          <div v-if="error" class="alert error" role="alert">{{ error }}</div>
          <div v-if="notice" class="alert success" role="status">{{ notice }}</div>
          <form v-if="authMode === 'login'" @submit.prevent="login">
            <label>아이디<input v-model="loginForm.username" autocomplete="username" placeholder="아이디를 입력해 주세요" required></label>
            <label>비밀번호<input v-model="loginForm.password" type="password" autocomplete="current-password" placeholder="비밀번호를 입력해 주세요" required></label>
            <button class="primary login-button" :disabled="busy">{{ busy ? '로그인 중...' : '로그인' }} <span aria-hidden="true">→</span></button>
          </form>
          <form v-else @submit.prevent="register">
            <label>이름<input v-model="registrationForm.displayName" maxlength="100" autocomplete="name" placeholder="이름을 입력해 주세요" required></label>
            <label>아이디<input v-model="registrationForm.username" minlength="3" maxlength="80" pattern="[A-Za-z0-9._-]{3,80}" title="영문, 숫자, 점, 밑줄, 하이픈으로 3~80자" autocomplete="username" placeholder="영문, 숫자, . _ - 사용" required></label>
            <label>비밀번호<input v-model="registrationForm.password" type="password" minlength="10" autocomplete="new-password" aria-describedby="password-guide" placeholder="10자 이상 입력해 주세요" required><small id="password-guide">10자 이상, UTF-8 기준 최대 72바이트</small></label>
            <label>비밀번호 확인<input v-model="registrationForm.confirmation" type="password" minlength="10" autocomplete="new-password" placeholder="비밀번호를 다시 입력해 주세요" required></label>
            <button class="primary login-button" :disabled="busy">{{ busy ? '가입 중...' : '회원가입' }} <span aria-hidden="true">→</span></button>
          </form>
          <div class="login-help" v-if="authMode === 'login'">계정이 없으신가요? <button type="button" class="auth-switch" @click="showAuth('register')">회원가입</button></div>
          <div class="login-help" v-else>이미 계정이 있으신가요? <button type="button" class="auth-switch" @click="showAuth('login')">로그인</button></div>
        </div>
        <div class="login-footer">© MOA WORKSPACE <span>함께 만드는 우리들의 공간</span></div>
      </section>
    </div>
  </div>
  <div v-else class="app-shell" :class="{ 'admin-shell': isAdmin }">
    <a class="skip-link" href="#main-content">본문 바로가기</a>
    <aside class="sidebar">
      <button class="brand" type="button" @click="isAdmin ? showAdmin() : showBoard()" aria-label="MOA 홈">
        <div class="brand-mark" aria-hidden="true">m<span>.</span></div>
        <div>MOA <small>{{ isAdmin ? 'ADMIN CONSOLE' : 'WORKSPACE' }}</small></div>
      </button>
      <div class="side-caption">{{ isAdmin ? '관리자 메뉴' : 'WORKSPACE' }}</div>
      <nav aria-label="주 메뉴">
        <button v-if="isAdmin" type="button" :class="{ active: view === 'admin' }" :aria-current="view === 'admin' ? 'page' : undefined" @click="showAdmin">
          <span class="nav-icon" aria-hidden="true">⚙</span><span class="nav-label">운영 대시보드</span>
        </button>
        <button type="button" :class="{ active: view !== 'admin' && view !== 'profile' }" :aria-current="view !== 'admin' && view !== 'profile' ? 'page' : undefined" @click="showBoard">
          <span class="nav-icon" aria-hidden="true">▤</span><span class="nav-label">전체 게시글</span><span class="nav-arrow" aria-hidden="true">↗</span>
        </button>
        <button v-if="!isAdmin" type="button" :class="{ active: view === 'profile' }" :aria-current="view === 'profile' ? 'page' : undefined" @click="showProfile">
          <span class="nav-icon" aria-hidden="true">♙</span><span class="nav-label">마이페이지</span>
        </button>
      </nav>
      <div class="side-bottom">
        <div class="side-note"><span class="side-note-icon" aria-hidden="true">✦</span><strong>{{ isAdmin ? '워크스페이스 운영' : '더 나은 협업을 위해' }}</strong><p v-if="isAdmin">구성원과 게시판을<br>안전하게 관리하세요.</p><p v-else>오늘의 이야기를<br>동료들과 나눠보세요.</p></div>
        <div class="account"><div class="avatar" aria-hidden="true">{{ initials }}</div><div class="account-name"><strong>{{ user.displayName }}</strong><small>{{ isAdmin ? '관리자' : '구성원' }} · 로그인 중</small></div><button class="logout-button" type="button" :disabled="busy" @click="logout">로그아웃</button></div>
      </div>
    </aside>
    <div class="main-wrap"><header class="topbar"><div><span class="top-dot"></span> {{ isAdmin ? '관리자' : '워크스페이스' }} <span class="top-sep">/</span> {{ view === 'admin' ? '운영 대시보드' : view === 'profile' ? '마이페이지' : '전체 게시글' }}</div><div class="top-right"><span class="status-dot"></span> {{ isAdmin ? '관리자 모드' : '구성원 모드' }} <span class="top-avatar">{{ initials }}</span></div></header>
      <main id="main-content" class="content" tabindex="-1"><div v-if="error" class="alert error" role="alert">{{ error }}</div><div v-if="notice" class="alert success" role="status">{{ notice }}</div>
        <template v-if="view === 'board'"><section class="page-heading"><div><div class="eyebrow">WORKSPACE / BOARD</div><h1>팀 게시판<span class="heading-dot">.</span></h1><p>팀의 소식과 아이디어를 나누는 공간입니다.</p></div><button class="primary write-button" @click="startNew"><span>＋</span> 새 글 작성</button></section><section class="board-overview" aria-label="게시판 안내"><div class="overview-copy"><div class="overview-kicker"><span></span> TEAM WORKSPACE</div><h2>함께 나누는 업무 이야기</h2><p>알아두면 좋은 소식부터 작은 아이디어까지,<br>동료들과 편하게 공유해 보세요.</p></div><div class="overview-summary"><span>{{ search ? '검색된 게시글' : '전체 게시글' }}</span><strong>{{ posts.length }}<small>건</small></strong><small>{{ search ? '현재 검색 결과 기준' : '지금 공유된 이야기' }}</small></div></section>
          <section class="board-card"><div class="board-toolbar"><div><h2>전체 게시글 <span>{{ posts.length }}</span></h2><p>동료들이 남긴 새로운 이야기를 확인해 보세요.</p></div><form class="search" @submit.prevent="search = draftSearch; showBoard()"><span>⌕</span><input v-model="draftSearch" aria-label="게시글 검색" placeholder="게시글 검색"><button aria-label="검색">↵</button></form></div><div class="table-head" aria-hidden="true"><span>제목</span><span>작성자</span><span>작성일</span><span></span></div><div v-if="!posts.length" class="empty"><div>✳</div><strong>{{ search ? '검색 결과가 없습니다.' : '아직 게시글이 없어요.' }}</strong><p>{{ search ? '다른 검색어로 다시 찾아보세요.' : '첫 번째 이야기를 남겨보세요.' }}</p><button v-if="!search" class="text-button" @click="startNew">게시글 작성하기 →</button></div><button v-for="item in posts" :key="item.id" class="post-row" @click="showPost(item.id)"><div class="post-title"><span class="post-icon">▤</span><div><strong>{{ item.title }}</strong><small>{{ item.content }}</small></div></div><span class="row-author"><span class="mini-avatar">{{ (item.author?.displayName || '?').slice(0,1) }}</span>{{ item.author?.displayName }}</span><span class="row-date">{{ formatDate(item.createdAt) }}</span><span class="row-arrow">↗</span></button></section><div class="board-foot"><span>MOA WORKSPACE</span><span>함께 만드는 더 나은 일상</span></div></template>
        <template v-else-if="view === 'detail' && post"><button class="back" @click="detailOrigin === 'profile' ? showProfile() : showBoard()">← <span>{{ detailOrigin === 'profile' ? '마이페이지로 돌아가기' : '목록으로 돌아가기' }}</span></button><article class="detail-card"><div class="detail-label">COMMUNITY <span>✳</span></div><div class="detail-heading"><h1>{{ post.title }}</h1><div v-if="canManage(user, post.author)" class="actions"><button @click="startEdit">수정</button><button class="danger-text" @click="deletePost">삭제</button></div></div><div class="detail-meta"><span class="mini-avatar">{{ (post.author?.displayName || '?').slice(0,1) }}</span><strong>{{ post.author?.displayName }}</strong><span>·</span>{{ formatDate(post.createdAt) }}</div><div class="post-content">{{ post.content }}</div><div v-if="post.attachments?.length" class="attachments"><h3>첨부파일 <span>{{ post.attachments.length }}</span></h3><div v-for="file in post.attachments" :key="file.id" class="attachment"><span>↧</span><a :href="`/api/attachments/${file.id}`">{{ file.name }}</a><small>{{ formatBytes(file.size) }}</small><button v-if="canManage(user, post.author)" aria-label="첨부파일 삭제" @click="deleteAttachment(file.id)">×</button></div></div></article><section class="comments"><h2>댓글 <span>{{ post.comments?.length || 0 }}</span></h2><p>서로에게 따뜻한 한마디를 남겨주세요.</p><div v-for="item in post.comments" :key="item.id" class="comment"><div class="mini-avatar">{{ (item.author?.displayName || '?').slice(0,1) }}</div><div class="comment-body"><div><strong>{{ item.author?.displayName }}</strong><small>{{ formatDate(item.createdAt) }}</small><button v-if="canManage(user, item.author)" @click="deleteComment(item.id)">삭제</button></div><p>{{ item.content }}</p></div></div><form class="comment-form" @submit.prevent="addComment"><textarea v-model="comment" placeholder="댓글을 입력해 주세요." aria-label="댓글" required></textarea><button class="primary" :disabled="busy || !comment.trim()">댓글 등록</button></form></section></template>
        <template v-else-if="view === 'editor'"><button class="back" @click="isEditing ? showPost(post.id) : showBoard()">← <span>돌아가기</span></button><section class="form-card"><div class="eyebrow">SHARE YOUR STORY</div><h1>{{ isEditing ? '게시글 수정' : '새로운 이야기' }}<span class="heading-dot">.</span></h1><p>동료들과 나누고 싶은 이야기를 들려주세요.</p><form @submit.prevent="savePost"><label>제목<input v-model="editor.title" maxlength="200" placeholder="제목을 입력해 주세요" required></label><label>내용<textarea v-model="editor.content" maxlength="20000" rows="12" placeholder="내용을 입력해 주세요" required></textarea></label><label class="file-label">첨부파일<input type="file" multiple @change="files = Array.from($event.target.files)"><small>파일을 선택하면 게시글 저장 시 함께 첨부됩니다.</small></label><div v-if="files.length" class="selected-files">{{ files.map(f => f.name).join(', ') }}</div><div class="form-actions"><button type="button" class="secondary" @click="isEditing ? showPost(post.id) : showBoard()">취소</button><button class="primary" :disabled="busy || !editor.title.trim() || !editor.content.trim()">{{ busy ? '저장 중...' : '게시글 저장' }}</button></div></form></section></template>
        <ProfilePage v-else-if="view === 'profile' && !isAdmin" :user="user" :posts="myPosts" @updated="user = $event" @expired="sessionExpired" @open-post="id => showPost(id, 'profile')" />
        <template v-else-if="view === 'admin' && isAdmin"><section class="page-heading admin-heading"><div><div class="eyebrow">ADMIN CONSOLE <span>✳</span></div><h1>운영 대시보드<span class="heading-dot">.</span></h1><p>게시판 현황을 확인하고 구성원의 계정과 권한을 관리하세요.</p></div><button class="secondary admin-board-link" @click="showBoard">게시판 바로가기 →</button></section><section class="admin-stats" aria-label="운영 현황"><div><span>전체 구성원</span><strong>{{ users.length }}<small>명</small></strong><p>등록된 계정</p></div><div><span>관리자</span><strong>{{ users.filter(member => member.role === 'ADMIN').length }}<small>명</small></strong><p>운영 권한 보유</p></div><div><span>전체 게시글</span><strong>{{ posts.length }}<small>개</small></strong><p>현재 등록된 게시글</p></div></section><div class="admin-section-title"><h2>사용자 관리</h2><p>구성원을 추가하고 역할을 변경할 수 있습니다.</p></div><section class="admin-grid"><div class="board-card admin-list"><div class="board-toolbar"><div><h2>전체 사용자 <span>{{ users.length }}</span></h2><p>등록된 구성원과 권한을 확인하세요.</p></div></div><div v-for="item in users" :key="item.id" class="user-row"><span class="mini-avatar">{{ (item.displayName || '?').slice(0,1) }}</span><div><strong>{{ item.displayName }}</strong><small>@{{ item.username }}</small></div><select :value="item.role" :disabled="busy" :aria-label="`${item.displayName} 권한`" @change="changeRole(item, $event)"><option value="USER">구성원</option><option value="ADMIN">관리자</option></select></div></div><div class="form-card admin-form"><h2>구성원 추가</h2><p>새 계정을 만들어 초대해 보세요.</p><form @submit.prevent="createUser"><label>이름<input v-model="newUser.displayName" maxlength="80" required></label><label>아이디<input v-model="newUser.username" autocomplete="off" pattern="[A-Za-z0-9._-]{3,80}" title="영문, 숫자, 점, 밑줄, 하이픈으로 3~80자" required></label><label>비밀번호<input v-model="newUser.password" type="password" minlength="10" autocomplete="new-password" required></label><label>권한<select v-model="newUser.role"><option value="USER">구성원</option><option value="ADMIN">관리자</option></select></label><button class="primary" :disabled="busy">사용자 추가 <span>＋</span></button></form></div></section></template>
      </main></div>
  </div>
</template>

