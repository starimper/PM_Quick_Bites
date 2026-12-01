# Backend Setup (Auth, Security, Environment)

Author: Bekzhan Arman, Backend Developer 1 (auth, repo, environments)

## 1. Requirements
- Java 21
- Docker Desktop (for PostgreSQL)

## 2. Run locally
```bash
cd backend
docker compose up -d postgres
export JWT_SECRET="local-demo-secret-change-me-32-bytes-minimum"
export DEMO_DATA_ENABLED=true
./mvnw spring-boot:run
```
Windows PowerShell:
```powershell
docker compose up -d postgres
$env:JWT_SECRET = "local-demo-secret-change-me-32-bytes-minimum"
$env:DEMO_DATA_ENABLED = "true"
.\mvnw.cmd spring-boot:run
```
The API runs on http://localhost:8080. Flyway creates the tables on first start.

## 3. Environment variables
| Variable | Purpose | Default |
|---|---|---|
| JWT_SECRET | Signs login tokens (min 32 bytes, required) | none |
| JWT_TTL_MINUTES | Token lifetime | 120 |
| ALLOWED_EMAIL_DOMAINS | Domains allowed to register | kbtu.kz |
| DB_URL / DB_USERNAME / DB_PASSWORD | Database connection | local Docker DB |
| DEMO_DATA_ENABLED | Creates demo users, menu, slot | false |
| BOOTSTRAP_ADMIN_EMAIL / BOOTSTRAP_ADMIN_PASSWORD | Creates first campus admin | empty |
| APP_CORS_ALLOWED_ORIGINS | Allowed frontend origins | localhost:3000, 5173 |

Never commit a real `.env`. Use `.env.example` as the template.

## 4. Auth API
### Register (students only)
`POST /api/auth/register`
```json
{ "username": "Aigerim", "email": "student@kbtu.kz", "password": "choose-a-long-password" }
```
Rules: email must end with an allowed domain (kbtu.kz), password 10 to 72 characters, email must be unique.
Responses: 201 created, 400 non-university email or invalid input, 409 email already exists.

### Login
`POST /api/auth/login`
```json
{ "email": "student@kbtu.kz", "password": "choose-a-long-password" }
```
Responses: 200 with a JWT, 401 wrong email or password or deactivated account.

Use the token on other endpoints: `Authorization: Bearer <accessToken>`.

## 5. Roles
| Role | How created | Access |
|---|---|---|
| STUDENT | Self-registration | Orders, own notifications, feedback |
| BUFFET_STAFF | Created by admin | Buffet orders, menu, slots |
| CAMPUS_ADMIN | Bootstrap env variables | Admin API |

## 6. Security design
- Passwords hashed with BCrypt (cost 12), never stored in plain text.
- JWT signed with HS256, secret loaded from the environment.
- Stateless sessions, role checked on every request from the database.
- Deactivated users lose access immediately.
- Errors return a consistent ProblemDetail JSON (`ApiExceptionHandler`).

## 7. Run the tests
```bash
./mvnw test
```
Auth unit tests: `src/test/java/kz/quickbites/auth/AuthServiceTest.java`.

## 8. Git workflow
- Branch from `main`: `feature/...`, `test/...`, `docs/...`, `chore/...`
- Small commits, then a pull request. At least one teammate reviews before merging.
