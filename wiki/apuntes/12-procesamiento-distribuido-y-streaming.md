# Apunte 12: procesamiento distribuido, streaming y Kafka

> **Para qué sirve este apunte.** Cierra la materia: pasa del procesamiento *batch* de MapReduce al procesamiento de **flujos continuos de eventos**. Recorre el ecosistema Hadoop, los conceptos de streaming, las arquitecturas **lambda** y **kappa**, Storm, Spark y **Kafka**, con su práctica en Spring.
>
> **Cuánto pesa en el final.** En los finales catalogados no aparece ninguna pregunta propia de esta unidad; Kafka sólo figura como ejemplo de broker en las APIs de eventos. [FN-X02, p. 8] *(inferencia: la unidad es la última incorporada y conviene saber explicar sus conceptos, no memorizar sintaxis)*
>
> Requisitos: [apunte 7](07-almacenamiento-distribuido.md) (HDFS), [apunte 9](09-mapreduce.md) (MapReduce) y [apunte 3](03-alternativas-a-la-sincronizacion.md#3-pubsub-con-colas) (productor/consumidor con colas). Fuentes: [PD-T01] y el proyecto `kafka-demo` [PD-C01].

## 1. De dónde venimos

Un sistema de información ya no es sólo un lugar donde guardar datos: adquirir fuentes nuevas, combinarlas y analizarlas produce conocimiento para decidir. [PD-T01, p. 2] El procesamiento tiene cuatro pasos: [PD-T01, p. 3]

```
Acquire → Process → Store → Show
```

Cuando las bases SQL no alcanzaron, apareció el **data warehouse** con procesamiento batch: fuentes → ETL → data warehouse → reportes. [PD-T01, p. 5] Es el esquema OLAP/ETL del [apunte 6](06-sistemas-distribuidos-y-big-data.md#3-problema-2-bi-y-consultas-analíticas).

## 2. Hadoop y su ecosistema

### Los tres componentes

| Componente | Función |
|---|---|
| **HDFS** | File system distribuido para archivos grandes y alto rendimiento de transmisión ([apunte 7](07-almacenamiento-distribuido.md#7-hdfs)). |
| **Hadoop MapReduce** | Framework de procesamiento distribuido. |
| **YARN** | Manejo de recursos y tareas distribuidas. |

Fuente: [PD-T01, p. 7]

En Hadoop, cada *split* de la entrada pasa por un `map` y un `sort` locales; las salidas se copian a los reducers, que hacen `merge` y `reduce` y escriben su parte de la salida en HDFS, replicada. [PD-T01, p. 8] Es el mismo modelo del [apunte 9](09-mapreduce.md#1-la-idea).

### Las dos críticas (pregunta de repaso)

1. Hay problemas **difíciles de modelar** como un job MapReduce, o incluso como una cadena de jobs.
2. **Persistir en disco** cada salida intermedia gasta mucho tiempo en I/O; los frameworks posteriores son más rápidos porque trabajan en memoria todo lo posible.

Fuente: [PD-T01, p. 9]. Estas dos críticas explican todo lo que viene: herramientas de más alto nivel (Pig, Hive) para la primera, y procesamiento en memoria y en streaming (Spark, Storm, Kafka) para la segunda *(inferencia)*.

### El ecosistema

Alrededor de Hadoop surgieron proyectos satélite, muchos de los cuales se usan solos. [PD-T01, p. 10] Los que la presentación desarrolla:

| Herramienta | Qué es | Idea para recordar |
|---|---|---|
| **Flume** | Streaming de datos hacia HDFS. [PD-T01, p. 11] | Un **agente** recibe eventos de un *Source* (por ejemplo, un web server), los bufferea en un *Channel* y los entrega a un *Sink* (por ejemplo, HDFS). [PD-T01, p. 12] |
| **Pig** | Plataforma de alto nivel para escribir programas MapReduce. [PD-T01, p. 14] | Pig Latin tiene operadores relacionales (`LOAD`, `FILTER`, `JOIN`, `GROUP`, `ORDER`, `FOREACH`, `LIMIT`…) que se traducen a jobs. [PD-T01, p. 16] [PD-T01, p. 17] |
| **Hive** | Data warehouse sobre Hadoop. [PD-T01, p. 21] | Convierte **HiveQL** (SQL) en jobs MapReduce. [PD-T01, p. 23] Cada tabla es un directorio de HDFS; la metadata va a una base relacional. [PD-T01, p. 24] |

Un patrón típico de Hive: cargar los datos crudos en una *staging table* e insertarlos en la tabla final con `INSERT ... SELECT`. [PD-T01, p. 26]

## 3. Streaming

### Conceptos

- **Stream:** flujo constante de datos que no termina. [PD-T01, p. 29]
- **Stream processing** (obtener valor de ese flujo) **no es lo mismo que real-time processing** (procesar tan rápido que parece instantáneo), aunque suelen ir juntos; "tiempo real" se define respecto del propio sistema. [PD-T01, p. 29]
- Ejemplos: clicks y logs de servidores web, el *timeline* de Twitter, likes y comentarios, sensores, eventos de un celular. [PD-T01, p. 30]
- **Evento:** la unidad de información del stream. La clave es **guardar los eventos que modifican el sistema, no su estado momentáneo**. [PD-T01, p. 31]
- El batch puede verse como un **stream con interrupciones**. [PD-T01, p. 31]
- Operaciones típicas: **filter** y **join** de streams. [PD-T01, p. 32]

### Windowing

Un stream no termina, así que un total "global" muchas veces no sirve. El **windowing** parte el stream en batches discretos para obtener métricas por período o agregaciones parciales (por ejemplo, ventas por hora). [PD-T01, p. 33]

Las ventanas suelen ser temporales, y entonces hay que decidir **qué tiempo** usar: [PD-T01, p. 34]

| | Qué mide | Qué pasa con un evento que llega tarde |
|---|---|---|
| ***Event time*** | Cuándo **ocurrió** el evento. | Se ubica en la ventana de su hora de origen. |
| ***Processing time*** | Cuándo el sistema lo **procesa**. | Cae en la ventana en la que llegó. |

El texto de la lámina repite "tiempo de procesamiento" en ambos términos; por la figura, el primero es *event time*. Ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Eventos crudos frente a información agregada

| Eventos crudos | Información agregada |
|---|---|
| Mucho volumen, poca complejidad. | Se puede **recalcular** desde los eventos crudos. |
| Colección **inmutable**. | Es una **vista cacheada** sobre ellos. |
| Son la **fuente de verdad**. | Responde rápido a los clientes. |

Fuente: [PD-T01, p. 35]

Separar un esquema de escritura (eventos) de uno de lectura (vistas) da: [PD-T01, p. 36]

- **desacoplamiento** entre quien escribe y quien lee;
- **performance**: cada esquema se optimiza para su operación;
- **escalabilidad**: la escritura es *append-only* y se paraleliza fácil;
- **flexibilidad**: una vista nueva responde una pregunta nueva;
- **recuperación de errores**: corregido el bug, se recalcula todo desde los eventos.

La última ventaja resuelve un problema del data warehouse: si sólo se guarda lo agregado, no se pueden responder preguntas nuevas sobre datos viejos *(inferencia que conecta [SD-T01, p. 29] con [PD-T01, p. 36])*.

## 4. Arquitecturas lambda y kappa

### Lambda

La propuso Nathan Marz cuando aparecieron fuentes nuevas (redes sociales, sensores) que Hadoop solo no resolvía a tiempo. [PD-T01, p. 38] Tiene cinco capas: [PD-T01, p. 39] [PD-T01, p. 40]

| # | Capa | Qué hace |
|---|---|---|
| 1 | *Input buffer* | Absorbe el volumen de entrada con colas (RabbitMQ, ActiveMQ) o logs (Kafka). |
| 2 | *Master dataset* | Colección **inmutable y append-only**: la fuente de verdad, que permite reprocesar la historia. |
| 3 | *Batch layer* | Recalcula periódicamente (por ejemplo, cada hora) el resultado total. Ejemplo: Hadoop. |
| 4 | *Real time layer* | Procesa en streaming lo que llegó **desde el último reprocesamiento**. Ejemplo: Storm. |
| 5 | *Serving layer* | Combina la vista batch (completa pero posiblemente desactualizada) con la de tiempo real (al día) y responde. |

```
                ┌─► master dataset ─► batch layer ──► vista batch ─────┐
input buffer ───┤                                                      ├─► serving layer ─► cliente
                └─► real time layer ─────────────────► vista real time ┘
```

*(diagrama simplificado a partir de [PD-T01, p. 40])*

### Kappa

**La crítica a lambda:** el mismo cálculo se programa **dos veces**, en dos *code bases* (batch y tiempo real), que hay que mantener coherentes. [PD-T01, p. 41]

**La propuesta kappa:** con herramientas de streaming suficientemente rápidas, alcanza con **un solo camino de procesamiento** que responde a tiempo en todos los casos. [PD-T01, p. 41] El web server escribe en un **log**; de ahí se guardan los datos crudos y un agregador mantiene los datos agregados. [PD-T01, p. 42] Si hay que reprocesar, se vuelve a leer el log desde el principio con el mismo código *(inferencia a partir de [PD-T01, p. 55])*.

## 5. Storm y Spark

### Apache Storm

Storm ejecuta **topologías**: [PD-T01, p. 44]

- **spout:** la fuente; sabe leer o escuchar eventos de su origen;
- **bolt:** consume un stream, transforma cada mensaje y puede emitir otro stream;
- **stream:** la salida de un spout o bolt, a la que se suscriben otros bolts.

Al suscribirse, el bolt elige el **grouping**, es decir, cómo se reparten los eventos entre sus instancias: *shuffle*, *fields*, *partial key*, *all* o *global*. [PD-T01, p. 48] El *word count*: [PD-T01, p. 49]

```java
TopologyBuilder builder = new TopologyBuilder();
builder.setSpout("sentences", new RandomSentenceSpout(), 5);
builder.setBolt("split", new SplitSentence(), 8)
        .shuffleGrouping("sentences");                  // cualquier instancia sirve
builder.setBolt("count", new WordCount(), 12)
        .fieldsGrouping("split", new Fields("word"));   // misma palabra → misma instancia
```

**Por qué `fieldsGrouping` en `count`:** cada instancia de `WordCount` lleva su propio contador. Si la misma palabra llegara a instancias distintas, cada una tendría un conteo parcial. Agrupar por el campo `word` garantiza que todas las ocurrencias lleguen a la misma instancia. Es exactamente lo que hace el *shuffle* por clave de MapReduce *(inferencia)*. Los números (5, 8, 12) son el paralelismo de cada componente. [PD-T01, p. 47]

### Apache Spark

Spark responde a la segunda crítica a Hadoop: procesa en memoria. El *word count* en Scala: [PD-T01, p. 51]

```scala
val sc = new SparkContext(new SparkConf().setAppName("Spark Count"))
val lines = sc.textFile("path")                          // RDD
val words = lines.flatMap(_.split(" ")).map((_, 1))       // transformaciones
val wordCounts = words.reduceByKey(_ + _)
```

- Un **RDD** (*resilient distributed dataset*) es la colección distribuida sobre la que se opera. [PD-T01, p. 51]
- Las **transformaciones** (`flatMap`, `map`) describen el cálculo. La lámina rotula `reduceByKey` como **acción**, pero en Spark es una transformación perezosa; acciones son `count`, `collect` o `saveAsTextFile`, que disparan la ejecución *(conocimiento general; ver [Dudas y conflictos](../dudas-y-conflictos.md))*.
- **SparkSQL** convierte un RDD en un DataFrame, lo registra como vista temporal y le aplica SQL. [PD-T01, p. 52]
- **Spark Streaming** procesa un stream en **micro-batches** (en el ejemplo, de un segundo). [PD-T01, p. 53]

## 6. Kafka

### El log: la idea central

Un **log** es una secuencia de eventos **ordenada y append-only**: [PD-T01, p. 55]

- cada evento se agrega al final con un **número de secuencia**, que le da una noción de tiempo;
- cada cliente lee guardando el número de secuencia del último evento leído;
- los eventos (en principio) **no se borran**, así que se puede **volver a procesar** desde el principio.

```
offset:   0    1    2    3    4    5    6  ← se escribe acá
        ┌────┬────┬────┬────┬────┬────┬────┐
        │ e0 │ e1 │ e2 │ e3 │ e4 │ e5 │ e6 │
        └────┴────┴────┴────┴────┴────┴────┘
                   ▲              ▲
          consumidor A      consumidor B   (cada uno lee a su ritmo)
```

Un log persistente que centraliza los eventos crudos de una organización permite: [PD-T01, p. 56]

1. dar a cada evento un **tiempo lógico** común para todos los procesamientos;
2. **disociar producción de consumo**: el productor publica y se desentiende, el consumidor lee cuando su carga se lo permite;
3. que el consumidor **sólo conozca el log**, no al productor: la única dependencia entre sistemas es el **formato del evento**.

Las láminas de LinkedIn muestran el antes (cada fuente conectada con cada destino, N×M integraciones) y el después (todos pasan por un único log). [PD-T01, p. 57] [PD-T01, p. 58]

### Conceptos de Kafka

Kafka es un sistema de mensajería rápido, escalable y durable; además de desacoplar sistemas, se usa como **buffer persistente** al principio de las cadenas de procesamiento (Kafka → Spark, Storm o Samza; Flume o Logstash → Kafka). [PD-T01, p. 59]

| Concepto | Definición |
|---|---|
| **Broker** | Nodo del cluster de Kafka. [PD-T01, p. 60] |
| **Tópico** | Conjunto lógico de mensajes del mismo tipo. [PD-T01, p. 60] |
| **Partición** | Cada tópico se divide en particiones, replicadas entre brokers con un líder por partición. [PD-T01, p. 60] |
| **Mensaje** | Par clave-valor, ambos como bytes. El **productor** elige la partición, generalmente con un cálculo sobre la **clave**. [PD-T01, p. 62] |
| **Offset** | Posición del último mensaje leído; la guarda el consumidor o Kafka, y se puede volver atrás. [PD-T01, p. 63] |
| **ZooKeeper** | Coordinación: brokers, productores y consumidores lo usan para compartir estado. [PD-T01, p. 61] |

Las tres propiedades que hay que saber: [PD-T01, p. 63]

- **la cantidad de particiones determina el paralelismo**: cuántos productores y consumidores trabajan a la vez sobre el tópico;
- **el orden se garantiza sólo dentro de una partición**, no en todo el tópico;
- con **compactación**, Kafka conserva sólo el último mensaje de cada clave (cuando no interesa la historia).

**Consecuencia práctica** *(inferencia a partir de [PD-T01, p. 62] y [PD-T01, p. 63])*: si los eventos de un mismo usuario tienen que procesarse en orden, se usa el id del usuario como clave; así todos van a la misma partición.

En principio Kafka persiste todo en disco, aunque muchas veces se limita por espacio. [PD-T01, p. 62]

**Esquemas.** Kafka guarda bytes sin esquema. El esquema puede ir **embebido** en cada mensaje o **centralizado** en un servidor de esquemas; lo ideal es que evolucione sin romper a productores ni consumidores. [PD-T01, p. 64]

### Grupos de consumidores *(conocimiento general, confirmado por [PD-C01])*

- Dentro de un **mismo grupo**, cada partición la lee un solo consumidor: los consumidores **se reparten** el trabajo (cola de trabajo).
- **Grupos distintos** reciben **cada uno todos** los mensajes del tópico: *fan-out* o broadcast.

Por eso, con más consumidores en un grupo que particiones en el tópico, los sobrantes quedan ociosos *(conocimiento general)*.

### Kafka frente a otras colas

| | Cola en memoria (`BlockingQueue`) | Pub/sub de Redis | Kafka |
|---|---|---|---|
| Dónde vive | Una JVM. | Un servidor Redis. | Cluster distribuido. |
| ¿Persiste? | No. | No: *fire and forget*, *at-most-once*. [NS-T01, p. 36] | Sí, en disco. [PD-T01, p. 62] |
| ¿Se puede releer? | No: `take` consume. | No. | Sí, desde cualquier offset. [PD-T01, p. 63] |

*(tabla de inferencia que contrasta el [apunte 3](03-alternativas-a-la-sincronizacion.md#3-pubsub-con-colas), [NS-T01, p. 36] y [PD-T01, p. 63])*

### Kafka Streams

Librería de procesamiento sobre Kafka: se define un pipeline, se envía al cluster y cada nodo lo procesa sobre sus particiones, con tolerancia a fallos y procesamiento por mensaje. [PD-T01, p. 76] El ejemplo es un *word count* que lee un tópico, separa palabras con `flatMapValues`, cuenta por clave y escribe en otro tópico. [PD-T01, p. 77] [PD-T01, p. 78] El código usa una API anterior a Kafka 1.0 (`KStreamBuilder`, `countByKey`) y tiene un error de nombres; tomarlo como ilustración (ver [Dudas y conflictos](../dudas-y-conflictos.md)).

### En la nube

Los proveedores ofrecen servicios en los que se sube el código, se indica de dónde leer y se paga por tiempo de procesamiento: AWS Lambda, Google Cloud Functions, Azure Functions. [PD-T01, p. 79]

## 7. Práctica: Kafka con Spring

### Lo que muestran las láminas

Un proyecto Spring Boot con Spring Web y Kafka; Kafka y ZooKeeper corren con un `docker-compose.yml`. [PD-T01, p. 67] [PD-T01, p. 69] `KafkaTemplate` encapsula el acceso a Kafka y se inyecta en los servicios. [PD-T01, p. 70]

```java
// Productor [PD-T01, p. 71]
@Service
public class Producer {
    private static final String TOPIC = "message";
    private final KafkaTemplate<String, String> kafkaTemplate;

    public Producer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendMessage(String message) {
        kafkaTemplate.send(TOPIC, message);
    }
}

// Consumidor [PD-T01, p. 72]: Spring lo invoca con cada mensaje
@Service
public class Consumer {
    @KafkaListener(topics = "message", groupId = "group_id")
    public void consume(String message) {
        logger.info("Consumed message -> " + message);
    }
}
```

Un `@RestController` expone `POST /kafka/publish?message=...` para probarlo. [PD-T01, p. 73] El ejercicio 2 cambia el mensaje por un objeto `User` (nombre y edad) en JSON. [PD-T01, p. 74]

### El proyecto `kafka-demo` de la cátedra

Resuelve ambos ejercicios y agrega conceptos. [PD-C01] Diferencias con las láminas: usa `application.properties`, los tópicos `messages.string` y `users` (creados explícitamente, con autocreación deshabilitada), la UI **Kafdrop** para ver tópicos y grupos, y un `User` que es un `record(String name, int age)`. [PD-C01] Las láminas y el proyecto son dos versiones del mismo ejercicio (ver [Dudas y conflictos](../dudas-y-conflictos.md)).

**Fan-out con grupos.** Dos consumidores escuchan el tópico `users` desde grupos distintos, así que **los dos** reciben cada mensaje: [PD-C01]

```java
@KafkaListener(topics = "${kafka.topic.users}",
               groupId = "${kafka.group.simple}",            // group_id
               containerFactory = "userKafkaListenerContainerFactory")
public void consume(User user) { ... }                        // UserConsumer

@KafkaListener(topics = "${kafka.topic.users}",
               groupId = "${kafka.group.filtered}",          // group_id_filtered
               containerFactory = "filteredUserKafkaListenerContainerFactory")
public void consume(User user) { ... }                        // FilteredUserConsumer
```

**Filtrado.** La fábrica del consumidor filtrado tiene un `RecordFilterStrategy`. Ojo con el sentido: el filtro **descarta** el registro cuando devuelve `true`. [PD-C01]

```java
@Bean
public RecordFilterStrategy<String, User> userFilter() {
    // Descarta si devuelve true → sólo pasan los mayores de 30
    return consumerRecord -> consumerRecord.value().age() <= 30;
}
```

Con los requests de ejemplo, Sophia (42) pasa el filtro; Peter (25) y Chris (30) no. [PD-C01]

**Deserialización.** Para recibir `User`, la fábrica de consumidores usa `StringDeserializer` para la clave y `JsonDeserializer<User>` para el valor; el productor usa `JsonSerializer`. [PD-C01]

Para correrlo: `docker-compose up -d`, después `mvn spring-boot:run`, enviar los requests de `test.http` y mirar tópicos y grupos en Kafdrop. [PD-C01]

## 8. Mapa de la unidad

| Necesidad | Herramienta o idea |
|---|---|
| Guardar archivos enormes | HDFS |
| Procesar batch en disco | Hadoop MapReduce (+ Pig, Hive para escribirlo más fácil) |
| Procesar batch en memoria | Spark |
| Procesar un stream evento por evento | Storm, Kafka Streams |
| Procesar un stream en micro-batches | Spark Streaming |
| Ingerir datos a HDFS | Flume |
| Desacoplar productores y consumidores con persistencia | Kafka (el log) |
| Combinar resultados batch y en tiempo real | Arquitectura lambda |
| Un solo camino de procesamiento | Arquitectura kappa |

*(tabla de síntesis a partir de [PD-T01])*

## 9. Autoevaluación

<details><summary>1. ¿Cuáles son las dos críticas a Hadoop?</summary>

Hay problemas difíciles de modelar como MapReduce (o como una cadena de jobs), y persistir en disco cada etapa intermedia lo hace lento frente a frameworks que trabajan en memoria. [PD-T01, p. 9]
</details>

<details><summary>2. ¿Qué diferencia hay entre <i>event time</i> y <i>processing time</i>? ¿Por qué importa al hacer windowing?</summary>

*Event time* es cuándo ocurrió el evento; *processing time*, cuándo se procesó. Un evento que llega tarde cae en ventanas distintas según cuál se use: con *event time* se ubica en la ventana de su hora de origen. [PD-T01, p. 34]
</details>

<details><summary>3. ¿Qué ventajas trae guardar eventos crudos como fuente de verdad y calcular vistas agregadas?</summary>

Desacoplamiento, performance (cada esquema optimizado para lo suyo), escalabilidad (escritura *append-only*), flexibilidad (nuevas vistas para nuevas preguntas) y recuperación de errores (se recalcula todo). [PD-T01, p. 36]
</details>

<details><summary>4. ¿Qué capas tiene la arquitectura lambda y qué crítica le hace la kappa?</summary>

*Input buffer*, *master dataset*, *batch layer*, *real time layer* y *serving layer*. Kappa critica que obliga a programar el mismo cálculo en dos *code bases*; propone un único camino de streaming sobre un log. [PD-T01, p. 40] [PD-T01, p. 41]
</details>

<details><summary>5. En el word count de Storm, ¿por qué <code>count</code> usa fields grouping por palabra y <code>split</code> usa shuffle?</summary>

`count` guarda estado por palabra: todas las ocurrencias de una palabra tienen que llegar a la misma instancia para que el conteo sea correcto. `split` no tiene estado, así que cualquier instancia sirve y conviene repartir parejo. [PD-T01, p. 49]
</details>

<details><summary>6. ¿Qué desacopla un log central como Kafka?</summary>

La producción del consumo: el productor publica y se desentiende, el consumidor lee a su ritmo y no conoce al productor; la única dependencia es el formato del evento. [PD-T01, p. 56]
</details>

<details><summary>7. ¿Qué determina la cantidad de particiones de un tópico? ¿Dónde se garantiza el orden?</summary>

El paralelismo (cuántos productores y consumidores trabajan a la vez). El orden se garantiza sólo dentro de una partición. [PD-T01, p. 63]
</details>

<details><summary>8. ¿En qué se diferencia Kafka del pub/sub de Redis?</summary>

Redis es *fire and forget*, *at-most-once*: si nadie escucha, el mensaje se pierde. Kafka persiste los mensajes y cada consumidor puede releer desde un offset. [NS-T01, p. 36] [PD-T01, p. 62] [PD-T01, p. 63]
</details>

<details><summary>9. En <code>kafka-demo</code>, ¿por qué <code>UserConsumer</code> y <code>FilteredUserConsumer</code> reciben los dos cada mensaje de <code>users</code>?</summary>

Porque están en grupos distintos (`group_id` y `group_id_filtered`), y cada grupo recibe todos los mensajes del tópico. Si estuvieran en el mismo grupo, se repartirían las particiones. [PD-C01]
</details>

<details><summary>10. ¿Qué usuarios procesa <code>FilteredUserConsumer</code>?</summary>

Los mayores de 30: el `RecordFilterStrategy` descarta el registro cuando devuelve `true`, y devuelve `true` para edad ≤ 30. [PD-C01]
</details>

## Para seguir

- Resumen con todo el detalle de las láminas (Pig, Hive, Flume, Docker de `kafka-demo`): [Procesamiento distribuido y streaming](../temas/procesamiento-distribuido-y-streaming.md).
- Preguntas de repaso 93 a 100: [Preguntas](../repaso/preguntas.md).
- Volver al [índice de apuntes](README.md).
