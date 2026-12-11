# Procesamiento distribuido y streaming: Hadoop, lambda/kappa y Kafka

Esta unidad, la última incorporada, pasa del procesamiento batch de [MapReduce](mapreduce-con-hazelcast.md) al procesamiento de flujos continuos. Recorre el ecosistema Hadoop (Flume, Pig, Hive), los conceptos de streaming, las arquitecturas lambda y kappa, Storm, Spark y Kafka, con un proyecto Spring Kafka como práctica. Los créditos de la presentación dicen "POD - ITBA - 2022". [PD-T01, p. 82]

## Procesamiento de información

Los sistemas de información dejaron de ser un mero *store* de datos: adquirir fuentes nuevas, combinarlas y analizarlas genera conocimiento para tomar decisiones y mejorar el sistema. [PD-T01, p. 2] Los pasos del procesamiento son **Acquire → Process → Store → Show**. [PD-T01, p. 3] (verificado visualmente)

Cuando los requerimientos de procesamiento se volvieron demasiado complejos para las bases SQL, se pasó al modelo de **data warehouse**, con procesamiento batch: fuentes de datos → ETL → data warehouse → reportes. [PD-T01, p. 5] (verificado visualmente) Es el mismo esquema DW/OLAP/ETL de [Sistemas distribuidos](sistemas-distribuidos-y-big-data.md#problema-2-bi-y-consultas-analíticas).

## Hadoop

Los tres componentes de Hadoop son HDFS (file system distribuido para archivos de gran volumen y alto rendimiento de transmisión), Hadoop MapReduce (framework de procesamiento distribuido) y YARN (manejo de recursos y tareas distribuidas). [PD-T01, p. 7] HDFS se desarrolla en [Almacenamiento distribuido y HDFS](almacenamiento-distribuido-y-hdfs.md#hdfs).

El diagrama de MapReduce en Hadoop muestra que cada *split* de la entrada en HDFS pasa por un `map` y un `sort` locales. Las salidas se copian a los reducers, que hacen `merge` y `reduce` y escriben cada parte de la salida en HDFS con replicación. [PD-T01, p. 8] (verificado visualmente) El modelo es el mismo que el de [MapReduce con Hazelcast](mapreduce-con-hazelcast.md#el-modelo).

**Críticas.** Hadoop recibe dos: [PD-T01, p. 9]

1. Hay problemas difíciles de modelar como un job MapReduce, o incluso como una cadena de ellos.
2. Persistir en disco cada salida intermedia gasta mucho tiempo en I/O y lo vuelve "lento" frente a frameworks posteriores que trabajan en memoria todo lo posible.

### Ecosistema Hadoop

Para facilitar su uso surgieron muchos proyectos satélite; varios cobraron vida propia y se usan solos o junto con otros frameworks. [PD-T01, p. 10] La lámina ubica HDFS como almacenamiento y YARN como manejo de recursos. Encima pone MapReduce, Hive y Drill (SQL analítico), Mahout y Spark MLlib (*machine learning*), Pig (*scripting*), HBase (NoSQL), Spark (procesamiento en memoria), Kafka y Storm (*streaming*), Solr y Lucene (búsqueda) y Oozie (*scheduling*); Zookeeper y Ambari se encargan de gestión y coordinación. Flume ingesta datos no estructurados y Sqoop, datos estructurados. [PD-T01, p. 10] (verificado visualmente)

| Herramienta | Qué es | Detalle de la presentación |
|---|---|---|
| **Flume** | Streaming hacia HDFS. [PD-T01, p. 11] | Un **agente** recibe eventos de un *Source* (por ejemplo, un web server), los bufferea en un *Channel* y los entrega a un *Sink* (por ejemplo, HDFS). [PD-T01, p. 12] El ejemplo configura un *source* `netcat`, un *channel* `memory` y un *sink* `hdfs`. [PD-T01, p. 13] |
| **Pig** | Plataforma de alto nivel para crear programas MapReduce en Hadoop. [PD-T01, p. 14] | Pig Latin ofrece operadores relacionales: `LOAD`, `DUMP`, `STORE`, `FILTER`, `JOIN`, `ORDER`, `DISTINCT`, `FOREACH`, `GROUP`, `LIMIT`, `UNION`, `SAMPLE` y `SPLIT`. [PD-T01, p. 16] [PD-T01, p. 17] Los ejemplos son un *word count* y las cinco páginas más visitadas por usuarios de 18 a 25 años (`FILTER`, `JOIN`, `GROUP`, `COUNT`, `ORDER`, `LIMIT`). [PD-T01, p. 15] [PD-T01, p. 18] [PD-T01, p. 19] También admite UDFs en Java que extienden `EvalFunc`. [PD-T01, p. 20] |
| **Hive** | Data warehouse sobre Hadoop. [PD-T01, p. 21] | Corre en el nodo master, convierte HiveQL a MapReduce y envía los jobs al cluster. [PD-T01, p. 23] Cada tabla es un directorio de HDFS (por defecto `/user/hive/warehouse/<tabla>`), con subdirectorios si hay particiones y archivos en parquet, CSV, JSON u otros formatos. La metadata se guarda en una base relacional que usan muchas otras herramientas. [PD-T01, p. 24] Es común cargar una *staging table* con los datos crudos e insertar en la tabla final con un `INSERT ... SELECT`. [PD-T01, p. 26] Soporta las palabras clave comunes de SQL-92. [PD-T01, p. 27] |

Los ejemplos de Hive incluyen un *word count* con `explode(split(...))`, una tabla externa particionada por año, mes y día con un *SerDe* de expresiones regulares, y el `INSERT` desde *staging*. [PD-T01, p. 22] [PD-T01, p. 25] [PD-T01, p. 26]

## Streaming

Un **stream** es un flujo constante de datos que no termina ni se interrumpe. El *stream processing* obtiene valor de ese flujo; el *real-time processing* procesa tan rápido que da la sensación de tiempo real. No son lo mismo, aunque suelen ir juntos, y el "tiempo real" se define respecto del propio sistema. [PD-T01, p. 29] Ejemplos: clicks, visitas y logs HTTP de servidores web; el *timeline* de Twitter; comentarios, posteos y likes; sensores; y la ubicación, el giroscopio o los eventos de un celular. [PD-T01, p. 30]

- Un **evento** es la unidad de información de un stream. Organizar la ingesta como eventos hace sistemas más escalables y mantenibles. La clave es guardar los eventos que modifican el sistema, no su estado "momentáneo". [PD-T01, p. 31]
- El procesamiento batch puede pensarse como un stream con interrupciones. [PD-T01, p. 31]
- Operaciones típicas: **filter** y **join** de streams. [PD-T01, p. 32] (verificado visualmente)
- **Windowing:** partir el stream en batches discretos cuando el dato "global" no sirve o se necesitan métricas por período o agregaciones parciales. [PD-T01, p. 33] Las ventanas suelen ser temporales, y hay que distinguir *processing time* (cuándo se procesa el evento) de *event time* (cuándo ocurrió). En la figura, con *event time* los eventos que llegan tarde se reubican en la ventana de su hora de origen. [PD-T01, p. 34] (verificado visualmente) El texto de esa lámina repite "tiempo de procesamiento" en ambos términos de la alternativa: ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Eventos crudos frente a información agregada

| Eventos crudos | Información agregada |
|---|---|
| Baja complejidad y mucho volumen. | Se puede recalcular a partir de los eventos crudos. |
| Colección de eventos inmutables. | Funciona como una vista cacheada sobre ellos. |
| Se guardan como **fuente de verdad**. | Permite responder rápido a los clientes. |

Fuente: [PD-T01, p. 35]

Tener dos esquemas, uno de escritura y otro de lectura, aporta **desacoplamiento**, **performance** (cada esquema se optimiza para su operación), **escalabilidad** (la escritura es *append-only* y se paraleliza fácil), **flexibilidad** (nuevas vistas responden preguntas nuevas) y **recuperación de errores** (corregido el error, se recalcula todo). [PD-T01, p. 36] La última ventaja ataca la limitación del data warehouse que sólo guarda lo agregado y no puede responder preguntas nuevas sobre datos viejos (**inferencia** que conecta [SD-T01, p. 29] con [PD-T01, p. 36]).

## Arquitecturas de procesamiento

### Arquitectura lambda

Con la popularización de Hadoop aparecieron fuentes nuevas (redes sociales, sensores) y requerimientos nuevos; Nathan Marz propuso la arquitectura lambda como respuesta. [PD-T01, p. 38]

| # | Capa | Función |
|---|---|---|
| 1 | *Input buffer* | Soporta y bufferea el volumen de entrada con colas (RabbitMQ, ActiveMQ) o logs (Kafka). |
| 2 | *Master dataset* | Colección inmutable, *append-only*, que es la fuente de verdad y permite reprocesar la historia. |
| 3 | *Batch layer* | Recalcula periódicamente (por ejemplo, cada hora) los resultados totales hasta ese momento. Ejemplo: Hadoop. |
| 4 | *Real time layer* | Procesa en streaming los valores desde el último reprocesamiento hasta el momento actual. Ejemplo: Storm. |
| 5 | *Serving layer* | Guarda los resultados y los devuelve a los clientes, combinando los valores de las capas batch y real time. |

Fuentes: [PD-T01, p. 39] [PD-T01, p. 40] (diagrama verificado visualmente: la vista batch es un *snapshot* posiblemente desactualizado y la de tiempo real se actualiza siempre; el procesador de queries mezcla ambas)

### Arquitectura kappa

La crítica principal a lambda es que obliga a programar el mismo cálculo en **dos *code bases***, la batch y la de tiempo real. Las herramientas más rápidas permiten un único camino de procesamiento que responde a tiempo en todos los casos: la arquitectura kappa. [PD-T01, p. 41] En el diagrama, el web server escribe en un log; desde ahí se guardan los datos crudos y un agregador mantiene los datos agregados. [PD-T01, p. 42] (verificado visualmente)

## Apache Storm

Storm ejecuta **topologías** formadas por *spouts*, *bolts* y streams: [PD-T01, p. 44]

- un **spout** es la fuente de datos: sabe leer o escuchar eventos de su origen;
- un **stream** es la salida de un spout o bolt, a la que se conectan otros bolts;
- un **bolt** consume un stream, transforma el mensaje y puede emitir en otro stream.

El código muestra un spout que extiende `BaseRichSpout` y emite palabras al azar en `nextTuple` [PD-T01, p. 45]; un bolt que extiende `BaseRichBolt`, agrega `"!!!"` y confirma con `ack` [PD-T01, p. 46]; y un `TopologyBuilder` que fija el paralelismo de cada componente y envía la topología a un `LocalCluster` o con `StormSubmitter`. [PD-T01, p. 47]

Al suscribirse a un stream, el bolt indica el **grouping**, es decir, cómo se reparten los eventos entre sus workers: *shuffle*, *fields*, *partial key*, *all* o *global*. [PD-T01, p. 48] En el *word count*, `split` recibe las oraciones con `shuffleGrouping` y `count` recibe las palabras con `fieldsGrouping` por el campo `word`, para que cada palabra llegue siempre al mismo worker. [PD-T01, p. 49] Es el mismo requisito que cumple el *shuffle* por clave de MapReduce (**inferencia**).

## Apache Spark

El *word count* en Scala crea un `SparkContext`, lee un archivo como **RDD** (*resilient distributed dataset*), aplica **transformaciones** (`flatMap`, `map`) y rotula `reduceByKey` como **acción**. [PD-T01, p. 51] (verificado visualmente) Ese rótulo está registrado en [Dudas y conflictos](../dudas-y-conflictos.md). SparkSQL convierte un RDD en un DataFrame, lo registra como vista temporal y le aplica SQL. [PD-T01, p. 52] Spark Streaming procesa un `socketTextStream` en micro-batches de un segundo con un `StreamingContext`. [PD-T01, p. 53]

## El log y Apache Kafka

### El log

Un log es una secuencia de eventos **ordenada y append-only**. Cada evento se agrega al final con un número de secuencia, que le da una noción de temporalidad. Cada cliente lee manteniendo el número de secuencia del último evento leído, y como los eventos no se borran (en principio) se puede recomenzar el proceso. [PD-T01, p. 55]

Un log persistente que centraliza los eventos crudos para que todos los demás sistemas los consuman permite: [PD-T01, p. 56]

- dar un tiempo lógico (*processing time*) a cada evento para todos los procesamientos posteriores;
- disociar producción de consumo: quien adquiere publica en el log y quien consume lee cuando su carga lo permite;
- que el consumidor sólo conozca el log, sin depender del productor; la única dependencia entre sistemas es el **formato del evento**.

Las láminas de LinkedIn muestran el cambio: antes, cada fuente (Espresso, Voldemort, Oracle, *tracking*, logs y métricas) se conectaba con cada destino (Hadoop, búsqueda, monitoreo, DW, servicios de producción); después, todas pasan por un único log. [PD-T01, p. 57] [PD-T01, p. 58] (verificado visualmente) La unidad de sistemas distribuidos ya mostraba la arquitectura de LinkedIn anterior a Kafka. [SD-T01, p. 58]

### Apache Kafka

Kafka es un sistema de mensajería rápido, escalable y durable. Además de desacoplar sistemas, se usa al principio de las cadenas de procesamiento como **buffer persistente**: Kafka con Samza, Spark o Storm; Flume o Logstash con Kafka; Kafka con aplicaciones propias; o Kafka con Kafka Connect y Kafka Streams. [PD-T01, p. 59]

| Concepto | Definición |
|---|---|
| **Broker** | Nodo del sistema; hay uno por nodo lógico del cluster. [PD-T01, p. 60] |
| **Tópico** | Conjunto lógico de mensajes (eventos) que se quieren transmitir. [PD-T01, p. 60] |
| **Productor** | Cliente que escribe en una partición de un tópico dentro de un broker. [PD-T01, p. 61] |
| **Consumidor** | Cliente que lee; se le asigna una partición y la lee completa antes de seguir con otra. [PD-T01, p. 61] |
| **Mensaje** | Par clave-valor, ambos como bytes sin formato aparente. El productor asigna la partición, generalmente con un cálculo sobre la clave. [PD-T01, p. 62] |
| **Offset** | Último mensaje leído; lo recuerda el consumidor o Kafka, y se puede volver a leer desde antes. [PD-T01, p. 63] |

Las láminas muestran un cluster de tres brokers con las particiones de un tópico replicadas y un líder por partición. Brokers, productores y consumidores usan **ZooKeeper** para gestionar y compartir estado. [PD-T01, p. 60] [PD-T01, p. 61] (verificado visualmente)

Otras propiedades: [PD-T01, p. 62] [PD-T01, p. 63]

- en principio Kafka persiste todos los mensajes en disco, aunque muchas veces se evita por espacio;
- la **compactación** deja sólo el último mensaje de cada clave cuando no interesa la historia;
- la cantidad de particiones de un tópico determina el **paralelismo**: cuántos productores y consumidores se conectan a la vez;
- el **orden** se garantiza sólo dentro de una partición.

**Esquemas.** Kafka guarda los mensajes crudos, sin esquema por defecto; suele haber código compartido entre quienes leen y escriben un tópico. Se puede trabajar con esquema **embebido** en el mensaje o **centralizado** en un servidor de esquemas (Kafka provee uno). Lo ideal es que los esquemas evolucionen sin afectar a productores ni consumidores. [PD-T01, p. 64] La lámina siguiente cita una frase que compara los esquemas con los semáforos: inútiles si estás solo, críticos cuando son cien. [PD-T01, p. 65] (verificado visualmente)

Comparado con el pub/sub de Redis, que es *fire and forget* y *at-most-once* [NS-T01, p. 36], el log de Kafka conserva los mensajes y permite releer desde un offset (**inferencia** que contrasta [NS-T01, p. 36] con [PD-T01, p. 55] y [PD-T01, p. 63]). En [APIs alternativas](apis-alternativas.md#apis-de-eventos) Kafka ya aparecía como broker pub/sub. [API-T02, p. 33]

### Kafka Streams

Es una librería de procesamiento de Kafka: se define un pipeline de operaciones, se lo envía al cluster y cada nodo lo procesa sobre los datos de sus particiones. Ofrece tolerancia a fallos, procesamiento por mensaje y primitivas de streaming. [PD-T01, p. 76] El ejemplo es un *word count* que lee un tópico, separa palabras con `flatMapValues`, cuenta por clave y escribe el resultado en otro tópico. [PD-T01, p. 77] [PD-T01, p. 78] El código de la lámina usa una API vieja y tiene una inconsistencia de nombres: ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Procesamiento en la nube

Además de desplegar estos frameworks en la nube, los proveedores ofrecen servicios en los que se indica el código y los datos y se paga por el tiempo de procesamiento: AWS Lambda, Google Cloud Functions y Azure Functions. [PD-T01, p. 79]

## Práctica asociada: Kafka con Spring

### Consigna

- **Ejercicio 1, consumo y producción:** generar con Spring Initializr un proyecto Maven con Spring Web y Kafka. [PD-T01, p. 67] [PD-T01, p. 68] Para correr Kafka hace falta ZooKeeper, y la forma fácil es el `docker-compose.yml` del Campus; la conexión se configura en el `application.yml`. [PD-T01, p. 69] [PD-T01, p. 70]
  - `KafkaTemplate` engloba el acceso a Kafka; se instancia como bean y se inyecta en los servicios. [PD-T01, p. 70]
  - El productor envía con `kafkaTemplate.send(TOPIC, message)` al tópico `message`. [PD-T01, p. 71]
  - El consumidor es un método anotado con `@KafkaListener(topics = "message", groupId = "group_id")`, que se invoca con cada mensaje. [PD-T01, p. 72]
  - Un `@RestController` expone `POST /kafka/publish?message=...` para probarlo. [PD-T01, p. 73]
- **Ejercicio 2, JSON:** cambiar productores y consumidores para enviar un objeto `User` con nombre y edad. [PD-T01, p. 74]

### Proyecto `kafka-demo`

La cátedra publicó en el Campus el proyecto `kafka-demo` (Spring Boot 3.1.0, Java 17), que resuelve ambos ejercicios y agrega más conceptos. [PD-C01] Lo que cambia respecto de las láminas:

| Aspecto | Láminas | `kafka-demo` |
|---|---|---|
| Configuración | `application.yml` [PD-T01, p. 70] | `application.properties`: puerto HTTP 9000, nombres de tópicos y grupos, *bootstrap servers* `localhost:9092`, `auto-offset-reset=earliest` y `JsonSerializer` como serializador de valores del productor. [PD-C01] |
| Tópicos | `message` [PD-T01, p. 71] | `messages.string` y `users`. Se crean explícitamente con un servicio `init-kafka` del compose (una partición, replicación 1) y `KAFKA_AUTO_CREATE_TOPICS_ENABLE` está en `false`. [PD-C01] |
| Docker | ZooKeeper y Kafka [PD-T01, p. 69] | ZooKeeper, un broker con *listeners* `PLAINTEXT` (`localhost:9092`, para la aplicación) e `INTERNAL` (`broker:29092`, para los contenedores), la UI **Kafdrop** en `localhost:19000` y `init-kafka`. [PD-C01] |
| Productores | Uno, de strings [PD-T01, p. 71] | `StringProducer` (`KafkaTemplate<String, String>`) y `UserProducer` (`KafkaTemplate<String, User>`). `User` es un `record(String name, int age)`. [PD-C01] |
| Consumidores | Uno [PD-T01, p. 72] | `StringConsumer` y `UserConsumer` en el grupo `group_id`, y `FilteredUserConsumer` en `group_id_filtered`. Cada uno usa su propia `ConcurrentKafkaListenerContainerFactory`, declarada en `KafkaConfig` con `JsonDeserializer<User>` para el tipo `User`. [PD-C01] |
| Controller | `POST /kafka/publish` [PD-T01, p. 73] | `POST /kafka/publish/string?message=...` y `POST /kafka/publish/user` con un `User` JSON en el cuerpo. [PD-C01] |

Conceptos que agrega el proyecto, según su README y su código: [PD-C01]

- **Grupos de consumidores.** `UserConsumer` y `FilteredUserConsumer` leen el mismo tópico `users` desde grupos distintos, así que **ambos** reciben cada mensaje (*fan-out*). Consumidores de un mismo grupo competirían por las particiones.
- **Filtrado.** `FilteredUserConsumer` usa una fábrica con un `RecordFilterStrategy` que **descarta** el registro cuando devuelve `true` (edad ≤ 30). Por eso sólo procesa usuarios mayores de 30. En `test.http`, Sophia (42) pasa el filtro y Peter (25) y Chris (30) no.
- **Pruebas.** `test.http` tiene los requests de ejemplo. `KafkaDemoApplicationTests` usa `@EmbeddedKafka` con un perfil `test` y `TestKafkaConfig`, pero está marcado `@Disabled` porque no logra conectarse al broker embebido, y además está excluido en la configuración de Surefire.

Para correrlo: `docker-compose up -d`, después `mvn spring-boot:run`, y desde ahí enviar los requests de `test.http` y observar tópicos y grupos en Kafdrop. [PD-C01] El original preservado es un ZIP armado localmente con la carpeta que bajó el usuario; `material/extraido/PD-C01/` tiene una copia buscable sin el wrapper de Maven.

## Vínculos

- Los stores que consumen estos pipelines (HBase, Cassandra, MongoDB, Elasticsearch) están en [NoSQL](nosql.md).
- El patrón productor/consumidor con colas en memoria está en [Alternativas y futuros componibles](alternativas-y-completable-future.md#pubsub-con-colas); Kafka lo lleva a un log distribuido y persistente (**inferencia**).
