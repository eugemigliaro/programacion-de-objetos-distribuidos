# Apunte 10: APIs alternativas (bytes, SOAP, REST, GraphQL y eventos)

> **Para qué sirve este apunte.** gRPC fue la forma de comunicación que la materia analizó por dentro. Esta unidad recorre las alternativas más populares para exponer servicios y cuándo conviene cada una. En el final aparecen siempre: **tres características de REST** y **para qué sirve el batch loader de GraphQL** son de las preguntas más repetidas, y también **qué es una API basada en eventos**.
>
> Requisito: [apunte 4](04-grpc-fundamentos.md). Fuentes: [API-T01] (bytes, SOAP, REST) y [API-T02] (GraphQL y eventos).

## 1. Cómo se elige una API

Hoy los roles de cliente y servidor no los toman sólo computadoras: también celulares, sensores, IoT, electrodomésticos y maquinarias. Y los servicios se resuelven colaborando entre varios componentes, lo que multiplica las formas de comunicarlos. [API-T01, p. 2] [API-T01, p. 3]

La **forma de la API** es lo central: define la semántica y qué operaciones se pueden hacer al consumir un servicio. [API-T01, p. 4] Casi cualquier estilo resuelve casi cualquier API, pero para elegir el "mejor" se miran: [API-T01, p. 5]

- las **formas de comunicación y su periodicidad** (¿pido cuando quiero, o me avisan cuando pasa algo?);
- el **transporte**;
- la **diversidad de clientes**, lenguajes y tecnologías;
- cómo se **describen las operaciones**;
- la **diversidad de los payloads**.

### El servicio de ejemplo

Todas las variantes exponen **el mismo dominio**: autores y posts, con tablas `AUTHORS (id, name)` y `POSTS (id, title, content, author_id)`, comandos para crear autores y posts, y consultas para listarlos u obtenerlos por id. [API-T01, p. 7] [API-T01, p. 8] Un backend común de casos de uso y repositorios (JPA sobre PostgreSQL) se expone por cuatro procesos: bytes por TCP en el 9090, SOAP sobre HTTP en el 8082, REST sobre HTTP en el 8081 y GraphQL sobre HTTP y WebSocket. [API-T01, p. 9] Comparar los cuatro sobre el mismo dominio es la mejor forma de estudiarlos.

## 2. Tira de bytes

La forma más **primitiva**: se abre un **socket** y se acuerda, **por documentación**, cómo se codifican el request y la response. Durante mucho tiempo fue la única opción y todavía hay APIs *legacy* así. [API-T01, p. 11] [API-T01, p. 12]

```
Request:   [opcode: 1 byte][campos del opcode, en orden]
           0x01 CREATE_AUTHOR  → UTF name
           0x02 CREATE_POST    → long authorId, UTF title, UTF content
           0x03 LIST_AUTHORS   → (nada)
           0x04 LIST_POSTS     → boolean filterByAuthor [, long authorId]

Response:  [status: 1 byte: 0x00 OK / 0x01 ERROR][si ERROR: UTF message | si OK: payload]
```

[API-T01, p. 13] [API-T01, p. 14] [API-T01, p. 15] [API-T01, p. 16]

Todo el contrato vive en un documento: si cliente y servidor no lo respetan al byte, se rompe. Es exactamente el trabajo (protocolo, serialización, errores) que un middleware RPC le saca a la aplicación ([apunte 4](04-grpc-fundamentos.md#3-ipc-con-sockets-y-sus-problemas)) *(inferencia)*.

## 3. SOAP

**SOAP** (*Simple Object Access Protocol*) es un **protocolo estándar** que intercambia datos en **XML**; la definición de los servicios también es XML. [API-T01, p. 18] [API-T01, p. 19]

Tres características: [API-T01, p. 20]

- **Extensibilidad:** se puede extender para servicios complejos o para agregar seguridad y ruteo.
- **Neutralidad:** usa TCP y se puede montar sobre distintos protocolos de aplicación: HTTP, SMTP, JMS.
- **Independencia:** al definirse en XML, admite cualquier lenguaje y paradigma.

### El mensaje

| Parte | Obligatoria | Contenido |
|---|---|---|
| `Envelope` | sí | Engloba todo. |
| `Header` | no | Datos complementarios, por ejemplo de autenticación. |
| `Body` | sí | El contenido del mensaje. |
| `Fault` | no | Los errores, si los hubo. |

[API-T01, p. 21] [API-T01, p. 22]

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:cat="http://itba.edu.ar/pod/api/soap">
  <soapenv:Header/>
  <soapenv:Body>
    <cat:createAuthorRequest>
      <cat:name>Julio Cortázar</cat:name>
    </cat:createAuthorRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

[API-T01, p. 23] Un error vuelve como `<soapenv:Fault>` con `faultcode` (por ejemplo `soapenv:Client`) y `faultstring`. [API-T01, p. 25]

### El contrato: WSDL y XSD

El servicio se define en un **WSDL** (*Web Services Description Language*): operaciones disponibles, tipos de datos y ubicación del servidor. [API-T01, p. 26]

| Elemento del WSDL | Qué define | Analogía con gRPC *(inferencia)* |
|---|---|---|
| `types` | Tipos y estructuras XML, normalmente con XSD. | Los `message` del `.proto`. |
| `message` | Los datos que se intercambian, separando entrada y salida de cada operación. | Request y response de cada `rpc`. |
| `portType` | La interfaz abstracta: qué operaciones hay y qué mensajes entran y salen. | El `service`. |
| `binding` | Cómo viajan: transporte (SOAP sobre HTTP) y estilo de serialización (`document`/`literal`). | HTTP/2 + protobuf, fijos en gRPC. |
| `service` / `port` | El endpoint concreto: une `portType` y `binding` con una URL. | La dirección del channel. |

[API-T01, p. 27] [API-T01, p. 32] [API-T01, p. 33] [API-T01, p. 34] [API-T01, p. 35]

Se puede separar un **XSD**: el WSDL es el nivel **macro** (¿a qué URL mando y qué funciones puedo llamar?), el XSD el **micro** (¿qué campos lleva cada XML y de qué tipo?), con tipos complejos reutilizables y los elementos de request/response. [API-T01, p. 29] [API-T01, p. 30] [API-T01, p. 31]

### Código

Como en gRPC, hay compiladores que generan clases de servicio y stubs desde el XML (o el XML desde el código). En Java: Spring WS, CXF, Axis, JAX-WS. [API-T01, p. 36] [API-T01, p. 37] En Spring WS el endpoint se marca con `@PayloadRoot`, `@RequestPayload` y `@ResponsePayload`, traduce del dominio a las clases XML y convierte excepciones del dominio en *SOAP faults*. [API-T01, p. 38] [API-T01, p. 39]

### Balance

Fue por mucho tiempo el sistema de web services más popular por su extensibilidad y soporte multilenguaje. Contras: el XML es **verboso** y definir servicios es **complejo**, aun los simples. [API-T01, p. 40] Resultado, una dicotomía: **REST** para servicios simples, web y B2C; **SOAP** para los complejos con más necesidades de seguridad, como finanzas y B2B. [API-T01, p. 41]

## 4. REST

Según la tesis de Roy Fielding, **REST** (*representational state transfer*) es un **estilo arquitectónico** para sistemas distribuidos de hipermedia: un conjunto de principios. Como Fielding trabajó en HTTP y los principios están muy atados a ese protocolo, el término se amplió. [API-T01, p. 43]

Hoy, informalmente: **una interfaz remota de servicios basada en recursos sobre HTTP**, que obtiene y modifica datos en formatos como JSON, XML o binario. **La diferencia central con RPC: se modela con recursos (sustantivos) en lugar de verbos (acciones).** [API-T01, p. 44]

| RPC (gRPC, SOAP) | REST |
|---|---|
| `createAuthor(name)` | `POST /authors` |
| `getAuthor(id)` | `GET /authors/{id}` |
| `listPostsByAuthor(id)` | `GET /authors/{id}/posts` |

### Los seis principios (pregunta de final: "tres características de REST")

[FN-X01] [FN-X03] [FN-X04]

1. **Cliente-servidor:** separa responsabilidades; como la dependencia es a través del mensaje, cambiar un lado no debería afectar al otro. [API-T01, p. 45]
2. **Sin estado (*stateless*):** el estado o contexto de la petición lo mantiene el **cliente**; el servidor recibe todo en cada pedido. Por eso **distintas instancias del servicio pueden atender llamadas sucesivas del mismo cliente**: clave para escalar. [API-T01, p. 46]
3. **Cacheable:** todos los recursos deben poder cachearse mientras tenga sentido, lo que optimiza la comunicación. [API-T01, p. 47]
4. **Sistema en capas:** el cliente sólo conoce la capa con la que habla (puede haber proxies, balanceadores o caches en el medio sin que lo note). [API-T01, p. 48]
5. **Código a demanda:** opcional y en desuso; ejecutar código en el cliente con scripts o applets. [API-T01, p. 49]
6. **Interfaz uniforme:** [API-T01, p. 50]
   - recursos **identificados unívocamente**, independientemente de la representación pedida;
   - **manipulación mediante representaciones**: lo que recibe el cliente alcanza para modificar o borrar el recurso;
   - **mensajes autodescriptivos**: cada mensaje tiene todo lo necesario para ejecutarse;
   - **hipermedia como motor del estado de la aplicación** (HATEOAS): desde un pedido inicial el cliente puede descubrir el resto.

Para el examen alcanza con tres bien explicados; los más seguros son **cliente-servidor, stateless y cacheable**, que además son los que la cátedra vincula con la escalabilidad. [API-T01, p. 61]

### Recursos y URIs

Tres tipos de recurso: [API-T01, p. 52]

- **colección:** conjunto de elementos similares, nombrado con un sustantivo en plural (`/movies/`);
- **singleton o documento:** una instancia, con su identificador (`/movies/{id}`);
- **subcolección:** elementos subordinados a otro (`/movies/{id}/actors`).

Las URIs se arman jerárquicamente desde la del servicio, con contexto y versión opcionales (`http://remote-service/context/v1`). [API-T01, p. 53] HTTP completa el pedido con: **status codes** para los resultados, **content types** para pedir o indicar la representación y **query params** para búsqueda y paginación. [API-T01, p. 54] En el ejemplo: `POST /authors` responde `201 Created` con `Location` (o `400`); `GET /authors/{id}` responde `404` si no existe. [API-T01, p. 55] El mismo recurso se pide en JSON, HAL+JSON o XML cambiando el header `Accept`. [API-T01, p. 56]

### HATEOAS

Cada respuesta incluye **links** a sí misma y a los recursos dependientes, para que el cliente navegue el servicio desde el primer request: [API-T01, p. 57]

```json
{
  "id": 1,
  "name": "Julio Cortázar",
  "_links": {
    "self":  { "href": "http://localhost:8081/authors/1" },
    "posts": { "href": "http://localhost:8081/authors/1/posts" }
  }
}
```

En Spring, el modelo extiende `RepresentationModel` y el `@RestController` arma los links con `linkTo(methodOn(...))`. [API-T01, p. 59] [API-T01, p. 60]

### Balance

**Ventajas:** enorme soporte y conocimiento; **escalable** (stateless, cliente-servidor, cacheable); **flexible** (cliente-servidor y representaciones); **independiente de la tecnología** (HTTP). [API-T01, p. 61]

**Desventajas:** [API-T01, p. 62]

1. sin un estándar, cuesta modelar lo que no se describe bien como sustantivos u operaciones CRUD;
2. cuando distintos clientes necesitan **distintas facetas** de un recurso, se termina con **varios endpoints** o con **uno que devuelve demasiado**.

La segunda desventaja es exactamente lo que resuelve GraphQL *(inferencia)*.

## 5. GraphQL

**GraphQL** es un **lenguaje de consulta y manipulación de datos para APIs**, y un **entorno de ejecución** para resolver esas consultas. [API-T02, p. 4] Define APIs web: [API-T02, p. 5]

- con **esquema tipado**;
- **agnósticas del transporte y de la fuente de datos**;
- **explorables** y descubribles;
- con tres operaciones: **query** (búsqueda), **mutation** (modificación) y **subscription**;
- donde **el cliente selecciona qué quiere recibir**.

Pese al nombre, **no es un lenguaje para recorrer grafos**. [API-T02, p. 5]

Ventajas frente a REST: **menos llamadas** para obtener los mismos datos, **sólo los datos necesarios** y datos que pueden venir de **múltiples fuentes**. [API-T02, p. 6]

### Esquema

Fuertemente tipado, con un estilo parecido a RPC. Se publica en **una sola URL** y todas las operaciones se ejecutan contra ese endpoint con un `POST`, variando el body. [API-T02, p. 7]

```graphql
type Author {
  id: ID!
  name: String!
  posts: [Post]!
}
type Post {
  id: ID!
  title: String!
  text: String!
  category: String
  author: Author!
}
type Query {
  recentPosts(count: Int, offset: Int): [Post]!
}
type Mutation {
  createPost(authorId: String!, category: String, text: String!, title: String!): Post!
}
```

- Tipos escalares: `String`, `Int`, `Float`, `Boolean`, `ID`. **`!`** = obligatorio (*non null*); **`[ ]`** = lista. [API-T02, p. 8]
- `Query` es **obligatorio**; `Mutation` y `Subscription` son opcionales. Tienen **métodos** en lugar de campos y se pueden agrupar en un bloque `schema`. [API-T02, p. 9] [API-T02, p. 10]

### Hacer una consulta

```graphql
query myRecentPosts($count: Int, $offset: Int) {
  recentPosts(count: $count, offset: $offset) {
    id
    title
    author { id name }      # el cliente elige qué campos, incluso anidados
  }
}
# variables, en un objeto JSON aparte: { "count": 2, "offset": 2 }
```

[API-T02, p. 11] Una mutación se escribe igual, con `mutation` y los argumentos de creación. [API-T02, p. 24] [API-T02, p. 25]

### Resolvers

Los **resolvers** son las funciones que responden: hay de **query**, de **mutation**, de **subscription** y de **campo**. Esa granularidad (un resolver por campo de un tipo) es lo que permite **componer una respuesta con datos de distintas fuentes**. [API-T02, p. 13] [API-T02, p. 18] En Spring for GraphQL, métodos de un `@Controller`:

| Anotación | Resuelve |
|---|---|
| `@QueryMapping` (con `@Argument`) | Una query. [API-T02, p. 15] |
| `@MutationMapping` | Una mutación. [API-T02, p. 26] |
| `@SchemaMapping(typeName = "Post", field = "author")` | El campo `author` de cada `Post`. [API-T02, p. 17] |
| `@BatchMapping` | Ese mismo campo, en lote. [API-T02, p. 22] |

### El problema N+1 y el batch loader (pregunta muy repetida)

[FN-X01] [FN-X02, p. 19] [FN-X03] [FN-X05]

**El problema:** pido `recentPosts` (1 consulta) y para cada uno de los N posts el field resolver de `author` hace **otra consulta**: N+1 consultas en total, costo **lineal** en la cantidad de elementos. [API-T02, p. 20]

**La solución, el *batch loader*:** al registrarlo en un campo, GraphQL **acumula** los pedidos a ese campo (generalmente por id) y, **en vez de hacer N llamados con 1 elemento, hace 1 llamado con los N elementos** en un arreglo. Así la implementación puede resolverlos juntos de forma eficiente (por ejemplo, un único `SELECT ... WHERE id IN (...)`). [API-T02, p. 21]

```java
@BatchMapping
public Mono<Map<Post, Author>> author(List<Post> posts) {
    // una sola búsqueda de todos los autores de esos posts
    Map<Post, Author> authors = ...;
    return Mono.just(authors);
}
```

Recibe la **lista de padres** y devuelve un **`Mono<Map<Padre, Hijo>>`**. [API-T02, p. 22]

### En la práctica

El proyecto `graphql-intro` (Spring Boot, GraphiQL en `/graphiql`) trae el esquema, DAOs en memoria y controladores vacíos para los ejercicios: query, field resolver, batch loading y mutación. [API-C01] [API-T02, p. 12] [API-T02, p. 16] [API-T02, p. 19] [API-T02, p. 23] [API-T02, p. 27]

## 6. APIs de eventos

En las APIs *event first* o *event driven*, **la comunicación con el cliente se inicia en el momento en que ocurre el evento**, no cuando el cliente pregunta. [API-T02, p. 29] Es el estilo "basado en eventos" del [apunte 4](04-grpc-fundamentos.md#dos-estilos-de-comunicación). [GR-T01, p. 11]

| Mecanismo | Cómo funciona | Usos |
|---|---|---|
| **Webhook** | Un *callback* HTTP automático: cuando pasa algo en el sistema origen, este hace un request a **la URL que configuró el cliente**. | Alertas de pago, notificaciones de Git, CI/CD. [API-T02, p. 30] |
| **WebSocket** | El cliente abre una conexión **"permanente"** y por ella hay comunicación ***full duplex***. | Chat, juegos online, herramientas colaborativas tipo Figma; una implementación de las *subscriptions* de GraphQL. [API-T02, p. 31] |
| **Server-Sent Events (SSE)** | El cliente abre una conexión permanente y el servidor le manda actualizaciones; **unidireccional** (servidor → cliente), liviano, se reconecta solo. | Tableros en vivo, cotizaciones, feeds. [API-T02, p. 32] |
| **Pub/sub con broker** | Un productor escribe en una cola de un **broker** y se despreocupa; el mensaje queda guardado hasta que un consumidor lo procesa. **Desacopla** totalmente: si un servicio se cae, los datos no se pierden. | Kafka, RabbitMQ ([apunte 12](12-procesamiento-distribuido-y-streaming.md#6-kafka)). [API-T02, p. 33] |

> **Cómo responder "¿qué significa que una API sea basada en eventos? Dé un ejemplo."** La comunicación la dispara el **evento** en el servidor, no un pedido del cliente: el cliente se suscribe o registra una vez y después recibe los eventos cuando ocurren. Nombrá **al menos un mecanismo concreto** con su ejemplo (un webhook de pagos, SSE para cotizaciones, Kafka entre microservicios). Una respuesta de alumno sin ningún mecanismo concreto queda incompleta. [API-T02, p. 29] [API-T02, p. 30] [FN-X05]

## 7. Resumen comparativo

| Estilo | Contrato | Transporte (ejemplo) | Modela | Fuerte en |
|---|---|---|---|---|
| Tira de bytes | Documentación | TCP crudo | Opcodes | Legacy, mínimo overhead |
| SOAP | WSDL + XSD | SOAP sobre HTTP | Operaciones | Servicios complejos, seguridad, B2B |
| REST | Convención de URIs y status | HTTP | Recursos | Web, B2C, escalabilidad |
| GraphQL | Esquema tipado | HTTP + WebSocket | Queries, mutaciones, subscriptions | Clientes con necesidades distintas |
| gRPC | `.proto` | HTTP/2 | Métodos RPC | Servicios internos, streaming, performance |
| Eventos | Varía | HTTP, WebSocket, broker | Eventos | Notificar cuando algo pasa |

[API-T01, p. 9] [API-T01, p. 41] [API-T02, p. 34] [GR-T01, p. 32]

Cierre de la cátedra: hay muchas maneras de definir APIs; las dos grandes corrientes son **request/response** y **eventos**; y muchos elementos vistos con gRPC sirven para entender cómo se construyen las demás. [API-T02, p. 34]

## 8. Autoevaluación

<details><summary>1. ¿Qué tres características tiene SOAP?</summary>

Extensibilidad (servicios complejos, seguridad, ruteo), neutralidad (TCP con HTTP, SMTP o JMS) e independencia (cualquier lenguaje y paradigma, por ser XML). [API-T01, p. 20]
</details>

<details><summary>2. ¿Qué diferencia hay entre <code>portType</code> y <code>binding</code> en un WSDL?</summary>

`portType` es la interfaz abstracta: operaciones y mensajes. `binding` dice cómo viajan: transporte y estilo de serialización. [API-T01, p. 33] [API-T01, p. 34]
</details>

<details><summary>3. ¿Por qué "stateless" ayuda a escalar REST?</summary>

Como el cliente manda todo el contexto en cada pedido, cualquier instancia del servicio puede atender cualquier llamada del mismo cliente: se agregan instancias detrás de un balanceador sin compartir sesión. [API-T01, p. 46] [API-T01, p. 61]
</details>

<details><summary>4. Diseñá las URIs para los comentarios de un post de un autor.</summary>

`/authors/{id}/posts` (subcolección), `/authors/{id}/posts/{postId}` (singleton) y `/authors/{id}/posts/{postId}/comments` (subcolección). Más corto, si el post tiene identidad propia: `/posts/{postId}/comments`. [API-T01, p. 52] [API-T01, p. 53]
</details>

<details><summary>5. ¿Qué problema de REST resuelve GraphQL?</summary>

Que clientes distintos necesiten facetas distintas de un recurso: en GraphQL cada cliente pide exactamente los campos que quiere, en un solo llamado, contra un único endpoint. [API-T01, p. 62] [API-T02, p. 6]
</details>

<details><summary>6. Explicá el batch loader.</summary>

Mitiga el problema N+1: en lugar de llamar al resolver de un campo una vez por elemento, GraphQL acumula los pedidos y hace un único llamado con los N ids, para que se resuelvan juntos. [API-T02, p. 20] [API-T02, p. 21]
</details>

<details><summary>7. ¿Webhook o SSE para mostrar la cotización del dólar en una página?</summary>

SSE: el navegador abre una conexión y el servidor le empuja actualizaciones, en un solo sentido. Un webhook necesita que el cliente exponga una URL donde recibir el callback, algo propio de un servidor. [API-T02, p. 30] [API-T02, p. 32]
</details>

## Para practicar

- `graphql-intro`, ejercicios 2 a 5 resueltos: [`practica/05-graphql/`](../../practica/05-graphql/).
- Resumen compacto: [APIs alternativas](../temas/apis-alternativas.md).
