# Design: API de Criação e Consulta de Usuários

## Context

O repositório `open-spec-demo` (`group = 'alairton.tec'`, pacote base `alairton.tec.open_spec_demo`) utiliza Java 25, Gradle e Spring Boot `4.2.1`. Atualmente, `build.gradle` inclui apenas `spring-boot-starter` e `spring-boot-starter-test`, e `src/main/resources/application.properties` define apenas `spring.application.name=open-spec-demo`.

Esta mudança introduz a primeira capacidade REST persistente da aplicação (`users`), contemplando os endpoints `POST /api/v1/users` e `GET /api/v1/users/{id}` com persistência em banco H2 em memória via Spring Data JPA e hash seguro de senha.

## Goals / Non-Goals

### Goals

- Expor uma API REST aderente ao contrato definido em `specs/users/spec.md` (`POST /api/v1/users` e `GET /api/v1/users/{id}`).
- Garantir integridade dos dados com Bean Validation na borda HTTP e constraint única de e-mail na tabela `users`.
- Armazenar senhas exclusivamente como hash BCrypt, sem jamais expor `password` ou `passwordHash` em respostas JSON.
- Retornar erros HTTP consistentes via RFC 9457 (`ProblemDetail` / `application/problem+json`).
- Manter organização modular por feature e cobertura automatizada com testes unitários e de integração.

### Non-Goals

- Configurar autenticação/autorização de endpoints (JWT, OAuth2 ou Spring Security Filter Chain).
- Implementar operações de listagem, atualização ou remoção de usuários.
- Configurar bancos externos ou ferramentas de migração (Flyway/Liquibase).

## Decisions

### 1. Dependências no `build.gradle` (Spring Boot 4.2.1)

Adicionar ao `build.gradle`:
- `implementation 'org.springframework.boot:spring-boot-starter-webmvc'` (starter web MVC modular do Spring Boot 4; alternativamente `spring-boot-starter-web`, verificando compatibilidade na etapa de build)
- `implementation 'org.springframework.boot:spring-boot-starter-data-jpa'`
- `implementation 'org.springframework.boot:spring-boot-starter-validation'`
- `implementation 'org.springframework.security:spring-security-crypto'`
- `runtimeOnly 'com.h2database:h2'`
- `testImplementation 'org.springframework.boot:spring-boot-starter-webmvc-test'` (caso necessário para `MockMvc`/`@WebMvcTest` no Spring Boot 4)

**Justificativa para `spring-security-crypto` em vez de `spring-boot-starter-security`:** fornece `PasswordEncoder` e `BCryptPasswordEncoder` sem ativar a auto-configuração de segurança HTTP do Spring Security (que bloquearia todos os endpoints por padrão exigindo autenticação fora do escopo desta mudança).

### 2. Organização de pacotes

Estruturar por feature sob `alairton.tec.open_spec_demo`:

```text
alairton.tec.open_spec_demo
├── OpenSpecDemoApplication.java
├── common
│   ├── config
│   │   └── PasswordConfig.java
│   └── error
│       └── GlobalExceptionHandler.java
└── user
    ├── CreateUserRequest.java
    ├── EmailAlreadyExistsException.java
    ├── User.java
    ├── UserController.java
    ├── UserNotFoundException.java
    ├── UserRepository.java
    ├── UserResponse.java
    └── UserService.java
```

**Justificativa:** reduz acoplamento entre camadas artificiais em um projeto enxuto e facilita evolução futura para novas features.

### 3. Modelo de dados e persistência (H2 + JPA)

Entidade JPA `User` mapeada para a tabela `users` (`@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))`):

| Campo Java     | Coluna          | Tipo SQL / JPA         | Restrições                          |
|----------------|-----------------|------------------------|-------------------------------------|
| `id`           | `id`            | `UUID` (`@Id`, `UUID`) | PK, gerado automaticamente          |
| `name`         | `name`          | `VARCHAR(120)`         | NOT NULL                            |
| `email`        | `email`         | `VARCHAR(255)`         | NOT NULL, UNIQUE (`uk_users_email`) |
| `passwordHash` | `password_hash` | `VARCHAR(255)`         | NOT NULL                            |
| `createdAt`    | `created_at`    | `TIMESTAMP` (`Instant`)| NOT NULL, preenchido na criação     |

Configuração no `application.properties`:
- `spring.datasource.url=jdbc:h2:mem:openspecdemo;DB_CLOSE_DELAY=-1`
- `spring.datasource.driver-class-name=org.h2.Driver`
- `spring.datasource.username=sa`
- `spring.datasource.password=`
- `spring.jpa.hibernate.ddl-auto=create-drop`
- `spring.jpa.open-in-view=false`

**Justificativa:** `DB_CLOSE_DELAY=-1` mantém o banco em memória ativo durante toda a vida da JVM; `open-in-view=false` evita sessões Hibernate abertas na camada web; a tabela `users` evita conflito com a palavra reservada `USER` do H2.

### 4. Regras de negócio, normalização e segurança de senha

- `PasswordConfig` expõe um `@Bean PasswordEncoder` com `new BCryptPasswordEncoder()`.
- No `UserService.create(CreateUserRequest)`:
  1. Normaliza `name = request.name().trim()` e `email = request.email().trim().toLowerCase(Locale.ROOT)`.
  2. Verifica `userRepository.existsByEmail(email)`; se existir, lança `EmailAlreadyExistsException`.
  3. Gera o hash com `passwordEncoder.encode(request.password())`.
  4. Persiste a entidade `User` com `createdAt = Instant.now()` via `userRepository.saveAndFlush(user)` dentro de `@Transactional`.
  5. Captura `DataIntegrityViolationException` (caso de escrita concorrente com o mesmo e-mail) e converte para `EmailAlreadyExistsException`.
- No `UserService.findById(UUID id)`:
  - Executa consulta em `@Transactional(readOnly = true)` via `userRepository.findById(id)`.
  - Se não encontrado, lança `UserNotFoundException`.

### 5. Contrato HTTP e DTOs

- **`CreateUserRequest` (Java `record`)**:
  - `@NotBlank @Size(max = 120) String name`
  - `@NotBlank @Email @Size(max = 255) String email`
  - `@NotBlank @Size(min = 8, max = 72) String password`
- **`UserResponse` (Java `record`)**:
  - `UUID id`, `String name`, `String email`, `Instant createdAt`
  - Método fábrica `UserResponse.from(User user)` garante que `passwordHash` nunca seja serializado.
- **Endpoints (`UserController`)**:
  - `POST /api/v1/users`: recebe `@Valid @RequestBody CreateUserRequest`, retorna `ResponseEntity.created(URI.create("/api/v1/users/" + response.id())).body(response)` (`201 Created` + header `Location`).
  - `GET /api/v1/users/{id}`: recebe `@PathVariable UUID id`, retorna `ResponseEntity.ok(response)` (`200 OK`).
- **Tratamento de Erros (`GlobalExceptionHandler` com `@RestControllerAdvice`)**:
  - `MethodArgumentNotValidException` → `400 Bad Request` (`ProblemDetail`) com propriedade customizada `errors` listando campo e mensagem.
  - `MethodArgumentTypeMismatchException` / `HttpMessageNotReadableException` → `400 Bad Request` (`ProblemDetail`).
  - `EmailAlreadyExistsException` → `409 Conflict` (`ProblemDetail`).
  - `UserNotFoundException` → `404 Not Found` (`ProblemDetail`).

## Risks / Trade-offs

- **Persistência volátil (H2 em memória):** os dados são perdidos ao encerrar a aplicação. *Mitigação:* aceitável para o escopo de demonstração; o uso de JPA padrão permite migrar para PostgreSQL alterando apenas driver/datasource e adicionando Flyway.
- **Endpoints sem autenticação:** como `spring-security-crypto` não ativa proteção de rotas, os endpoints ficam acessíveis sem credenciais nesta etapa. *Mitigação:* documentado explicitamente em Out of Scope para ser tratado em uma mudança futura de autenticação.
- **Diferenças de starters no Spring Boot 4.2.1:** o Spring Boot 4 modularizou os starters web (`spring-boot-starter-webmvc` / `spring-boot-starter-webmvc-test`). *Mitigação:* a primeira tarefa de implementação validará a resolução de dependências com `./gradlew test` antes de avançar para a camada de domínio.
