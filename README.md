# kotlin-spring-tasks-api

[Português](#português) | [English](#english)

![CI](https://github.com/mlisboabreu/kotlin-spring-tasks-api/actions/workflows/ci.yml/badge.svg)

---

## Português

API REST de tarefas escrita em **Kotlin** com **Spring Boot 3** (Java 21). Cada usuário se cadastra, faz login e gerencia apenas as suas próprias tarefas.

### O que tem no projeto

- Kotlin 2 + Spring Boot 3.5 (Web, Data JPA, Security, Validation, Actuator)
- Persistência com **Spring Data JPA / Hibernate**: **H2** em memória por padrão e **PostgreSQL** pelo perfil `postgres`
- Autenticação **JWT** (biblioteca jjwt) com senha em BCrypt
- Isolamento por usuário: tarefa de outro usuário responde `404`
- Validação de entrada (`400`), e-mail duplicado (`409`), credenciais inválidas e token ausente/inválido (`401`)
- Testes com **JUnit 5**: unitários (MockK) e de integração (MockMvc + H2)
- **Dockerfile** e **docker-compose** (API + PostgreSQL)
- **CI** com GitHub Actions (`./gradlew test`)

### Endpoints

| Método | Rota | Auth | Descrição |
|---|---|---|---|
| POST | `/api/auth/register` | não | cadastra usuário (`email`, `password` com 8+ caracteres) |
| POST | `/api/auth/login` | não | devolve `{ "token": "..." }` |
| GET | `/api/tasks?status=TODO\|IN_PROGRESS\|DONE` | Bearer | lista tarefas do usuário (filtro opcional) |
| POST | `/api/tasks` | Bearer | cria tarefa (`title`, `description?`, `status?`) |
| GET | `/api/tasks/{id}` | Bearer | busca uma tarefa |
| PUT | `/api/tasks/{id}` | Bearer | atualiza tarefa |
| DELETE | `/api/tasks/{id}` | Bearer | remove tarefa |
| GET | `/actuator/health` | não | status da aplicação |

### Como rodar

Requisitos: **JDK 21**. O Gradle é baixado automaticamente pelo wrapper.

```bash
./gradlew bootRun            # H2 em memória, sobe em http://localhost:8080
```

Com PostgreSQL via Docker:

```bash
docker compose up --build    # API em :8080, PostgreSQL em :5432
```

Exemplo de uso:

```bash
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"ana@example.com","password":"password123"}'
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"ana@example.com","password":"password123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -X POST localhost:8080/api/tasks -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"estudar Kotlin"}'
curl localhost:8080/api/tasks -H "Authorization: Bearer $TOKEN"
```

Configuração: defina `JWT_SECRET` (mínimo 32 caracteres). O valor padrão do `application.yml` serve só para desenvolvimento.

### Testes

```bash
./gradlew test
```

17 testes: `JwtServiceTest` (4), `TaskServiceTest` (5, MockK) e `ApiIntegrationTest` (8, MockMvc + H2).

### Limitações conhecidas

- O esquema do banco é criado pelo Hibernate (`ddl-auto: update`); não há migrations (Flyway/Liquibase).
- Não há refresh token, papéis (roles) nem paginação. É um projeto de estudo.

---

## English

A task-management REST API written in **Kotlin** with **Spring Boot 3** (Java 21). Each user registers, logs in and manages only their own tasks.

### What is inside

- Kotlin 2 + Spring Boot 3.5 (Web, Data JPA, Security, Validation, Actuator)
- Persistence with **Spring Data JPA / Hibernate**: in-memory **H2** by default and **PostgreSQL** through the `postgres` profile
- **JWT** authentication (jjwt library) with BCrypt password hashing
- Per-user isolation: another user's task answers `404`
- Input validation (`400`), duplicate email (`409`), bad credentials and missing/invalid token (`401`)
- **JUnit 5** tests: unit (MockK) and integration (MockMvc + H2)
- **Dockerfile** and **docker-compose** (API + PostgreSQL)
- **CI** with GitHub Actions (`./gradlew test`)

### Endpoints

See the table in the Portuguese section; routes and payloads are the same.

### How to run

Requirements: **JDK 21**. Gradle is downloaded by the wrapper.

```bash
./gradlew bootRun            # in-memory H2, serves http://localhost:8080
docker compose up --build    # API on :8080 + PostgreSQL on :5432
```

Set `JWT_SECRET` (at least 32 characters) outside development; the default in `application.yml` is for local use only.

### Tests

```bash
./gradlew test
```

17 tests: `JwtServiceTest` (4), `TaskServiceTest` (5, MockK) and `ApiIntegrationTest` (8, MockMvc + H2).

### Known limitations

- The schema is created by Hibernate (`ddl-auto: update`); there are no Flyway/Liquibase migrations.
- No refresh tokens, roles or pagination. This is a learning project.
