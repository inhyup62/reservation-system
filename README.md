# 예약 시스템 (Reservation System)

구글 캘린더 스타일의 예약 관리 시스템 - 병원, 미용실 등 다양한 업종에 적용 가능한 실무 포트폴리오 프로젝트

## 기술 스택

| 구분 | 기술 |
|------|------|
| Frontend | Next.js 14 (App Router), TypeScript, Tailwind CSS, FullCalendar |
| Backend | Java 17, Spring Boot 3.2, Spring Security |
| ORM | JPA (Hibernate) |
| DB | PostgreSQL 15 |
| Auth | JWT (Access Token + Refresh Token) |
| CI/CD | GitHub Actions |
| Build | Docker, Docker Compose |
| Deploy | Kubernetes |

## 주요 기능

1. **회원가입 / 로그인** - JWT 기반 인증, ADMIN/USER 역할 분리
2. **관리자 예약 관리** - 예약 생성/수정/취소, 달력 기반 시각화
3. **사용자 예약 요청** - 가능한 시간대 조회 및 예약 신청
4. **시간 슬롯 관리** - 날짜별 운영시간, 슬롯 단위 관리
5. **중복 예약 방지** - DB 레벨 + 애플리케이션 레벨 이중 검증

## 프로젝트 구조

```
reservation-system/
├── .github/
│   └── workflows/
│       └── ci-cd.yml          # GitHub Actions CI/CD 파이프라인
├── backend/                   # Spring Boot 백엔드
│   ├── src/main/java/com/reservation/
│   │   ├── config/           # 보안, CORS 설정
│   │   ├── controller/       # REST API 컨트롤러
│   │   ├── dto/              # 요청/응답 DTO
│   │   ├── entity/           # JPA 엔티티
│   │   ├── repository/       # JPA 레포지토리
│   │   ├── security/         # JWT, Spring Security
│   │   └── service/          # 비즈니스 로직
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                  # Next.js 프론트엔드
│   ├── src/
│   │   ├── app/              # Next.js App Router
│   │   ├── components/       # 재사용 컴포넌트
│   │   ├── lib/              # API 클라이언트, 유틸리티
│   │   └── types/            # TypeScript 타입 정의
│   ├── Dockerfile
│   └── package.json
├── k8s/                       # Kubernetes 매니페스트
│   ├── namespace.yml
│   ├── postgres.yml
│   ├── backend.yml
│   ├── frontend.yml
│   └── ingress.yml
└── docker-compose.yml         # 로컬 개발 환경
```

## 로컬 개발 환경 실행

### 사전 요구사항
- Docker & Docker Compose
- Node.js 20+
- Java 17+
- Maven 3.9+

### Docker Compose로 실행 (권장)

```bash
# 전체 서비스 실행
docker-compose up -d

# 로그 확인
docker-compose logs -f

# 서비스 종료
docker-compose down
```

접속 URL:
- Frontend: http://localhost:3000
- Backend API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### 개별 실행

```bash
# Backend
cd backend
mvn spring-boot:run

# Frontend
cd frontend
npm install
npm run dev
```

## API 엔드포인트

### 인증 (Auth)
| Method | URL | 설명 | 권한 |
|--------|-----|------|------|
| POST | /api/auth/register | 회원가입 | Public |
| POST | /api/auth/login | 로그인 | Public |
| POST | /api/auth/refresh | 토큰 갱신 | Public |

### 시간 슬롯 (TimeSlot)
| Method | URL | 설명 | 권한 |
|--------|-----|------|------|
| GET | /api/timeslots | 슬롯 목록 조회 | Public |
| GET | /api/timeslots/available | 예약 가능 슬롯 | Public |
| POST | /api/admin/timeslots | 슬롯 생성 | ADMIN |
| PUT | /api/admin/timeslots/{id} | 슬롯 수정 | ADMIN |
| DELETE | /api/admin/timeslots/{id} | 슬롯 삭제 | ADMIN |

### 예약 (Reservation)
| Method | URL | 설명 | 권한 |
|--------|-----|------|------|
| GET | /api/reservations/my | 내 예약 목록 | USER |
| POST | /api/reservations | 예약 신청 | USER |
| PATCH | /api/reservations/{id}/cancel | 예약 취소 | USER |
| GET | /api/admin/reservations | 전체 예약 목록 | ADMIN |
| PATCH | /api/admin/reservations/{id}/status | 예약 상태 변경 | ADMIN |

## 환경 변수 설정

### Backend (application.yml)
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/reservation_db
    username: reservation_user
    password: your_password
jwt:
  secret: your-jwt-secret-key
  expiration: 86400000  # 24시간
```

### Frontend (.env.local)
```
NEXT_PUBLIC_API_URL=http://localhost:8080/api
```

## Kubernetes 배포

```bash
# 네임스페이스 및 전체 리소스 적용
kubectl apply -f k8s/namespace.yml
kubectl apply -f k8s/

# 상태 확인
kubectl get all -n reservation-system
```

## 향후 개발 계획

- [ ] 네이버 예약 API 연동
- [ ] 알림 기능 (이메일/SMS)
- [ ] 통계 대시보드
- [ ] 다국어 지원 (i18n)
- [ ] 카카오 소셜 로그인

## 기본 관리자 계정

개발 환경에서 자동 생성:
- Email: `admin@reservation.com`
- Password: `admin1234!`

> **주의**: 운영 환경 배포 전 반드시 변경하세요.
