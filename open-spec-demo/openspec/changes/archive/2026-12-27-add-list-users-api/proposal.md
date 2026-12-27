# Proposal: Listagem de Usuários Cadastrados

## Why

Atualmente a API de usuários expõe apenas a criação (`POST /api/v1/users`) e a consulta individual por identificador (`GET /api/v1/users/{id}`), o que impede clientes (como o Postman) de visualizar todos os usuários já cadastrados sem conhecer previamente cada `UUID`. Adicionar o endpoint `GET /api/v1/users` completa o fluxo básico de consulta da coleção de usuários.

## What Changes

- Expor o endpoint `GET /api/v1/users` em `UserController` retornando `200 OK` com um array JSON de `UserResponse` (`id`, `name`, `email` e `createdAt`).
- Adicionar o método de leitura `findAll()` em `UserService` retornando os usuários ordenados por data de criação (`createdAt` ascendente, com desempate por `id` ascendente) e nunca expondo `password` ou `passwordHash`.
- Adicionar consulta ordenada em `UserRepository` (`findAllByOrderByCreatedAtAscIdAsc()`).
- Cobrir o novo comportamento em testes unitários (`UserServiceTest`) e de integração (`UserControllerIntegrationTest`), incluindo lista vazia (`[]`) e lista com múltiplos usuários.
- Atualizar a coleção `open-spec-demo.postman_collection.json` incluindo a requisição de listagem de todos os usuários.

## Capabilities

### New Capabilities

- Nenhuma.

### Modified Capabilities

- `users`: Adicionar o requisito de listagem de todos os usuários cadastrados via `GET /api/v1/users`, retornando `200 OK` com array JSON ordenado por ordem de criação (`createdAt` ascendente) e lista vazia quando não houver registros, sem expor credenciais.

## Impact

- **Código-fonte**: `UserRepository.java`, `UserService.java` e `UserController.java` em `src/main/java/alairton/tec/open_spec_demo/user/`.
- **Testes**: `UserServiceTest.java` e `UserControllerIntegrationTest.java` em `src/test/java/alairton/tec/open_spec_demo/user/`.
- **Ferramentas de teste manual**: `open-spec-demo.postman_collection.json`.
- **Compatibilidade**: mudança estritamente aditiva; contratos existentes de `POST /api/v1/users` e `GET /api/v1/users/{id}` permanecem inalterados.

## Out of Scope & Assumptions

### Out of Scope

- Paginação (`page`, `size`), ordenação dinâmica via query params e filtros de busca por nome ou e-mail.
- Autenticação, autorização ou controle de acesso por perfil.

### Assumptions

- Para o escopo atual da aplicação demonstrativa (banco H2 em memória), `GET /api/v1/users` retorna diretamente um array JSON (`List<UserResponse>`) ordenado por `createdAt` ascendente (e `id` ascendente em caso de empate), retornando `[]` com status `200 OK` quando não existirem usuários cadastrados.
