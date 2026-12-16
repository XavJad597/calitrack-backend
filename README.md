# CaliTrack - backend

REST API for CaliTrack, written in **Java 21 + Spring Boot 4 (Maven)**.
The mobile app lives in a separate repo: **calitrack-mobile**.

## First-time setup (Windows, cmd)

1. Copy the env file and start Postgres + Mailpit:
   ```cmd
   copy .env.example .env
   docker compose up -d
   docker compose ps
   ```
   `calitrack-db` should be **healthy**.
2. Add the Maven wrapper (once): open this folder in IntelliJ -> Maven tool
   window -> *Execute Maven Goal* -> `mvn -N wrapper:wrapper`
   (or, with Maven installed: `mvn -N wrapper:wrapper`). Commit
   `mvnw`, `mvnw.cmd` and `.mvn/`.
3. Build and run:
   ```cmd
   mvnw clean verify
   mvnw spring-boot:run
   ```
4. Check:
   ```cmd
   curl http://localhost:8080/api/ping
   curl http://localhost:8080/actuator/health
   ```
   Health should be `"status":"UP"` with `db` UP.

Mailpit inbox: http://localhost:8025

## Auth API

| Method | Path | Body | Result |
|---|---|---|---|
| POST | `/api/auth/register` | `{email, password}` | 201 `{accessToken, refreshToken, expiresIn}` |
| POST | `/api/auth/login` | `{email, password}` | 200 same shape |
| POST | `/api/auth/refresh` | `{refreshToken}` | 200 new pair (old refresh token is revoked) |
| POST | `/api/auth/logout` | `{refreshToken}` | 204 (always) |
| GET | `/api/me` | - (Bearer access token) | 200 `{id, email}` |

- Access token: JWT (HS256), 15 min, subject = user id. Refresh token: random, 30 days,
  only its SHA-256 hash is stored. Using a refresh token twice revokes all sessions of that user.
- Passwords: BCrypt, 8-72 bytes, at least one letter and one digit.
- Errors: RFC 9457 problem JSON with a top-level `message`, plus `errors` (field -> message) on validation.
- Set `JWT_SECRET` (32+ characters) in `.env` for anything other than local dev; `prod` refuses the default.

## Diary API

All endpoints need the Bearer access token; the user id always comes from the token.

| Method | Path | Body / query | Result |
|---|---|---|---|
| GET | `/api/diary?date=YYYY-MM-DD` | - | 200 `{date, entries[], totals{kcal,proteinG,carbsG,fatG}}` |
| POST | `/api/diary/entries` | `{date, meal, foodId, portionId?, quantity}` | 201 the entry |
| PUT | `/api/diary/entries/{id}` | `{meal, portionId?, quantity}` | 200 the entry |
| DELETE | `/api/diary/entries/{id}` | - | 204 |
| GET | `/api/foods/recent?limit=10` | - | 200 foods the user logged most recently, newest first |

- `meal` is `BREAKFAST`, `LUNCH`, `DINNER` or `SNACK`. The date is the user's own local day, sent by the app.
- `portionId` null means plain grams (or ml, following the food's basis) and `quantity` is the amount itself.
- Nutrition is never sent by the client: the server calculates it from the food and stores it on the entry
  (snapshot). Calories are rounded to whole numbers, macros to 0.1 g.
- Errors: 400 for an unknown portion or an amount over 20,000 g/ml, 404 for an entry or food the user cannot see,
  409 when editing an entry whose food was removed (it can only be deleted then).

## Create food API

`POST /api/foods` (Bearer token) creates a food and returns the full detail (201).

Body: `{name, brand?, basis: "G"|"ML", kcalPer100, proteinPer100?, carbsPer100?, fatPer100?, share, barcode?, portions[]}`
where a portion is `{label, amount}` (max 5; the first one becomes the default).

- `share=false` makes a private `CUSTOM` food, only visible to its owner. `share=true` makes a `COMMUNITY` food
  (unverified) that everyone can find and log.
- A `barcode` (8-14 digits) is only allowed on shared foods. A barcode already in the database gives 409.
- 400 with an `errors` map for: calories over 1,000 per 100, macros over 100 g or adding up to more than 100 g,
  duplicate portion names.

## Structure (`com.calitrack`)

Packages by feature: `auth`, `profile`, `goal`, `food`, `diary`, `weight`,
`note`, `recipe`, `off` (Open Food Facts client + sync), `common` (security, errors).

Database schema: Flyway migrations in `src/main/resources/db/migration`
(`V1__...sql`, `V2__...sql`). Hibernate only validates (`ddl-auto: validate`).

Profiles: `local` (default) and `prod` (all settings from environment variables).

## License

Code: MIT (see `LICENSE`). Food data: Open Food Facts, ODbL.
