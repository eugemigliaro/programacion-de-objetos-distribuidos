# Apunte 4: de los sockets a gRPC

> **Para qué sirve este apunte.** Es el salto de la programación concurrente (un proceso, varios threads) a la distribuida (varias máquinas). Al terminarlo tenés que poder explicar el modelo cliente/servidor, qué problema resuelve un middleware RPC, qué son *stub*, *skeleton* y *servant*, cómo funciona una llamada gRPC paso a paso, cómo se escribe un `.proto` y cuáles son los tipos de stub, los deadlines y el health check.
>
> Fuentes: [GR-T01] y [GR-T02]. Lo de *streaming*, errores e interceptores está en el [apunte 5](05-grpc-streaming-errores-interceptores.md).

## 1. ¿Por qué distribuir?

Multiproceso y concurrencia paralelizan **dentro de un sistema**, pero tienen un techo: no se pueden correr más procesos de los que permite el procesador, la cantidad de threads y la memoria son limitadas, y los procesos compiten por recursos (inodos, puertos). Cuando hacen falta más recursos, potencia o eficiencia, se pasa al **modelo distribuido**. [GR-T01, p. 3]

Un **sistema distribuido** es un sistema computacional cuyos componentes están en distintas computadoras, que se conectan y comunican **por mensajes de una red**, y que se presenta ante sus usuarios **como un único sistema coherente**. [GR-T01, p. 4] Su objetivo: dividir una tarea coordinando recursos para completarla más eficientemente que en una sola computadora. [GR-T01, p. 5] (El [apunte 6](06-sistemas-distribuidos-y-big-data.md) profundiza en sus características.)

## 2. Cliente/servidor y servicios

El modelo cliente/servidor es la **unidad atómica** de comunicación en un sistema distribuido: aunque haya miles de máquinas, cada comunicación es entre dos, una que ofrece un servicio y otra que lo requiere. [GR-T01, p. 7] [GR-T01, p. 8]

- **Servicio:** parte de un sistema que maneja recursos y presenta su funcionalidad a usuarios (personas o aplicaciones), **restringida a un conjunto de operaciones definidas en una API**. [GR-T01, p. 9]
- **Servidor:** proceso que ejecuta las operaciones de la API. **Cliente:** proceso que pide ejecutarlas. Son **roles** en un momento dado, no tipos de máquina: un servidor puede ser cliente de otro servicio. [GR-T01, p. 10]

### Dos estilos de comunicación

| Request/response | Basado en eventos |
|---|---|
| El cliente envía un pedido; el servidor lo procesa sincrónicamente y devuelve la respuesta. Es el más común. | Asincrónico: el cliente se **registra** para cierto tipo de eventos y, cuando ocurren, el servidor se los envía. |

La elección depende del servicio, del cliente y de la tecnología. [GR-T01, p. 11]

### La interfaz

La interfaz es **el elemento más importante** de un servicio: le dice al cliente cómo invocar cada operación, indicando modos de llamado, nombres, parámetros, valores de respuesta y errores. [GR-T01, p. 12] [GR-T01, p. 13] Una interfaz remota se puede definir con herramientas del lenguaje (interfaces remotas de Java RMI), con un **IDL** (lenguaje de definición de interfaces, como protobuf en gRPC) o con documentación (APIs REST). [GR-T01, p. 14]

## 3. IPC con sockets y sus problemas

A nivel sistema operativo, dos nodos se comunican con **sockets** sobre TCP/IP o UDP/IP: el servicio está en un nodo identificado por IP y escucha en un puerto; por el socket viajan los mensajes de request y reply en binario. [GR-T01, p. 16] [GR-T01, p. 17]

El ejemplo de la cátedra es un servidor que acepta un cliente, lee líneas, incrementa un contador si recibe `"1"` y corta con `"."`. [GR-T01, p. 19] [GR-T01, p. 20] [GR-T01, p. 21] Los problemas: [GR-T01, p. 22]

- atiende **un solo cliente**;
- agregar operaciones o reusar el `VisitCounter` obliga a cambiar el protocolo;
- hay que definir y mantener un **protocolo propio**: serialización y parsing, múltiples conexiones, concurrencia, errores. Se vuelve confuso y propenso a errores.

La idea de un servicio es que el desarrollo sea **lo más transparente posible**. Para enfocarse en la lógica de negocio se sube un nivel de abstracción: un **middleware**. [GR-T01, p. 22]

## 4. Middleware y RPC

El **middleware** es una capa entre la aplicación y la comunicación, que abstrae a la aplicación de todo lo necesario para comunicarse por red. Suele venir en frameworks estandarizados. [GR-T01, p. 23]

```
Aplicaciones y servicios
Middleware            ← RPC vive acá
Sistema operativo  ┐
Computadoras y red ┘  plataforma
```

**RPC (Remote Procedure Call)** es un protocolo para ejecutar funciones remotas **sin preocuparse por la comunicación**. [GR-T01, p. 25] Define un middleware que: [GR-T01, p. 26]

- en el **cliente**, establece la comunicación y traduce la llamada al método y sus parámetros a una invocación por red;
- en el **servidor**, recibe la invocación, llama al método correspondiente y transforma la respuesta en un mensaje de vuelta;
- se ocupa de todo lo relativo a comunicación y errores.

La intención: que una llamada remota **no se diferencie de una local**. El middleware funciona como un **proxy** del servicio remoto. [GR-T01, p. 26] [GR-T01, p. 27]

### Stub, skeleton y servant (pregunta clásica de final)

| Pieza | Dónde vive | Qué hace |
|---|---|---|
| **Stub** | Cliente | Proxy del objeto remoto. Implementa los mismos métodos que la interfaz remota; recibe la invocación, envía por la red el método y los parámetros, espera el resultado y se lo entrega al cliente. [GR-T01, p. 28] |
| **Skeleton** | Servidor | Recibe el pedido, lo interpreta, obtiene los parámetros y llama al objeto remoto; transmite la respuesta. Aísla al objeto remoto de la comunicación. [GR-T01, p. 29] |
| **Servant** | Servidor | La implementación **real** de la lógica del servicio. El skeleton le hace una llamada **local**. [GR-T01, p. 37] |

Una forma de recordarlo: el código cliente le habla al **stub** como si fuera el servicio; el **skeleton** le habla al **servant** como si fuera el cliente. Ninguno de los dos extremos "ve" la red.

### Serializar y marshalizar

- **Serializar:** convertir el estado de un objeto en un *stream* de bytes del que después se puede obtener una copia. **Deserializar** es la inversa.
- **Marshalizar:** codifica además la **definición** del objeto (o cómo construirlo, o al menos cómo encontrar esa definición). ***Unmarshalling*** es la inversa, que también recupera la definición.

En algunos lenguajes se usan como sinónimos. [GR-T01, p. 35]

## 5. gRPC

gRPC (2016) es un sistema RPC *open source* creado por Google que apunta a ser multilenguaje, multiplataforma, de alto rendimiento y de uso general. [GR-T01, p. 31] Se basa en: [GR-T01, p. 32]

- **Protocol Buffers** como IDL **y** como formato de serialización;
- **HTTP/2** como transporte;

y trae incorporados autenticación, *streaming* bidireccional, control de flujo, timeouts y cancelaciones.

### Protocol Buffers

Mecanismo de serialización **independiente de lenguaje y plataforma**, por eso sirve como IDL multilenguaje y como formato de lo que viaja. [GR-T01, p. 33] Como formato es: [GR-T01, p. 34]

- **tipado**, lo que permite validar y optimizar;
- **binario**: más rápido de leer y escribir para las máquinas que un formato textual;
- con **generadores** de código de serialización para la mayoría de los lenguajes.

### HTTP/2

Mantiene la semántica de HTTP, y agrega: **una única conexión "permanente"**, **streams multiplexados** (varios pedidos en paralelo por la misma conexión), *server push*, **compresión de headers** y **formato binario**. [GR-T01, p. 36] La conexión larga y multiplexada es lo que hace posible el *streaming*. [GR-T03, p. 9]

### Una llamada, paso a paso

[GR-T01, p. 37]

1. El cliente llama a un método del **stub**, que **serializa** los parámetros.
2. El stub arma un **POST de HTTP/2** con headers que indican el método remoto, entre otras cosas.
3. El mensaje viaja por la red.
4. El servidor lee los headers, ve qué método se pide e invoca al **skeleton** correspondiente.
5. El skeleton **deserializa** los parámetros y hace la llamada **local** al **servant**.
6. Con la respuesta del servant se hace el camino inverso.

## 6. El contrato: archivos `.proto`

```proto
syntax = "proto3";
option java_multiple_files = true;
option java_package = "ar.edu.itba.pod.grpc";

service Greeter {
  rpc SayHello (HelloRequest) returns (HelloReply);
}

message HelloRequest { string name = 1; }
message HelloReply   { string message = 1; }
```

- Primero, opciones generales (sintaxis, paquete Java). [GR-T01, p. 42]
- El servicio se declara con `service`; **cada método empieza con `rpc` y tiene exactamente un mensaje de entrada y uno de salida**. [GR-T01, p. 43]
- **El mensaje tiene que existir aunque esté vacío.** [GR-T01, p. 44]

### Reglas de los mensajes

```proto
message User {
  int32 id = 1;
  string user_name = 2;
  AccountStatus status = 4;
  repeated string preferences = 5;
}

enum AccountStatus {
  ACCOUNT_STATUS_UNSPECIFIED = 0;
  ACCOUNT_STATUS_ACTIVE = 1;
}
```

- Los tipos de campo pueden ser **escalares** (`double`, `float`, `int32`, `uint64`, `bool`, `string`…), **enums** u **otros mensajes** (composición). [GR-T02, p. 22]
- **Cada campo lleva un número único dentro del mensaje.** [GR-T02, p. 22] Es lo que viaja por la red en lugar del nombre *(conocimiento general)*.
- Cardinalidades: `optional` (distingue "seteado" de "no seteado"; si no está, devuelve el default y no se serializa), `repeated` (0 o más, con orden: una lista) y `map` (pares clave/valor). Se permiten tipos anidados. [GR-T02, p. 23]
- **Enums:** valores con el prefijo del enum y un valor `..._UNSPECIFIED = 0` obligatorio, que funciona como default. [GR-T02, p. 24]
- **Wrappers:** para no crear mensajes vacíos o de un solo escalar, se importan `google/protobuf/empty.proto` (`Empty`) y `google/protobuf/wrappers.proto` (`StringValue`, etc.): `rpc Ping(google.protobuf.Empty) returns (google.protobuf.StringValue);`. [GR-T02, p. 26]

El compilador genera, por cada servicio, una clase `<Servicio>Grpc` (por ejemplo `GreeterGrpc`) que **funciona como middleware**, con subclases para cliente y servidor, y una clase por cada mensaje. [GR-T01, p. 40]

## 7. Implementación con Spring gRPC

Spring gRPC (2025) simplifica servidores y clientes sobre gRPC Java: inyección de dependencias para servicios y stubs, *starters* de Spring Boot, autoconfiguración por propiedades y testing simplificado. [GR-T01, p. 38]

### Servidor

```java
@Service
public class Servant extends GreeterGrpc.GreeterImplBase {
    @Override
    public void sayHello(HelloRequest req, StreamObserver<HelloReply> responseObserver) {
        HelloReply reply = HelloReply.newBuilder()
                .setMessage("Hello " + req.getName())
                .build();
        responseObserver.onNext(reply);
        responseObserver.onCompleted();
    }
}
```

- El servant **hereda de `<Servicio>Grpc.<Servicio>ImplBase`** y lleva `@Service` para que el servidor lo reconozca. [GR-T01, p. 51]
- Cada método es `void` y recibe el request y un **`StreamObserver`** de respuesta. [GR-T01, p. 53] [GR-T01, p. 54]
- `StreamObserver` tiene tres métodos: `onNext(valor)` para enviar una respuesta, `onCompleted()` para terminar, `onError(t)` para informar un error. [GR-T01, p. 53]
- El puerto (por defecto 50051 en los ejemplos) se configura en `application.yml`. [GR-T01, p. 50]

### Cliente

```java
@Bean
GreeterGrpc.GreeterBlockingStub greeterStub(GrpcChannelFactory channels) {
    return GreeterGrpc.newBlockingStub(channels.createChannel("local"));
}

@Bean
CommandLineRunner run(GreeterGrpc.GreeterBlockingStub greeter) {
    return args -> {
        var request = HelloRequest.newBuilder().setName("Foo").build();
        log.info("Greeting: {}", greeter.sayHello(request).getMessage());
    };
}
```

El stub se crea a partir de un **channel** (dirección del servidor, TLS si hace falta) configurado en `application.yml`; `CommandLineRunner` ejecuta la lógica al arrancar. [GR-T01, p. 46] [GR-T01, p. 47] [GR-T01, p. 48] `@ImportGrpcClients` evita declarar el bean del stub y usa el channel por defecto. [GR-T01, p. 57] Para tests, Spring gRPC levanta un servidor *in-process* con `@AutoConfigureInProcessTransport`. [GR-T01, p. 56]

### Los cuatro tipos de stub

| Stub | Tipo de llamada |
|---|---|
| `<Servicio>BlockingStub` | Sincrónico: bloquea hasta la respuesta. |
| `<Servicio>BlockingV2Stub` | Sincrónico, con excepciones chequeadas. |
| `<Servicio>FutureStub` | Asincrónico: devuelve un `Future`. |
| `<Servicio>Stub` | Asincrónico con *observers* (callbacks). |

[GR-T01, p. 45] Las compilaciones de alumnos listan tres, sin el `BlockingV2Stub`. [FN-X02, p. 8]

### Llamadas asincrónicas

Sirven para no bloquear y liberar recursos mientras el servidor procesa. **El servidor no cambia: cambia el cliente.** [GR-T02, p. 29]

- **`FutureStub`** (`newFutureStub`): cada método devuelve un `ListenableFuture`, que extiende `Future` con `addListener`. Se puede usar como `Future` o registrar un callback con `Futures.addCallback(future, callback, executor)`; el `FutureCallback` tiene `onSuccess` y `onFailure`. [GR-T02, p. 30] [GR-T02, p. 31] [GR-T02, p. 32]
- **`Stub`** (`newStub`): cada método recibe, además del request, un `StreamObserver` que actúa de callback: `userServiceStub.doLogin(loginInformation, observer);`. [GR-T02, p. 34]

En los ejercicios se usa un `CountDownLatch` para que el `main` espere al callback antes de terminar. [GR-T02, p. 33] [GR-T02, p. 35] (Ver [apunte 2](02-thread-safety.md#coordinadores).)

## 8. Organización y operación

### Tres módulos: `api`, `client`, `server`

Para simular que cliente y servidor los mantienen equipos distintos, se separan en proyectos. Los dos necesitan el `.proto` y el código generado: para no copiarlo, se arma un tercer módulo **`api`** que ambos usan como dependencia. [GR-T02, p. 3] [GR-T02, p. 4]

### Empaquetado

`spring-boot:run` sirve para desarrollar; para distribuir, el plugin **Maven Assembly** genera con `./mvnw clean package` un `.tar.gz` por proyecto con clases, jars de dependencias y scripts `run-*.sh`. [GR-T02, p. 6] [GR-T02, p. 7] [GR-T02, p. 8] También se puede correr con Docker y Docker Compose (el cliente con un *profile* para que no arranque por defecto). [GR-T02, p. 11] [GR-T02, p. 12]

### Deadlines

- Por defecto gRPC **no define deadline**: un cliente podría esperar para siempre. [GR-T02, p. 15]
- El cliente fija uno con `stub.withDeadlineAfter(5, TimeUnit.SECONDS).sayHello(request)`; si vence, aborta y obtiene `DEADLINE_EXCEEDED` (como `StatusRuntimeException`). [GR-T02, p. 15]
- Del lado del servidor, gRPC cancela automáticamente la llamada al vencer el plazo, pero **eso no detiene el procesamiento interno**: si se lanzaron tareas, hay que verificar periódicamente `Context.current().isCancelled()` y cortar. [GR-T02, p. 16]

> La lámina del servidor dice que la cancelación produce `CANCELLED` "en el cliente", mientras que la del cliente muestra `DEADLINE_EXCEEDED`. Ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Health check

gRPC trae un servicio estándar de *health check* (con su `.proto` ya definido). En Spring gRPC alcanza con un bean `HealthStatusManager`; los estados son `SERVING`, `NOT_SERVING` y `UNKNOWN` (el default), y el servant puede cambiarlos. [GR-T02, p. 18] [GR-T02, p. 19] El cliente puede habilitar el chequeo automático por channel; si el servidor está `NOT_SERVING`, la llamada falla con `UNAVAILABLE`. [GR-T02, p. 20]

## 9. Cómo aparece en el final

- **Stub, skeleton y servant**: definirlos o decir la función del servant. Es de lo más repetido. [FN-X01] [FN-X02, p. 8] [FN-X02, p. 19]
- **Cómo funciona gRPC**: RPC, Protocol Buffers, HTTP/2 y el flujo de la llamada. [FN-X02, p. 8]
- **Diferencias entre tipos de stub.** [FN-X02, p. 8]
- **Serializar frente a marshalizar.** [GR-T01, p. 35]

Ver [Examen final](../temas/examen-final.md#grpc).

## 10. Autoevaluación

<details><summary>1. ¿Qué problemas de los sockets resuelve un middleware RPC?</summary>

Definir el protocolo, serializar y parsear, atender varias conexiones, la concurrencia y los errores. El middleware se encarga de la comunicación y la aplicación sólo implementa la lógica. [GR-T01, p. 22] [GR-T01, p. 26]
</details>

<details><summary>2. ¿Qué diferencia hay entre skeleton y servant?</summary>

El skeleton es middleware: recibe el pedido de red, deserializa y llama al servant. El servant es la implementación de la lógica, y su ejecución es local. [GR-T01, p. 29] [GR-T01, p. 37]
</details>

<details><summary>3. ¿Por qué Protocol Buffers sirve como IDL y como formato?</summary>

Como IDL, porque es independiente del lenguaje y desde un mismo contrato se genera código para cada lenguaje. Como formato, porque es tipado, binario y trae serializadores generados. [GR-T01, p. 33] [GR-T01, p. 34]
</details>

<details><summary>4. Tengo un método que no necesita parámetros. ¿Cómo lo declaro?</summary>

Con un mensaje de entrada igual: vacío, o mejor `google.protobuf.Empty`. Todo método tiene exactamente un mensaje de entrada y uno de salida. [GR-T01, p. 43] [GR-T01, p. 44] [GR-T02, p. 26]
</details>

<details><summary>5. ¿Por qué un enum de protobuf necesita un <code>..._UNSPECIFIED = 0</code>?</summary>

Porque el 0 es el valor por defecto: un campo no seteado se lee como 0, y conviene que eso signifique "no especificado" y no un valor válido del dominio. [GR-T02, p. 24]
</details>

<details><summary>6. ¿Qué hay que cambiar en el servidor para que un cliente use <code>FutureStub</code>?</summary>

Nada: las llamadas asincrónicas cambian sólo el cliente. [GR-T02, p. 29]
</details>

<details><summary>7. Venció el deadline del cliente. ¿Se detiene el trabajo que el servant había lanzado?</summary>

No por sí solo: gRPC cancela la llamada, pero el servant tiene que consultar `Context.current().isCancelled()` y cortar lo que lanzó. [GR-T02, p. 16]
</details>

## Para practicar

- TP gRPC Communication Patterns (contratos y servicio unario) y su solución oficial. [GR-P01, p. 1] [GR-S01, p. 1]
- Ejercicios de `sockets`, `greeter` y `user` resueltos: [`practica/04-sockets-y-grpc/`](../../practica/04-sockets-y-grpc/).
- Resumen compacto: [Fundamentos de sistemas distribuidos y gRPC](../temas/grpc-fundamentos-y-patrones.md).
