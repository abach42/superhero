# 🦸‍♂️ Superhero Spring Boot RESTful API
A RESTful API etude, using Spring 7.* , Spring Boot 4.* to find solutions and build tests as example 
code and to store contacts of your superheroes.

🚀 Start with `bin/start.sh` (see below)

You could get data calling e.g. `/api/v1/superheroes` and other endpoints. Prior get a JWT token. 
You can run unit, functional and integrative tests using oci container solution ("Testcontainers" 
feature of spring boot). 

![Swagger UI](src/main/resources/static/img/swg.png)

## 📜 Changelog

### Features 

* JWT auth, user roles
* Refresh token
* Tests (using testcontainers, liquibase)
* Database postgres + docker
* Pagination on listing
* Soft delete for superhero and user, cleaning database scheduler (to be discussed)
* Deployment example for static websites inside Springs Webserver, SPA
* AI search for similar skills and team recommendations
* MCP server for AI clients

### ✨ New for 2.2.0
* Token purpose by audience: each token carries `iss`, `aud` and `jti` and is only accepted where it was issued for, otherwise `401` (was `403`)
* Public url by env var `SUPERHERO_PUBLIC_URL`, JWT secret by env var `SUPERHERO_JWT_SECRET`
* Swagger shows basic auth for `login` and `mcp-token`, bearer for `refresh-token`
* Tokens issued before 2.2.0 are no longer valid, log in again and get a new MCP token

### 🐛 Fixed in 2.1.1
* `login` and `mcp-token` accept Basic auth only, a bearer token can no longer get fresh tokens

### ✨ New for 2.1.0
* MCP server at `/mcp` (read-only tools), token by `GET /api/v1/auth/mcp-token`

### ✨ New for 2.0.0
* Spring Boot 4.2, Spring AI 2.1, Spring Shell 4, Jackson 3, Testcontainers 2

## 🚀 Start project in your docker environment

👆 You will need 🐋 docker/ docker compose V2 installed on your OS.

Start with `bin/start.sh`

This will generate keys, make an image of Java project, start it in a docker container, 
initialize a postgres database as container, start a ollama container for semantic search 
and provide localhost, TLS at port 8443.

(Java will be installed inside the container, you do not need it in your OS).

### Go on using...

* Use some rest client: `GET https://localhost:8443/api/v1/superheroes/ HTTP/1.1` (Please use JWT).

* See OpenAPI definition at https://localhost:8443/swagger-ui/index.html. (Please write `index.html`, there is no redirect)

* See a chart of superhero skills (id: 1 - 16) https://localhost:8443/chart.html?id=1

* Use AI semantic search `GET /api/v1/superheroes/team?task=hack an AI overlord steering evil robots&teamSize=5`

* Use AI similarity search `GET /api/v1/superheroes/search?query=wise peaceful hero who resolves conflicts calmly&quantity=5`

* Use AI contextual explained research `GET /api/v1/superheroes/team/contextual?task=clean up city from bad police officers&teamSize=5`

* Use MCP at `https://localhost:8443/mcp` (read-only tools), token by `GET /api/v1/auth/mcp-token` (Basic auth, valid 30 days)
  - List your MCP tokens by `GET /api/v1/auth/mcp-tokens`, revoke one by `DELETE /api/v1/auth/mcp-tokens/{id}` (both with JWT). A revoked token is rejected on `/mcp` at once.

## <img src="./src/main/resources/static/img/jwt_logo.svg" width="20"> Using JWT

1. Get a token by authentication

        GET https://localhost:8443/api/v1/auth/login HTTP/1.1
        Authorization: Basic admin@example.com foobar

2. You will receive an authorization as JWT in payload of response body. 

   `login` and `mcp-token` accept Basic auth only. A bearer token (access, refresh or MCP token) is not read there and gets `401`, so no token can be traded for fresh ones. New tokens from a refresh token come from `refresh-token` only.

   Each token is bound to one audience (claim `aud`) and is only accepted there, otherwise `401`:

   | Token | `aud` |
   |---|---|
   | JWT | `{public-url}/api/v1` |
   | Refresh token | `{public-url}/api/v1/auth/refresh-token` |
   | MCP token | `{public-url}/mcp` |

   Issuer (`iss`) is the public url. Set it per deployment by env var `SUPERHERO_PUBLIC_URL` (default `https://localhost:8443`), tokens of another url are rejected.

   Tokens are signed with a secret from env var `SUPERHERO_JWT_SECRET` (at least 256 bits). The default in `application.yaml` is for localhost only, set your own in production.

3. Use JWT 

        GET https://localhost:8443/api/v1/superheroes HTTP/1.1
        Authorization: Bearer {{your-jwt-token}}

* Administrator role: 
  * user: admin@example.com
  * password: foobar
* User role: 
  * user: captain@example.com
  * password: foobar

## 🔧 Developing (using hot swapping of code)

👆 You will need docker/ docker compose V2 installed on your OS and Java 17

* Start application: `./bin/dev/start.sh`
  - Postgres database will be started and fully initialized in a docker container.
  - Spring-boot will be started.

* Start application without the language model (Ollama), e.g. to test auth or plain REST:

        ./mvnw spring-boot:run "-Dspring-boot.run.jvmArguments=-Dspring.docker.compose.file=src/main/resources/oci/db/docker-compose.yml"

  - Only the Postgres container is started, AI search and team recommendations will not work.
  - Pass the setting as system property (`jvmArguments`), not as program argument: Spring Shell reads program arguments as a command and stops the application.

* Run test by `bin/test.sh`.

* Open database client on `psql postgresql://db:db@localhost:55432/db`.

## Endpoints

### Authentication
* GET /api/v1/auth/login
* GET /api/v1/auth/refresh-token
* GET /api/v1/auth/mcp-token
* GET /api/v1/auth/mcp-tokens
* DELETE /api/v1/auth/mcp-tokens/{id}

### Superheroes
* GET /api/v1/superheroes
* GET /api/v1/superheroes/{id}
* POST /api/v1/superheroes
* PATCH /api/v1/superheroes/{id}
* DELETE /api/v1/superheroes/{id} 

### Skills
* GET /api/v1/skills
* GET /api/v1/skills/{id}

### Skill profile
* GET /api/v1/superheroes/{superheroId}/skill-profiles
* GET /api/v1/superheroes/{superheroId}/skill-profiles/{skillId}
* POST /api/v1/superheroes/{superheroId}/skill-profiles
* PATCH /api/v1/superheroes/{superheroId}/skill-profiles/{skillId}
* DELETE /api/v1/superheroes/{superheroId}/skill-profiles/{skillId}

### Semantic search 🧠
* GET /api/v1/superheroes/team
* GET /api/v1/superheroes/search
* GET /api/v1/superheroes/team/contextual