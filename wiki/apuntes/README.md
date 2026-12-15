# Apuntes para el final

Doce apuntes para aprender la materia de cero, en orden, antes de ponerse a resolver finales. Cada uno explica los conceptos de forma progresiva, con ejemplos y código, cita las láminas de la cátedra (`[ID, p. N]`), dice cómo aparece el tema en los finales y termina con preguntas de autoevaluación con la respuesta escondida.

**¿Ya los leíste o tenés poco tiempo?** [Apuntes de final](apuntes-de-final.md) los condensa en un solo documento orientado a lo que se toma, con respuestas modelo, para leer justo antes de resolver finales.

Las páginas de [`temas/`](../temas/) son resúmenes compactos de referencia; los apuntes son la versión para estudiar. Lo que no sale del material de la cátedra está marcado como *(conocimiento general)* o *(inferencia)*, y las erratas de las láminas remiten a [Dudas y conflictos](../dudas-y-conflictos.md).

## Orden de estudio

### Parte 1: concurrencia en Java

1. [Concurrencia y threads](01-concurrencia-y-threads.md): procesos y threads, concurrente frente a paralelo, ciclo de vida, `Callable`, `Future`, `ExecutorService` y cómo cerrarlo.
2. [Thread safety](02-thread-safety.md): interferencia y visibilidad, *happens-before*, `synchronized`, locks, atómicos, colecciones concurrentes, deadlock, livelock y starvation, y un **método para analizar código** del final.
3. [Alternativas a la sincronización](03-alternativas-a-la-sincronizacion.md): inmutables, pub/sub con colas, particionado, streams paralelos, tareas programadas y `CompletableFuture`.

### Parte 2: comunicación distribuida

4. [gRPC: fundamentos](04-grpc-fundamentos.md): cliente/servidor, middleware, RPC, stub/skeleton/servant, Protocol Buffers, `.proto`, Spring gRPC, deadlines.
5. [gRPC: streaming, errores e interceptores](05-grpc-streaming-errores-interceptores.md): los cuatro tipos de método, `StreamObserver`, statuses y interceptores.

### Parte 3: datos distribuidos

6. [Sistemas distribuidos y big data](06-sistemas-distribuidos-y-big-data.md): por qué la RDBMS no alcanza, OLAP/ETL, las 3 V, RM-ODP y transparencias.
7. [Almacenamiento distribuido](07-almacenamiento-distribuido.md): particionado, replicación, consistencia, elasticidad, tolerancia a fallos y HDFS.
8. [Hazelcast](08-hazelcast.md): cluster, 271 particiones, réplicas, configuración, **split brain** y serialización.
9. [MapReduce](09-mapreduce.md): el modelo, la API de Hazelcast, combiner y collator, y un **método para resolver MapReduce "en palabras"** con siete ejemplos de finales.

### Parte 4: APIs, NoSQL y streaming

10. [APIs alternativas](10-apis-alternativas.md): tira de bytes, SOAP, REST y HATEOAS, GraphQL y el **batch loader**, APIs de eventos.
11. [NoSQL](11-nosql.md): CAP, B+ frente a LSM, Redis, **bases columnares**, HBase, Cassandra, MongoDB, grafos y búsqueda.
12. [Procesamiento distribuido y streaming](12-procesamiento-distribuido-y-streaming.md): Hadoop y su ecosistema, windowing, arquitecturas lambda y kappa, Storm, Spark y Kafka.

Los apuntes 1 a 3 y 6 a 9 son los que más pesan: concurrencia, Hazelcast y MapReduce aportan análisis de código, split brain y los ejercicios "en palabras" que aparecen en todos los finales. [FN-X03] [FN-X04] [FN-X05] [FN-X06]

## Cómo usarlos

1. **Leer en orden.** Cada apunte indica sus requisitos; los de la parte 3 se apoyan uno en el otro.
2. **Contestar la autoevaluación sin abrir las respuestas.** Si una falla, volver a la sección correspondiente.
3. **Pasar a la práctica.** Cada apunte termina con enlaces a los ejercicios resueltos de [`practica/`](../../practica/README.md) y a la página de [`temas/`](../temas/) del mismo tema.
4. **Cerrar con los finales.** Antes de empezar, leer [Apuntes de final](apuntes-de-final.md). El formato, qué se repite y las respuestas según las láminas están en [Examen final](../temas/examen-final.md). Los cuatro exámenes completos resueltos por un ex alumno [FN-X06] sirven para practicar con el formato real; las correcciones a esas respuestas están en [Las respuestas de `FN-X06`](../temas/examen-final.md#las-respuestas-de-fn-x06). Los de 2018 a 2021 [FN-X07] sirven para ver [qué respuesta da Campus por correcta](../temas/examen-final.md#las-respuestas-correctas-de-campus), salteando RMI. Las preguntas de repaso están en [Preguntas](../repaso/preguntas.md).

## Lo que más se pregunta

Las preguntas que aparecen en más de un final, ordenadas por cantidad de fuentes, y dónde se explican. Split brain está en siete de los ocho exámenes completos conocidos, incluidos los cuatro de 2023 en adelante. [FN-X01] [FN-X02, p. 10] [FN-X03] [FN-X04] [FN-X05] [FN-X06] [FN-X07]

| Pregunta | Dónde estudiarla |
|---|---|
| Split brain: qué es y cómo lo resuelve Hazelcast | [Apunte 8](08-hazelcast.md#5-split-brain) |
| Consistencia eventual | [Apunte 7](07-almacenamiento-distribuido.md#5-modelos-de-consistencia) |
| Batch loader en GraphQL | [Apunte 10](10-apis-alternativas.md#el-problema-n1-y-el-batch-loader-pregunta-muy-repetida) |
| Tres características de REST | [Apunte 10](10-apis-alternativas.md#4-rest) |
| Para qué consultas sirven las bases columnares | [Apunte 11](11-nosql.md#5-almacenamiento-columnar) |
| Quién es dueño de una partición en Hazelcast | [Apunte 8](08-hazelcast.md#3-particiones-y-réplicas) |
| Elasticidad | [Apunte 7](07-almacenamiento-distribuido.md#6-elasticidad-y-tolerancia-a-fallos) |
| Livelock | [Apunte 2](02-thread-safety.md#livelock) |
| ¿Es apta para concurrencia? (`Servlet`, `Locker`, `Friend`…) | [Apunte 2](02-thread-safety.md#8-método-para-analizar-código-en-el-examen) |
| Stub, skeleton y servant | [Apunte 4](04-grpc-fundamentos.md#stub-skeleton-y-servant-pregunta-clásica-de-final) |
| MapReduce "en palabras" (árboles, molinetes, películas) | [Apunte 9](09-mapreduce.md#5-cómo-resolver-un-mapreduce-en-palabras) |
| Combiner y `reset` | [Apunte 9](09-mapreduce.md#combiner-pre-reducir-en-el-nodo-del-mapper) |
| Objetos inmutables | [Apunte 3](03-alternativas-a-la-sincronizacion.md#2-objetos-inmutables) |
| Factor de replicación, latencia y consistencia | [Apunte 7](07-almacenamiento-distribuido.md#el-trade-off-que-hay-que-saber-explicar) |
| API basada en eventos | [Apunte 10](10-apis-alternativas.md#6-apis-de-eventos) |
| Cassandra | [Apunte 11](11-nosql.md#cassandra) |

El detalle de qué examen trae cada pregunta está en [Examen final: qué se repite](../temas/examen-final.md#qué-se-repite).
