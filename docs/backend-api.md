# Quick Bites API

Java backend for the Quick Bites campus preorder flow. The API is the only component that reads or writes the database. It supports university student accounts, buffet staff, menus, pickup slots, queue numbers, order status, and pay-at-pickup orders.

## Requirements

- Java 21
- Docker Desktop (for local PostgreSQL)

## Run locally

From this `backend` directory, start the database and then the API:

```powershell
docker compose up -d postgres
$env:JWT_SECRET = "local-demo-secret-change-me-32-bytes-minimum"
.\mvnw.cmd spring-boot:run
```

For local development, set a non-empty `JWT_SECRET` of at least 32 bytes before starting the API.

The API listens on `http://localhost:8080`. Flyway creates the database schema on first startup. The default database connection is local development only; override it with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for other environments.

Menu dates default to `Asia/Almaty`; override this with `APP_TIME_ZONE` if deploying to another campus timezone.

To start with example student/staff accounts, sample menu items, and a pickup slot, set `DEMO_DATA_ENABLED=true` before starting the API. Demo login for either `demo.student@kbtu.kz` or `demo.staff@kbtu.kz` uses `QuickBites123!`. Keep demo data disabled outside local development.

To bootstrap a campus administrator, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` before first startup (the `APP_BOOTSTRAP_*` aliases are also supported). The password must be at least 10 characters. The initializer creates that admin only when the email is not already in the database. Admins provision staff accounts, deactivate/reactivate users, and assign buffet ownership through the admin API.

Set `JWT_SECRET` to a randomly generated value of at least 32 bytes; startup fails if it is missing or too short. `ALLOWED_EMAIL_DOMAINS` is a comma-separated list and defaults to `kbtu.kz`. Configure browser origins with `APP_CORS_ALLOWED_ORIGINS` (comma-separated; defaults to localhost ports 3000 and 5173).

## API

All JSON request/response times use ISO-8601. Authenticated endpoints take `Authorization: Bearer <accessToken>`. Registration creates student accounts only; staff accounts must be provisioned by a campus admin.

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a student with a university email |
| POST | `/api/auth/login` | Public | Get a JWT access token |
| GET | `/api/buffets` | Public | List buffet points |
| GET | `/api/buffets/mine` | Staff/admin | List owned buffets (admin sees all) |
| GET | `/api/buffets/{id}/menu?date=YYYY-MM-DD` | Public | Get that date's menu and availability |
| GET | `/api/buffets/{id}/pickup-slots` | Public | List future slots with remaining capacity |
| POST | `/api/orders` | Student | Place an order for one buffet and pickup slot |
| GET | `/api/orders/mine` | Student | List the signed-in student's orders |
| POST | `/api/orders/{id}/cancel` | Student | Cancel a pending order |
| POST | `/api/orders/{id}/staff-cancel` | Buffet staff / admin | Cancel a stuck/no-show order and release reservations |
| GET | `/api/buffets/{id}/orders?status=PENDING&page=0&size=20` | Buffet staff / admin | View paginated buffet orders |
| PATCH | `/api/orders/{id}/status` | Buffet staff / admin | Advance an order through preparation |
| GET | `/api/notifications` | Authenticated user | List account notifications |
| PATCH | `/api/notifications/{id}/read` | Notification owner | Mark a notification as read |
| POST | `/api/buffets/{id}/meals` | Buffet staff / admin | Add a meal to today's menu |
| PATCH | `/api/buffets/meals/{id}` | Buffet staff / admin | Edit meal details, price, portions, photo, or nutrition |
| DELETE | `/api/buffets/meals/{id}` | Buffet staff / admin | Delete an unused meal |
| PATCH | `/api/buffets/meals/{id}/availability` | Buffet staff / admin | Mark a menu item available/unavailable |
| POST | `/api/buffets/{id}/pickup-slots` | Buffet staff / admin | Publish a pickup slot and capacity |
| POST | `/api/admin/staff` | Campus admin | Create a buffet staff account |
| POST | `/api/admin/buffets` | Campus admin | Create a buffet and assign its staff owner |
| PATCH | `/api/admin/users/{id}/active` | Campus admin | Deactivate/reactivate a user |
| POST | `/api/orders/{id}/feedback` | Student | Rate a completed order |
| GET | `/api/orders/{id}/feedback` | Student | View feedback for own order |
| GET | `/api/buffets/{id}/feedback` | Buffet staff / admin | View buffet feedback |
| PATCH | `/api/feedback/{id}/flag` | Buffet staff / admin | Flag/unflag feedback |
| GET | `/actuator/health` | Public | Service health |

Order status moves through `PENDING → CONFIRMED → PREPARING → READY → COMPLETED`. Students can cancel only while an order is pending; staff can cancel a non-terminal order for no-show or operational reasons. A pickup slot is locked during checkout and its capacity and meal portions are reserved in the same database transaction. Queue numbers are never reused, and each student may have one active order per pickup slot. Cancelling an order releases both reservations.

### Example requests

Register:

```json
{
  "username": "Aigerim",
  "email": "student@kbtu.kz",
  "password": "choose-a-long-password"
}
```

Place order:

```json
{
  "pickupSlotId": "00000000-0000-0000-0000-000000000000",
  "paymentMethod": "PAY_AT_PICKUP",
  "items": [
    { "mealId": "00000000-0000-0000-0000-000000000000", "quantity": 1 }
  ]
}
```

Allowed order status updates are `CONFIRMED`, `PREPARING`, `READY`, and `COMPLETED`, and each must follow the lifecycle in order.

## Current integration boundary

Card and QR payment providers are not identified in the project materials, so checkout currently records pay-at-pickup only. An in-app notification is created when staff marks an order ready. Push and SMS delivery are not implemented. Configure production CORS with the actual frontend origins before deployment.
