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

## Structure (`com.calitrack`)

Packages by feature: `auth`, `profile`, `goal`, `food`, `diary`, `weight`,
`note`, `recipe`, `off` (Open Food Facts client + sync), `common` (security, errors).

Database schema: Flyway migrations in `src/main/resources/db/migration`
(`V1__...sql`, `V2__...sql`). Hibernate only validates (`ddl-auto: validate`).

Profiles: `local` (default) and `prod` (all settings from environment variables).

## License

Code: MIT (see `LICENSE`). Food data: Open Food Facts, ODbL.
