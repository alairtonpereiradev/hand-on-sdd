# Hands-on SDD — User Management API com OpenSpec & Spring Boot 4

Projeto prático de **Spec-Driven Development (SDD)** utilizando **[OpenSpec](https://github.com/Fission-AI/OpenSpec)** para especificar, planejar, implementar, validar e evoluir uma API REST em **Java 25** e **Spring Boot 4.2.1**.

No fluxo SDD adotado neste repositório, cada funcionalidade nasce como uma mudança planejada em `openspec/changes/` (`proposal.md`, delta `spec.md`, `design.md` e `tasks.md`), é validada contra contratos formais antes e depois da codificação, e ao final é arquivada e sincronizada na especificação canônica do sistema (`openspec/specs/users/spec.md`).

---

## Sumário

- [Stack Tecnológica](#stack-tecnológica)
- [Estrutura do Repositório](#estrutura-do-repositório)
- [Especificações do Projeto (`users`)](#especificações-do-projeto-users)
  - [Regras de Negócio e Segurança](#regras-de-negócio-e-segurança)
  - [Contrato dos Endpoints REST](#contrato-dos-endpoints-rest)
  - [Padrão de Erros (RFC 9457 / Problem Details)](#padrão-de-erros-rfc-9457--problem-details)
- [Pré-requisitos e Instalação](#pré-requisitos-e-instalação)
- [Executando os Testes e a Aplicação](#executando-os-testes-e-a-aplicação)
- [Testando a API (Postman e cURL)](#testando-a-api-postman-e-curl)
- [Fluxo SDD e Histórico de Changes OpenSpec](#fluxo-sdd-e-histórico-de-changes-openspec)

---

## Stack Tecnológica

| Camada / Ferramenta | Tecnologia / Versão |
| :--- | :--- |
| **Linguagem** | Java `25` (Gradle Java Toolchain) |
| **Framework Web & DI** | Spring Boot `4.2.1` (`spring-boot-starter-webmvc`) |
| **Persistência** | Spring Data JPA + Hibernate (`spring-boot-starter-data-jpa`) |
| **Banco de Dados** | H2 Database em memória (`jdbc:h2:mem:openspecdemo`) |
| **Validação** | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| **Segurança de Senhas** | Spring Security Crypto (`BCryptPasswordEncoder`) |
| **Padronização de Erros** | RFC 9457 / `ProblemDetail` (`application/problem+json`) |
| **Build** | Gradle `9.9.4` (Gradle Wrapper incluso) |
| **Testes Automatizados** | JUnit 5, MockMvc, AssertJ e Mockito (`byte-buddy-agent` configurado para JDK 25) |
| **Spec-Driven Development** | OpenSpec `2.4.2` (`@fission-ai/openspec`) + Agent Skills (`.agents/skills/`) |

---

## Estrutura do Repositório

```text
hand-on-sdd/
├── README.md
└── open-spec-demo/
    ├── build.gradle
    ├── settings.gradle
    ├── gradlew / gradlew.bat
    ├── open-spec-demo.postman_collection.json      # Coleção Postman pronta (7 cenários)
    ├── .agents/
    │   └── skills/                                 # Agent Skills do OpenSpec (Antigravity / OpenCode)
    ├── openspec/
    │   ├── config.yaml                             # Configuração do schema SDD (spec-driven)
    │   ├── specs/
    │   │   └── users/
    │   │       └── spec.md                         # Especificação principal vigente da capacidade users
    │   └── changes/
    │       └── archive/                            # Histórico auditável de mudanças concluídas
    │           ├── 2026-12-27-add-user-creation-api/
    │           └── 2026-12-27-add-list-users-api/
    └── src/
        ├── main/
        │   ├── java/alairton/tec/open_spec_demo/
        │   │   ├── OpenSpecDemoApplication.java
        │   │   ├── common/
        │   │   │   ├── config/PasswordConfig.java
        │   │   │   └── error/GlobalExceptionHandler.java
        │   │   └── user/
        │   │       ├── CreateUserRequest.java
        │   │       ├── EmailAlreadyExistsException.java
        │   │       ├── User.java
        │   │       ├── UserController.java
        │   │       ├── UserNotFoundException.java
        │   │       ├── UserRepository.java
        │   │       ├── UserResponse.java
        │   │       └── UserService.java
        │   └── resources/
        │       └── application.properties
        └── test/
            └── java/alairton/tec/open_spec_demo/
                ├── OpenSpecDemoApplicationTests.java
                └── user/
                    ├── UserControllerIntegrationTest.java
                    └── UserServiceTest.java
```

---

## Especificações do Projeto (`users`)

A especificação canônica completa encontra-se em [`open-spec-demo/openspec/specs/users/spec.md`](open-spec-demo/openspec/specs/users/spec.md) e define **5 requisitos normativos** para o gerenciamento de usuários:

1. **Create user (`POST /api/v1/users`)** — Criação de usuário com geração de `UUID`, timestamp `createdAt` (UTC), normalização de dados e hash BCrypt.
2. **Validate user creation payload (`400 Bad Request`)** — Validação rigorosa de campos obrigatórios, formato e limites de tamanho com detalhes por campo.
3. **Enforce unique user email (`409 Conflict`)** — Unicidade *case-insensitive* de e-mail garantida na camada de serviço e por constraint única no banco (`uk_users_email`).
4. **Retrieve user by ID (`GET /api/v1/users/{id}`)** — Busca individual por `UUID` com tratamento de não encontrado (`404`) e parâmetro inválido (`400`).
5. **List all users (`GET /api/v1/users`)** — Listagem completa ordenada de forma determinística por ordem de criação (`createdAt ASC, id ASC`), retornando `[]` quando não há registros.

### Regras de Negócio e Segurança

- **Normalização automática na entrada:**
  - `name`: espaços nas extremidades são removidos (`trim`).
  - `email`: espaços nas extremidades são removidos e todos os caracteres são convertidos para minúsculas (`trim` + `toLowerCase(Locale.ROOT)`).
- **Regras de validação do payload (`CreateUserRequest`):**
  - `name`: obrigatório, não pode estar em branco, máximo de **120 caracteres**.
  - `email`: obrigatório, formato de e-mail válido, máximo de **255 caracteres**.
  - `password`: obrigatório, não pode estar em branco, entre **8 e 72 caracteres** (respeitando o limite efetivo do algoritmo BCrypt).
- **Proteção de credenciais:**
  - A senha em texto puro nunca é persistida; apenas o hash gerado por `BCryptPasswordEncoder` é salvo na coluna `password_hash`.
  - Nenhuma resposta HTTP da API expõe `password` ou `passwordHash` — o DTO de saída `UserResponse` contém exclusivamente `id`, `name`, `email` e `createdAt`.
- **Escopo de autenticação:**
  - O projeto utiliza `spring-security-crypto` (apenas criptografia de senha), mantendo os endpoints abertos sem filtro HTTP de login/JWT para foco no fluxo SDD.

---

### Contrato dos Endpoints REST

Base URL local padrão: `http://localhost:8080`

#### 1. Criar Usuário — `POST /api/v1/users`

- **Request (`Content-Type: application/json`):**
  ```json
  {
    "name": "Maria Silva",
    "email": "Maria.Silva@Example.com",
    "password": "StrongPassword1!"
  }
  ```
- **Response — `201 Created`:**
  - Header: `Location: /api/v1/users/550e8400-e29b-41d4-a716-446655440000`
  ```json
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "Maria Silva",
    "email": "maria.silva@example.com",
    "createdAt": "2026-12-27T17:30:00Z"
  }
  ```
- **Possíveis erros:**
  - `400 Bad Request` — falha de validação nos campos ou JSON malformado.
  - `409 Conflict` — e-mail já cadastrado (independentemente de maiúsculas/minúsculas).

#### 2. Listar Todos os Usuários — `GET /api/v1/users`

- **Response — `200 OK` (`application/json`):**
  - Retorna todos os usuários ordenados por `createdAt` ascendente (com desempate por `id` ascendente), ou `[]` caso não existam usuários cadastrados.
  ```json
  [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "name": "Maria Silva",
      "email": "maria.silva@example.com",
      "createdAt": "2026-12-27T17:30:00Z"
    }
  ]
  ```

#### 3. Buscar Usuário por ID — `GET /api/v1/users/{id}`

- **Response — `200 OK` (`application/json`):**
  ```json
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "Maria Silva",
    "email": "maria.silva@example.com",
    "createdAt": "2026-12-27T17:30:00Z"
  }
  ```
- **Possíveis erros:**
  - `400 Bad Request` — `{id}` não é um `UUID` válido.
  - `404 Not Found` — nenhum usuário encontrado para o `UUID` informado.

---

### Padrão de Erros (RFC 9457 / Problem Details)

Todos os erros tratados por `GlobalExceptionHandler` retornam `Content-Type: application/problem+json`:

- **Exemplo de erro de validação (`400 Bad Request`):**
  ```json
  {
    "type": "about:blank",
    "title": "Validation Failed",
    "status": 400,
    "detail": "Request payload validation failed",
    "instance": "/api/v1/users",
    "errors": [
      {
        "field": "email",
        "message": "Email must be a valid email address"
      },
      {
        "field": "password",
        "message": "Password must be between 8 and 72 characters"
      }
    ]
  }
  ```
- **Exemplo de conflito de e-mail (`409 Conflict`):**
  ```json
  {
    "type": "about:blank",
    "title": "Email Already Exists",
    "status": 409,
    "detail": "User with email 'maria.silva@example.com' already exists",
    "instance": "/api/v1/users"
  }
  ```

---

## Pré-requisitos e Instalação

### 1. Pré-requisitos

- **Git**
- **Java JDK 25** (necessário para o toolchain configurado em `build.gradle`: `JavaLanguageVersion.of(25)`)
  - *Sugestão de instalação via [SDKMAN!](https://sdkman.io/):*
    ```bash
    curl -s "https://get.sdkman.io" | bash
    source "$HOME/.sdkman/bin/sdkman-init.sh"
    sdk install java 25-tem
    ```
  - *Ou via download direto do [Eclipse Temurin JDK 25](https://adoptium.net/)* configurando `JAVA_HOME` e `PATH`.
- *(Opcional — para trabalhar nas especificações SDD)* **OpenSpec CLI (`>= 2.4.2`)**:
  - Exige **Node.js `>= 22.20.0`** (recomendado via `nvm`):
    ```bash
    nvm install 22
    npm install -g @fission-ai/openspec@latest
    ```
  - *(Opcional)* Para instalar o binário standalone do OpenSpec (que roda sem depender do Node):
    ```bash
    openspec install
    ```

### 2. Clonar o repositório

```bash
git clone https://github.com/alairtonpereiradev/hand-on-sdd.git
cd hand-on-sdd/open-spec-demo
```

Confirme que o Java 25 está ativo:

```bash
java -version
# Deve exibir versão 25.x
```

---

## Executando os Testes e a Aplicação

Todos os comandos abaixo devem ser executados dentro da pasta **`open-spec-demo/`** (o Gradle Wrapper `./gradlew` baixa automaticamente o Gradle `9.9.4` na primeira execução):

### Rodar toda a suíte de testes (unitários + integração)

```bash
./gradlew test
```
*(No Windows PowerShell/CMD, utilize `.\gradlew.bat test`.)*

### Iniciar a API localmente

```bash
./gradlew bootRun
```

A aplicação subirá em **`http://localhost:8080`** com banco H2 em memória (`create-drop` — os dados permanecem ativos enquanto o processo estiver em execução).

---

## Testando a API (Postman e cURL)

### Opção 1: Coleção Postman inclusa no projeto

O arquivo [`open-spec-demo/open-spec-demo.postman_collection.json`](open-spec-demo/open-spec-demo.postman_collection.json) já contém **7 requisições prontas** com scripts de teste automatizados:

1. `1. Criar Usuário (201 Created)` *(salva automaticamente o `id` retornado na variável `{{userId}}` da coleção)*
2. `2. Listar Todos os Usuários (200 OK)`
3. `3. Buscar Usuário por ID (200 OK)` *(consome `{{userId}}` automaticamente)*
4. `4. Erro 409 - E-mail Duplicado`
5. `5. Erro 400 - Validação de Campos`
6. `6. Erro 404 - Usuário Não Encontrado`
7. `7. Erro 400 - UUID Inválido`

**Como importar:**
1. Abra o **Postman Desktop** *(recomendado para requisições a `localhost:8080`; caso utilize o Postman Web no navegador, selecione o **Desktop Agent** no canto inferior direito em vez do *Cloud Agent*)*.
2. Clique em **Import** e selecione `open-spec-demo/open-spec-demo.postman_collection.json`.

### Opção 2: Testando via terminal (`curl`)

```bash
# 1. Criar um usuário (201 Created)
curl -i -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Alairton",
    "email": "alairton@exemplo.com",
    "password": "senhaSegura123"
  }'

# 2. Listar todos os usuários cadastrados (200 OK)
curl -i http://localhost:8080/api/v1/users

# 3. Buscar usuário por UUID (substitua pelo id retornado no passo 1)
curl -i http://localhost:8080/api/v1/users/<UUID_DO_USUARIO>
```

---

## Fluxo SDD e Histórico de Changes OpenSpec

Dentro de `open-spec-demo/`, você pode inspecionar e validar as especificações a qualquer momento com a CLI do OpenSpec:

```bash
# Listar especificações ativas e quantidade de requisitos
openspec list --specs

# Exibir a especificação completa da capacidade users
openspec show users --type spec

# Validar todas as especificações em modo estrito
openspec validate --specs --strict
```

### Histórico de mudanças arquivadas

1. **[`2026-12-27-add-user-creation-api`](open-spec-demo/openspec/changes/archive/2026-12-27-add-user-creation-api)** — Estruturação inicial da capacidade `users`, persistência JPA/H2, hash BCrypt, tratamento global `ProblemDetail`, `POST /api/v1/users` e `GET /api/v1/users/{id}`.
2. **[`2026-12-27-add-list-users-api`](open-spec-demo/openspec/changes/archive/2026-12-27-add-list-users-api)** — Adição do requisito `List all users` (`GET /api/v1/users`) com ordenação determinística por `createdAt ASC, id ASC`, cobertura de testes e atualização da coleção Postman.
