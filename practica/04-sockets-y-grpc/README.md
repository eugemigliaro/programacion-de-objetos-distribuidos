# Unidades de gRPC: sockets, Greeter y User

Resoluciones propias sobre los templates `sockets`, `greeter` y `user` de la cátedra. [GR-R01] Origen: `POD-ITBA/Ejs/{sockets-main,greeter-starter,user-starter}`, commit `8158637`. Usan JDK 25 y Spring gRPC 1.0.2, según sus README.

## `sockets/`

Ejercicio 1: levantar `GenericSocketServer` y correr `sendMessageTest`. [GR-T01, p. 18] El servidor cuenta las visitas cuando recibe `"1"`, responde siempre el conteo y corta con `"."`.

## `greeter/`

| Ejercicio | Consigna | Estado |
|---|---|---|
| 2 | Clonar, analizar `greeter.proto` y compilar. [GR-T01, p. 39] | — |
| 3 | Cliente con `BlockingStub` sobre el channel `cloud`, con la URL del Campus en `application.yml`. [GR-T01, p. 49] | La URL quedó en `client/src/main/resources/application.yml`; el stub `cloud` quedó comentado en `Client.java`. |
| 4 | Cambiar al channel `local` y hacer que `Servant` extienda `GreeterImplBase`. [GR-T01, p. 52] | Resuelto. |
| 5 | Sobrescribir `sayHello`. [GR-T01, p. 55] | `Servant` responde `"Hello " + name`. |
| 1 y 2 (gRPC II) | Correr con Maven Assembly y con Docker. [GR-T02, p. 9] [GR-T02, p. 13] | Se usan los scripts y el `compose.yml` del template. |

## `user/`

| Ejercicio | Consigna | Resolución |
|---|---|---|
| 3 | Implementar `DoLogin` y `GetRoles` con los datos en memoria. [GR-T02, p. 27] | `server/.../Servant.java`: responde `UNAUTHENTICATED` si el usuario o la clave no coinciden y `NOT_FOUND` si no hay roles. |
| 4 | Pedir los roles con un *future stub* y un callback. [GR-T02, p. 33] | `Client#getRolesWithCallback`, con `CountDownLatch` y un *single thread executor*. |
| 5 | Pedir los roles con un *async stub* y un `StreamObserver`. [GR-T02, p. 35] | `Client#getRolesWithObserver`, con `CountDownLatch`. |

## Archivos `.env`

Ambos proyectos traen un `.env` para Docker Compose que este repositorio no versiona (`.gitignore` ignora `.env`). Para correr `docker compose`, recrearlo en `greeter/` y en `user/` con:

```text
GRPC_PORT=50051
GRPC_SERVER_HOST=server
```

Los ejercicios de `tickets` (gRPC III, [GR-T03]) no estaban en el repositorio personal.
