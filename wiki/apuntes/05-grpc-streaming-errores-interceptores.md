# Apunte 5: gRPC, *streaming*, errores e interceptores

> **Para qué sirve este apunte.** Completa gRPC: los cuatro patrones de comunicación, cómo se implementa cada uno con `StreamObserver`, cómo se informan los errores y para qué sirven los interceptores. Es lo que más se usó en el TPE1.
>
> Requisito: [apunte 4](04-grpc-fundamentos.md). Fuente: [GR-T03].

## 1. Los cuatro tipos de método

gRPC clasifica los métodos según **cuántos elementos** manda el request y cuántos devuelve la respuesta. [GR-T03, p. 3]

| Patrón | Cliente envía | Servidor responde | Ejemplo de la cátedra |
|---|---|---|---|
| **Unario** | 1 | 1 | `GetDestinations(Empty) returns (Destinations)` |
| **Server streaming** | 1 | varios | `GetTrainsForDestination(StringValue) returns (stream Train)` |
| **Client streaming** | varios | 1 | `PurchaseTicket(stream Ticket) returns (Reservation)` |
| **Bidireccional** | varios | varios | `GetTicketsForReservations(stream Reservation) returns (stream Ticket)` |

[GR-T03, p. 5] [GR-T03, p. 7]

La palabra reservada **`stream`** se pone delante del elemento que se envía más de una vez. [GR-T03, p. 7]

### `stream` frente a `repeated` (pregunta de final)

Las dos permiten enviar más de un elemento, se pueden intercambiar, pero no son lo mismo: [GR-T03, p. 8]

- **`repeated`** modifica un **campo dentro de un mensaje**: la lista viaja completa en un único mensaje.
- **`stream`** modifica un **mensaje** de entrada o salida del método: los elementos viajan como mensajes separados, a lo largo del tiempo.

Criterio: `repeated` para listas que se obtienen **inmediatamente**; `stream` cuando **se tarda** en obtener los elementos y conviene enviarlos a medida que están. [GR-T03, p. 8]

### Por qué se puede

El *streaming* se apoya en HTTP/2: una conexión de larga duración, con pedidos y respuestas multiplexados. Cliente y servidor quedan conectados y los valores se envían a medida que se calculan. [GR-T03, p. 9]

## 2. El protagonista: `StreamObserver`

Todo el *streaming* gira alrededor de esta interfaz: [GR-T01, p. 53]

```java
public interface StreamObserver<V> {
    void onNext(V value);        // "acá va un elemento"
    void onError(Throwable t);   // "terminó con error"
    void onCompleted();          // "terminé bien, no hay más"
}
```

La clave para no perderse: **cada lado que envía varios elementos usa un `StreamObserver` para enviarlos, y cada lado que recibe varios elementos implementa un `StreamObserver` para recibirlos.** Llamar `onNext` sobre un observer que te dieron es *enviar*; implementar `onNext` es *reaccionar a lo recibido*.

## 3. Server streaming

El cliente manda uno; el servidor devuelve varios.

**Servant:** igual que el unario, pero llama **varias veces** a `onNext` y al final a `onCompleted`. [GR-T03, p. 11] [GR-T03, p. 12]

```java
@Override
public void getTrainsForDestination(StringValue request, StreamObserver<Train> responseObserver) {
    repository.getAvailability(request.getValue())
              .forEach(t -> responseObserver.onNext(toProto(t)));
    responseObserver.onCompleted();
}
```

**Cliente:** con `BlockingStub` recibe un **iterador**; `hasNext()` se bloquea hasta que llega la próxima respuesta (o el fin). También puede usar el `Stub` asincrónico con un `StreamObserver`. [GR-T03, p. 13]

```java
Iterator<Train> trenes = blockingStub.getTrainsForDestination(StringValue.of("Mar del Plata"));
while (trenes.hasNext()) {
    IO.println(trenes.next());
}
```

## 4. Client streaming

El cliente manda varios; el servidor responde uno.

**Servant:** el método **devuelve** un `StreamObserver` del request, que el framework irá alimentando con lo que mande el cliente. Recibe el observer de respuesta para contestar al final. [GR-T03, p. 16] [GR-T03, p. 17]

```java
@Override
public StreamObserver<Ticket> purchaseTicket(StreamObserver<Reservation> responseObserver) {
    return new StreamObserver<>() {
        private final List<Ticket> tickets = new ArrayList<>();

        @Override public void onNext(Ticket t) { tickets.add(t); }          // llega un ticket
        @Override public void onError(Throwable t) { /* el cliente falló */ }
        @Override public void onCompleted() {                              // el cliente terminó
            String id = repository.addReservation(tickets);
            responseObserver.onNext(Reservation.newBuilder()
                    .setId(id).setTicketCount(tickets.size()).build());
            responseObserver.onCompleted();
        }
    };
}
```

**Cliente:** implementa el observer de respuesta, llama al método y **recibe** el observer de request, que usa para enviar: [GR-T03, p. 18]

```java
var respuesta = new CompletableFuture<Reservation>();
StreamObserver<Reservation> responseObserver = new StreamObserver<>() {
    @Override public void onNext(Reservation r) { respuesta.complete(r); }
    @Override public void onError(Throwable t) { respuesta.completeExceptionally(t); }
    @Override public void onCompleted() { }
};

StreamObserver<Ticket> requestObserver = stub.purchaseTicket(responseObserver);
for (String nombre : List.of("John", "Paul", "Ringo")) {
    requestObserver.onNext(nuevoTicket(nombre));
}
requestObserver.onCompleted();          // "no mando más"
Reservation reserva = respuesta.get();  // espero la única respuesta
```

**Sólo se puede usar el `Stub` asincrónico**: un stub bloqueante no tiene forma de ir enviando elementos. [GR-T03, p. 18]

## 5. Bidireccional

Los dos mandan varios. [GR-T03, p. 21]

**Servant:** el código tiene la forma del client streaming, con una diferencia: **puede responder en cada `onNext`**, sin esperar a que el cliente termine. [GR-T03, p. 22]

```java
@Override
public StreamObserver<Reservation> getTicketsForReservations(StreamObserver<Ticket> responseObserver) {
    return new StreamObserver<>() {
        @Override public void onNext(Reservation r) {
            var tickets = repository.getReservation(r.getId());
            if (tickets.isEmpty()) { responseObserver.onError(/* status NOT_FOUND */); return; }
            tickets.get().forEach(responseObserver::onNext);   // responde ya
        }
        @Override public void onError(Throwable t) { }
        @Override public void onCompleted() { responseObserver.onCompleted(); }
    };
}
```

**Cliente:** un observer para las respuestas (acumula y, en `onCompleted`, baja un `CountDownLatch`) y el observer de requests para enviar; al final cierra su lado y espera el latch. Sólo con el `Stub`. [GR-T03, p. 23] [GR-T03, p. 24]

```java
var fin = new CountDownLatch(1);
StreamObserver<Reservation> req = stub.getTicketsForReservations(new StreamObserver<>() {
    @Override public void onNext(Ticket t) { tickets.add(t); }
    @Override public void onError(Throwable t) { fin.countDown(); }
    @Override public void onCompleted() { fin.countDown(); }
});
ids.forEach(id -> req.onNext(Reservation.newBuilder().setId(id).build()));
req.onCompleted();
fin.await();
```

> **Cuidado con la concurrencia.** Los callbacks del observer corren en threads del framework, no en el `main`. Si el cliente acumula en una lista y la lee desde el `main`, necesita la sincronización que da el `await` del latch o el `get` del futuro (*happens-before*, [apunte 2](02-thread-safety.md#3-happens-before)) *(inferencia)*.

### Qué stub sirve para cada patrón

| Patrón | `BlockingStub` | `Stub` (async) |
|---|---|---|
| Unario | sí | sí |
| Server streaming | sí, como iterador | sí |
| Client streaming | no | sí |
| Bidireccional | no | sí |

[GR-T03, p. 13] [GR-T03, p. 18] [GR-T03, p. 24]

## 6. Errores

Todo mensaje gRPC puede devolver un **valor** o un **error**. Los errores se representan con mensajes de **Status**, en dos modelos: [GR-T03, p. 27]

- **`io.grpc.Status`**: el básico del framework, con **16 códigos** posibles (`NOT_FOUND`, `ALREADY_EXISTS`, `INVALID_ARGUMENT`, `UNKNOWN`, `DEADLINE_EXCEEDED`, `UNAVAILABLE`…).
- **`com.google.rpc.Status`**: un modelo más rico que permite adjuntar detalles.

### Cómo se envía un error

Con `responseObserver.onError(...)`: [GR-T03, p. 28]

```java
responseObserver.onError(Status.ALREADY_EXISTS
        .withDescription("User already exists")
        .asRuntimeException());
// en el cliente: io.grpc.StatusRuntimeException: ALREADY_EXISTS: User already exists
```

**Si en cambio el servant lanza una excepción** sin manejar, al cliente sólo le llega una `StatusRuntimeException` con código **`UNKNOWN`**, sin el mensaje original. [GR-T03, p. 28]

### Detalles estructurados

Con `com.google.rpc.Status` se agregan objetos definidos en `error_details.proto` (por ejemplo `ErrorInfo` con *reason* y *domain*) empaquetados con `Any.pack`, y se envían con `StatusProto.toStatusRuntimeException(status)`. El cliente los recupera con `StatusProto.fromThrowable(ex)` y `detail.unpack(ErrorInfo.class)`. [GR-T03, p. 29] [GR-T03, p. 30]

### Errores en streams

**`onError` corta toda la comunicación** entre cliente y servidor. Si un elemento puede fallar pero el stream debe seguir, la recomendación es **modelar el error como parte de la respuesta** (por ejemplo, un campo de resultado en el mensaje). [GR-T03, p. 31]

## 7. Interceptores

Son elementos **opcionales**, en el cliente o en el servidor, que interceptan **cada llamada** para agregar funcionalidad **transversal** (*cross*) a todas. [GR-T03, p. 33] Usos: métricas, logs, autenticación, autorización, control de errores, headers o metadata de contexto. **Se pueden encadenar**: uno por responsabilidad. [GR-T03, p. 34]

| | Cliente | Servidor |
|---|---|---|
| Interfaz | `ClientInterceptor` | `ServerInterceptor` |
| Método | `interceptCall(method, callOptions, channel)` | `interceptCall(call, headers, next)` |
| Antes de la llamada | código antes de `channel.newCall(...)` | código antes de `next.startCall(...)`, o sea antes de llegar al servant |
| Para ver la respuesta | envolver con `SimpleForwardingClientCall` y su *listener* (`onMessage`) | envolver con `SimpleForwardingServerCall` (`sendMessage`) |
| Registro en Spring | bean con `@GlobalClientInterceptor` y `@Order` | bean con `@GlobalServerInterceptor` y `@Order` |

[GR-T03, p. 35] [GR-T03, p. 36] [GR-T03, p. 37] [GR-T03, p. 38] [GR-T03, p. 39] [GR-T03, p. 40]

(El texto de la p. 40 dice `@GlobalClientInterceptor` pero el código usa `@GlobalServerInterceptor`, que es el correcto: ver [Dudas y conflictos](../dudas-y-conflictos.md).)

### Mapeo global de excepciones

En Spring gRPC, implementar **`GrpcExceptionHandler`** crea un interceptor de servidor que captura todas las excepciones y las traduce a un status. [GR-T03, p. 41] El ejemplo mapea `IllegalArgumentException` → `INVALID_ARGUMENT`; si la excepción no está en el mapa, devuelve `null` y no la maneja. [GR-T03, p. 42] Resultado: el cliente recibe `INVALID_ARGUMENT: Invalid destination: Buenos Aires` en lugar de `UNKNOWN`. [GR-T03, p. 43]

Igual, **`onError` sigue siendo indispensable** cuando hay que terminar un stream desde dentro de un `StreamObserver`. [GR-T03, p. 43]

## 8. Autoevaluación

<details><summary>1. Un servicio devuelve los 20 vuelos del día, que ya están en memoria. ¿<code>stream</code> o <code>repeated</code>?</summary>

`repeated`: la lista está disponible de inmediato y viaja en un solo mensaje. `stream` conviene si los elementos se van obteniendo con demora. [GR-T03, p. 8]
</details>

<details><summary>2. En client streaming, ¿por qué el método del servant devuelve un <code>StreamObserver</code>?</summary>

Porque el servidor tiene que reaccionar a cada elemento que manda el cliente: el framework llama al `onNext` de ese observer por cada request y a `onCompleted` cuando el cliente cierra. [GR-T03, p. 17]
</details>

<details><summary>3. ¿Qué diferencia de comportamiento hay entre client streaming y bidireccional en el servant?</summary>

En client streaming responde una sola vez, en `onCompleted`. En bidireccional puede responder en cada `onNext`, sin esperar el cierre del cliente. [GR-T03, p. 22]
</details>

<details><summary>4. El servant lanza <code>NoSuchElementException("no existe")</code>. ¿Qué ve el cliente?</summary>

Una `StatusRuntimeException` con código `UNKNOWN`, sin el mensaje. Para evitarlo: `onError` con un status apropiado, o un `GrpcExceptionHandler` que mapee la excepción. [GR-T03, p. 28] [GR-T03, p. 43]
</details>

<details><summary>5. Un stream de notificaciones tiene que seguir aunque una falle. ¿Uso <code>onError</code>?</summary>

No: `onError` cierra el stream. Hay que incluir el error como dato dentro del mensaje de respuesta. [GR-T03, p. 31]
</details>

<details><summary>6. ¿Para qué pondría un interceptor de servidor en lugar de código en cada servant?</summary>

Para lógica transversal a todas las llamadas (logs, métricas, autenticación, mapeo de errores): se escribe una vez, se encadena con otros y no ensucia la lógica de negocio. [GR-T03, p. 33] [GR-T03, p. 34]
</details>

## Para practicar

- Repositorio `tickets` de la cátedra con un ejercicio por patrón. [GR-T03, p. 6] [GR-R01]
- TP gRPC III: biblioteca concurrente y recitales con notificaciones por server streaming e interceptor de errores. [GR-P02, p. 1] [GR-P02, p. 3]
- El TPE1 (gestión de equipajes) aplicó todo esto: [Gestión de equipajes](../temas/tpe1-gestion-de-equipajes.md).
- Resumen compacto: [gRPC: streaming, errores e interceptores](../temas/grpc-streaming-y-errores.md).
