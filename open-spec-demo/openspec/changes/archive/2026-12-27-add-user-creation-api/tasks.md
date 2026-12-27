## 1. Configuração do projeto e banco H2

- [x] 1.1 Adicionar ao `build.gradle` as dependências web MVC (`spring-boot-starter-webmvc` ou `spring-boot-starter-web`), `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `org.springframework.security:spring-security-crypto`, `runtimeOnly 'com.h2database:h2'` e dependências de teste web necessárias para Spring Boot 4.2.1.
- [x] 1.2 Configurar o datasource H2 em memória (`jdbc:h2:mem:openspecdemo;DB_CLOSE_DELAY=-1`), `spring.jpa.hibernate.ddl-auto=create-drop` e `spring.jpa.open-in-view=false` em `src/main/resources/application.properties`.
- [x] 1.3 Executar `./gradlew test` para confirmar que o contexto Spring Boot inicializa corretamente com H2, JPA e Web MVC.

## 2. Domínio e persistência de usuários

- [x] 2.1 Criar a entidade JPA `User` em `alairton.tec.open_spec_demo.user` mapeada para a tabela `users` com colunas `id` (UUID gerado), `name` (máx. 120, não nulo), `email` (máx. 255, não nulo, constraint única `uk_users_email`), `password_hash` (não nulo) e `created_at` (`Instant`, não nulo).
- [x] 2.2 Criar `UserRepository` estendendo `JpaRepository<User, UUID>` com método `boolean existsByEmail(String email)`.

## 3. Regras de negócio e segurança de senha

- [x] 3.1 Criar `PasswordConfig` em `alairton.tec.open_spec_demo.common.config` expondo o `@Bean PasswordEncoder` com `BCryptPasswordEncoder`.
- [x] 3.2 Criar as exceções de domínio `EmailAlreadyExistsException` e `UserNotFoundException` em `alairton.tec.open_spec_demo.user`.
- [x] 3.3 Criar os DTOs `CreateUserRequest` (com anotações `@NotBlank`, `@Email`, `@Size` conforme a spec) e `UserResponse` (`id`, `name`, `email`, `createdAt`, sem campos de senha) em `alairton.tec.open_spec_demo.user`.
- [x] 3.4 Implementar `UserService` com:
  - `create(CreateUserRequest)`: normalização de `name` (`trim`) e `email` (`trim` + `toLowerCase(Locale.ROOT)`), checagem de duplicidade, hash BCrypt da senha, persistência com `saveAndFlush` e tradução de `DataIntegrityViolationException` para `EmailAlreadyExistsException`.
  - `findById(UUID)`: busca somente leitura lançando `UserNotFoundException` quando inexistente.

## 4. Camada REST e tratamento de erros

- [x] 4.1 Implementar `UserController` em `alairton.tec.open_spec_demo.user` expondo `POST /api/v1/users` (retornando `201 Created`, header `Location: /api/v1/users/{id}` e `UserResponse`) e `GET /api/v1/users/{id}` (retornando `200 OK` e `UserResponse`).
- [x] 4.2 Implementar `GlobalExceptionHandler` (`@RestControllerAdvice`) em `alairton.tec.open_spec_demo.common.error` retornando `ProblemDetail` (`application/problem+json`) para validação (`400` com detalhes por campo), parâmetros/UUID inválidos (`400`), usuário não encontrado (`404`) e e-mail duplicado (`409`).

## 5. Testes e verificação

- [x] 5.1 Escrever testes unitários para `UserService` cobrindo normalização de `name`/`email`, hashing BCrypt da senha, conflito de e-mail duplicado e busca por ID existente/inexistente.
- [x] 5.2 Escrever testes de integração HTTP (`UserControllerIntegrationTest`) cobrindo:
  - `POST /api/v1/users` com sucesso (`201 Created`, header `Location`, ausência de `password`/`passwordHash` no JSON e senha armazenada em hash BCrypt no H2).
  - `POST /api/v1/users` com campos ausentes/em branco, e-mail inválido e senha fora de 8–72 caracteres (`400 Bad Request` com `application/problem+json` e detalhes por campo).
  - `POST /api/v1/users` com e-mail duplicado variando maiúsculas/minúsculas (`409 Conflict`).
  - `GET /api/v1/users/{id}` existente (`200 OK`, sem senha), inexistente (`404 Not Found`) e UUID inválido (`400 Bad Request`).
- [x] 5.3 Executar `./gradlew test` e confirmar que todos os testes passam sem falhas.
