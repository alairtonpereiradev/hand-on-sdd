# Design: Listagem de Usuários Cadastrados

## Context

O módulo `alairton.tec.open_spec_demo.user` já possui a entidade `User`, `UserRepository` (`JpaRepository<User, UUID>`), `UserService`, `UserController` (`@RequestMapping("/api/v1/users")`) e o DTO `UserResponse` (`id`, `name`, `email`, `createdAt`). Veja `proposal.md` para a motivação e `specs/users/spec.md` para o contrato comportamental.

## Goals / Non-Goals

**Goals:**
- Expor `GET /api/v1/users` reutilizando integralmente o DTO `UserResponse` para manter consistência de representação e garantia de não exposição de `passwordHash`.
- Garantir ordenação determinística na consulta ao banco de dados (`createdAt ASC, id ASC`).

**Non-Goals:**
- Introduzir paginação (`Pageable` / `Page<UserResponse>`), filtros dinâmicos ou novos DTOs de envelope.

## Decisions

### 1. Retorno de array JSON direto (`List<UserResponse>`) em vez de envelope paginado

- **Escolha:** `ResponseEntity<List<UserResponse>>` serializado diretamente como array JSON (`[...]`).
- **Alternativa considerada:** `Page<UserResponse>` do Spring Data (`content`, `totalElements`, `totalPages`).
- **Justificativa:** para o escopo atual da aplicação demonstrativa (H2 em memória e exploração via Postman), um array JSON direto reduz complexidade desnecessária no contrato e mantém simetria direta com `UserResponse` retornado em `GET /api/v1/users/{id}`.

### 2. Ordenação determinística na camada de persistência

- **Escolha:** declarar `List<User> findAllByOrderByCreatedAtAscIdAsc()` (ou `Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"))` via `userRepository.findAll(Sort)`) dentro de `@Transactional(readOnly = true)` em `UserService.findAll()`.
- **Alternativa considerada:** `userRepository.findAll()` sem ordenação explícita.
- **Justificativa:** consultas SQL sem `ORDER BY` não possuem ordem garantida; ordenar por `createdAt ASC` com desempate por `id ASC` torna a resposta previsível para clientes e asserções de testes automatizados.

## Risks / Trade-offs

- **Crescimento irrestrito da lista sem paginação** → Aceitável para o banco H2 volátil de demonstração; caso o projeto evolua para banco persistente em produção, pode-se introduzir paginação opcional ou um endpoint/versão paginada em uma change futura.
