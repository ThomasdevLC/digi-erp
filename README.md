# Digicheese-v2

Management of the loyalty gifts of the DIGICHEESE cheese dairy: customers, orders, parcels and stocks.
Java 21 / Spring Boot, React / TypeScript, PostgreSQL, Redis.

## Start

With [Docker](https://www.docker.com/products/docker-desktop/) installed:

```bash
cp .env.example .env                    # then fill in the values
cp frontend/.env.example frontend/.env
docker compose up --build --watch
```

| Address                                     | Content                                                    |
| ------------------------------------------- | ---------------------------------------------------------- |
| http://localhost:5173                       | Application                                                |
| http://localhost:8080/swagger-ui/index.html | API documentation                                          |
| http://localhost:8025                       | Test mailbox: every email ends up there, none is delivered |
| http://localhost:8081                       | Database (Adminer, server `db`)                            |

The stack runs with the `dev` profile, which fills an empty database with demo data. An existing
database keeps its data: Flyway only updates its schema.

| Demo account    | Password  | Role                         |
| --------------- | --------- | ---------------------------- |
| `john@test.com` | `T@1234`  | Administrator (`ADMIN`)      |
| `anna@test.com` | `T2@abcd` | Parcel operator (`OP_COLIS`) |
| `mike@test.com` | `T3@xyz`  | Stock operator (`OP_STOCK`)  |

## Environment variables

| Variable                            | Content                                                |
| ----------------------------------- | ------------------------------------------------------ |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | PostgreSQL database                                    |
| `JWT_SECRET_KEY`                    | Secret signing the sessions: `openssl rand -base64 48` |
| `CORS_ALLOWED_ORIGINS`              | Address of the frontend                                |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`     | First administrator, outside the `dev` profile only    |
| `API_URL` (`frontend/.env`)         | Address of the API, for the development server         |

## Checks

```bash
./check.sh                  # everything, in parallel
./check.sh backend          # formatting, style, tests, coverage (backend/target/site/jacoco)
./check.sh frontend         # formatting, lint, types, unit tests, build
./check.sh image            # production image of the backend
./check.sh e2e              # browser tests against the whole application and the production image
```

Requirements: Docker, Java 21 or later, Node.js 24 (24.15 or later) and Google Chrome.
The tests use temporary containers, never the development database. The browser tests listen on the
ports 15173, 15180 and 15125 (`E2E_PORT`, `E2E_PRODUCTION_PORT` and `E2E_MAILBOX_PORT` change them).

To fix the formatting: `./mvnw spotless:apply` in `backend`, `npm run format` in `frontend`.

## Production

`backend/build.Dockerfile` builds the production image. Without the `dev` profile there is no demo
data and no API documentation, and emails are disabled. When the database has no administrator, the
application creates the first one from `ADMIN_EMAIL` and `ADMIN_PASSWORD`, and refuses to start if
they are missing.
