# MOA 사내 게시판

Vue 3와 Spring Boot로 만든 사내 게시판의 로컬 실행용 프로젝트입니다.

## 기능

- 일반 사용자 회원가입과 세션 기반 로그인·로그아웃, CSRF 보호
- 게시글 작성·검색·수정·삭제와 댓글 작성·삭제
- 게시글 첨부파일 업로드·다운로드·삭제 (파일당 최대 10MB)
- 관리자 계정 생성 및 사용자 권한 관리
- 작성자와 관리자의 수정·삭제 권한 확인
- 관리자는 운영 대시보드, 일반 사용자는 게시판으로 로그인
- 구성원 마이페이지에서 내 정보·작성 글 확인, 이름 및 비밀번호 변경

## 준비 사항

- Java 17 이상, Maven 3.6.3 이상
- Node.js 20.19 이상 또는 22.12 이상, npm

## 실행

터미널 두 개를 열고 각각 프로젝트 루트에서 실행합니다. 최초 백엔드 실행에는 관리자 비밀번호가 필요합니다. 아래 비밀번호는 예시이므로 직접 바꿔 입력하세요.

```powershell
# 터미널 1: 백엔드 (http://localhost:8080)
cd backend
$env:BOARD_ADMIN_PASSWORD = 'change-this-password'
# 선택 사항: 기본 관리자 아이디는 admin입니다.
# $env:BOARD_ADMIN_USERNAME = 'admin'
mvn spring-boot:run
```

```powershell
# 터미널 2: 프론트엔드 (http://localhost:5173)
cd frontend
npm install
npm run dev
```

브라우저에서 `http://localhost:5173`에 접속하면 회원가입 후 로그인할 수 있습니다. 회원가입 계정은 일반 사용자 권한으로 생성됩니다. 관리자는 별도로 구성원 계정을 추가하고 권한을 관리할 수 있습니다. 초기 관리자 계정은 데이터베이스가 비어 있을 때만 생성되므로, 환경변수를 나중에 바꿔도 기존 계정 비밀번호는 바뀌지 않습니다.

개발 서버는 `/api` 요청을 백엔드로 전달합니다. 데이터와 첨부파일은 `backend/data/`의 로컬 H2 데이터베이스에 저장되며 Git에 포함되지 않습니다.

화면에서 서버 연결 오류가 나타나면 백엔드가 실행 중인지와 8080 포트를 확인하세요. 세션이 만료되면 다시 로그인해야 합니다.

구성원은 로그인 후 왼쪽의 **마이페이지**에서 이름과 비밀번호를 변경할 수 있습니다. 비밀번호를 바꾸려면 현재 비밀번호가 필요하며, 변경 후 기존 로그인 세션은 유지됩니다.

## 확인

```powershell
cd backend
mvn test
```

별도 터미널에서:

```powershell
cd frontend
npm test
npm run build
```

## GitHub에 올리기

기존 저장소를 클론한 뒤 이 프로젝트의 파일을 복사하고, 기존 파일과 충돌하는지 확인한 다음 커밋하세요. 데이터베이스, 빌드 결과물과 비밀번호는 올리지 않습니다.

```powershell
git clone https://github.com/ssseun/moa-board.git
# 이 프로젝트의 backend, frontend, README.md, .gitignore를 클론한 디렉터리로 복사하고 변경 내용을 확인합니다.
cd moa-board
git status
git add .
git commit -m "Add company bulletin board"
git push
```

## 운영 환경 적용 전

이 프로젝트는 로컬에서 시작할 수 있는 기본 구현입니다. 회원가입은 별도의 사내 신원 확인 없이 일반 계정을 생성하므로, 사내 운영에 배포하려면 SSO 또는 초대·승인 등 가입 제한이 필요합니다. HTTPS와 네트워크 접근 통제, 실제 계정 수명주기와 비밀번호 재설정, 운영용 데이터베이스 및 백업, 업로드 파일 검사와 저장 정책 등도 회사 환경에 맞게 추가해야 합니다. H2의 자동 스키마 변경 설정과 Vite 개발 서버를 운영용 구성으로 사용하지 마세요.
