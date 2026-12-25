# Digicheese-v2

## Getting Started

### Prerequisite :

Be sure to have Docker Desktop installed on your computer.

**Docker Desktop**: [Installation Guide](https://www.docker.com/products/docker-desktop/)

### 1. Clone the repository of this project

### 2. Configure environnement variables

Copy `.env.example` file at the root of the repository, and name its copy `.env`,
then define the variables inside it, to define your database.

Copy `.env.example` file in the frontend repository, and name its copy `.env`,
then define the variables inside it, to define your database.

### 3. Start Project

To build or rebuild the Project and start it, use this in your CLI:

```bash
docker-compose up --build --watch
```

When the project is already built, and doesn't need a rebuilt, use this instead:

```bash
docker-compose up --watch
```

The stack runs with the `dev` profile: demo users are created and the API documentation is
available on http://localhost:8080/swagger-ui/index.html.

The database schema is managed by Flyway (`backend/src/main/resources/db/migration`).
An existing database keeps its data.

## Checks

```bash
./check.sh                  # everything, in parallel
./check.sh backend          # formatting, style, tests, coverage (backend/target/site/jacoco)
./check.sh frontend         # formatting, lint, types, unit tests, build
./check.sh image            # production image of the backend
./check.sh e2e              # browser tests against the whole application, in temporary containers
```

Requirements: Docker, Java 21 or later, Node.js 24 (24.15 or later) and Google Chrome.
The tests use temporary containers, never the development database. The end-to-end tests listen on
port 15173, `E2E_PORT` changes it.

To fix the formatting: `./mvnw spotless:apply` in `backend`, `npm run format` in `frontend`.

## Outside the dev profile

`backend/build.Dockerfile` builds the production image. When the database has no administrator,
the application creates the first one from `ADMIN_EMAIL` and `ADMIN_PASSWORD`, and refuses to start
if they are missing.
