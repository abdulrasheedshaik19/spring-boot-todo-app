# API & Domain Model

| Property | Value |
|---|---|
| Source Path | `spring-boot-todo-app/src/main/java` |
| Story ID | `US-01` |
| Generator | `DocGeneratorMain` |

## Controller Endpoints

| HTTP Method | Path | Handler |
|---|---|---|
| GET | `/` | `TodoController#index` |
| POST | `/todoDelete/{id}` | `TodoController#delete` |
| POST | `/todoNew` | `TodoController#add` |
| POST | `/todoUpdate/{id}` | `TodoController#update` |
| GET | `/todos` | `TodoController#todos` |

## Domain Entities

### `co.sohamds.spring.todo.domain.Todo`

| Field | Type | Key Annotations |
|---|---|---|
| `completed` | `String` | `Not Found` |
| `id` | `long` | `@Id`, `@GeneratedValue` |
| `todoItem` | `String` | `Not Found` |
