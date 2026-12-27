# Tasks

## 1. Persistência e Serviço de Listagem

- [x] 1.1 Declarar `List<User> findAllByOrderByCreatedAtAscIdAsc()` em `UserRepository` e implementar `List<UserResponse> findAll()` (`@Transactional(readOnly = true)`) em `UserService`, adicionando testes unitários em `UserServiceTest` para validar retorno de lista vazia e lista ordenada mapeada para `UserResponse`.

## 2. Endpoint REST e Coleção Postman

- [x] 2.1 Expor `@GetMapping` em `UserController` (`GET /api/v1/users`) retornando `200 OK` com `List<UserResponse>` e adicionar testes em `UserControllerIntegrationTest` validando os cenários de lista vazia (`[]`) e múltiplos usuários ordenados por `createdAt` sem expor `password` ou `passwordHash`.
- [x] 2.2 Atualizar `open-spec-demo.postman_collection.json` incluindo a requisição `Listar Todos os Usuários (200 OK)` (`GET {{baseUrl}}/api/v1/users`) e verificar que o JSON da coleção é válido.

## 3. Verificação Geral

- [x] 3.1 Executar a suíte completa `./gradlew test` e confirmar que todos os testes unitários e de integração passam sem regressões.

## Workflow follow-up

- Arquivar a change `add-list-users-api` sincronizando a delta spec em `openspec/specs/users/spec.md` após revisão da implementação.
