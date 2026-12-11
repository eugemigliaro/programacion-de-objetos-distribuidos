# APIs alternativas: GraphQL

Resolución propia sobre el proyecto `graphql-intro`. [API-T02] [API-C01] Origen: `POD-ITBA/Ejs/graphql-intro`, commit `8158637`.

Respecto del proyecto de la cátedra, sólo cambia `blog/PostController.java`, que resuelve:

| Ejercicio | Consigna | Resolución |
|---|---|---|
| 2 | Implementar el *query resolver*. [API-T02, p. 16] | `@QueryMapping recentPosts(count, offset)` |
| 3 y 4 | Resolver el autor del post y hacerlo por lotes. [API-T02, p. 19] [API-T02, p. 23] | `@BatchMapping author(List<Post>)`, que devuelve un `Mono<Map<Post, Author>>` y loguea cuántos posts resolvió juntos |
| 5 | Implementar la mutación de posts. [API-T02, p. 27] | `@MutationMapping createPost(...)`, con id `UUID` |

Las queries de prueba son las de `src/test/java/.../http/test.http`, sin cambios.
