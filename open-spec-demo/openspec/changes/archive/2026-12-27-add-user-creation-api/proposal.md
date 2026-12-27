# Proposal: API de Criação e Consulta de Usuários

## Why

O projeto `open-spec-demo` atualmente contém apenas o esqueleto inicial de uma aplicação Spring Boot (`OpenSpecDemoApplication`), sem camada web, persistência ou domínio de negócio implementado. Para disponibilizar o cadastro inicial de usuários na aplicação de forma segura e testável, é necessário expor uma API REST dedicada para criação e consulta de usuários por identificador, garantindo validação de entrada, unicidade de e-mail e armazenamento seguro de senha via hash.

## What Changes

- Adicionar as dependências web, validação (`spring-boot-starter-validation`), persistência (`spring-boot-starter-data-jpa`), banco em memória (`h2`) e hashing de senha (`spring-security-crypto`) ao `build.gradle`.
- Configurar o datasource H2 em memória e propriedades JPA no `application.properties`.
- Criar o modelo de domínio `User`, repositório JPA, serviço de aplicação com normalização de e-mail e hash de senha (BCrypt) e DTOs de entrada/saída.
- Expor os endpoints REST:
  - `POST /api/v1/users` para criação de usuário com `name`, `email` e `password`.
  - `GET /api/v1/users/{id}` para consulta de usuário por `UUID`.
- Implementar tratamento global de erros no formato RFC 9457 (`ProblemDetail`) para validação (`400`), conflito de e-mail (`409`) e usuário não encontrado (`404`).
- Adicionar testes unitários e de integração cobrindo os cenários de sucesso e erro.

## Capabilities

### New Capabilities

- `users`: Cadastro e consulta de usuários por ID via API REST, incluindo validação de payload, unicidade case-insensitive de e-mail e proteção de senha por hash BCrypt.

### Modified Capabilities

- Nenhuma (projeto inicial sem specs anteriores em `openspec/specs/`).

## Impact

- **Build e configuração**: `build.gradle` e `src/main/resources/application.properties`.
- **Código-fonte**: novos pacotes sob `src/main/java/alairton/tec/open_spec_demo/user/` e `src/main/java/alairton/tec/open_spec_demo/common/error/`.
- **Testes**: novas suítes sob `src/test/java/alairton/tec/open_spec_demo/user/`.
- **Compatibilidade**: mudança aditiva em projeto greenfield, sem quebras de contrato existente.

## Out of Scope & Assumptions

### Out of Scope

- Autenticação e autorização (login, emissão/validação de JWT, controle de sessão ou proteção de rotas com Spring Security Web).
- Operações de listagem paginada, atualização (`PUT`/`PATCH`) e exclusão (`DELETE`) de usuários.
- Persistência em banco externo (PostgreSQL/MySQL) e versionamento de schema com Flyway/Liquibase.

### Assumptions

- O identificador do usuário será um `UUID` gerado automaticamente na persistência.
- O campo `email` será normalizado (`trim` e letras minúsculas) antes da verificação de unicidade e persistência.
- A senha exigirá entre 8 e 72 caracteres (compatível com o limite efetivo do BCrypt) e nunca será retornada em respostas da API.
- Os erros HTTP serão serializados como `application/problem+json` usando `ProblemDetail` do Spring.
