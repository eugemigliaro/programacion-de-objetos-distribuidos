# NoSQL: key-value, columnar, documentos, grafos y búsqueda

La presentación de NoSQL retoma la crítica a la RDBMS de [Sistemas distribuidos](sistemas-distribuidos-y-big-data.md#problema-1-crecimiento-orgánico) y recorre las familias de stores que eligen otras propiedades para escalar horizontalmente. Usa los conceptos de particionado, replicación y consistencia de [Almacenamiento distribuido y HDFS](almacenamiento-distribuido-y-hdfs.md).

## Qué es NoSQL

No hay una definición exacta. En mayor o menor medida, un sistema NoSQL: [NS-T01, p. 4]

- no usa el modelo relacional para guardar la información ni SQL para obtenerla;
- no fuerza un esquema, así que distintos valores pueden tener campos distintos;
- corre en clusters de hardware barato y escala horizontalmente por diseño;
- elige otras propiedades en lugar de las garantías ACID tradicionales.

Para resolver la escalabilidad, cada store combina una o más estrategias: relajar o eliminar el esquema, relajar ACID, usar índices adecuados al tipo de operación (por ejemplo, escritura) y escalar horizontalmente. Cada uno elige qué resignar según el problema que quiere resolver. [NS-T01, p. 5]

El diagnóstico sobre la RDBMS es el mismo que en la unidad de sistemas distribuidos: es rígida para los nuevos escenarios, "una herramienta para todo" ya no aplica, no es ideal para datos no estructurados, cuesta escalarla con millones de registros y sus estructuras están optimizadas para lecturas con poca memoria. [NS-T01, p. 6] [SD-T01, p. 20]

## Razones de elección

### Teorema CAP

| Propiedad | Definición de la cátedra |
|---|---|
| *Consistency* | Todos los nodos devuelven el último dato escrito. |
| *Availability* | Todo request recibe respuesta inmediata, aunque sea un error. |
| *Partition tolerance* | El sistema sigue funcionando aunque esté particionado y algún nodo falle o pierda información. |

Fuente: [NS-T01, p. 8]

El teorema dice que no se pueden tener las tres propiedades. Como estas herramientas escalan horizontalmente, la tolerancia a particiones es obligatoria y la elección queda entre consistencia y disponibilidad. En general, aunque no siempre, los stores NoSQL eligen disponibilidad y aplican **consistencia eventual**. [NS-T01, p. 8] La definición de *availability* de la lámina tiene una diferencia de matiz con la formulación habitual, registrada en [Dudas y conflictos](../dudas-y-conflictos.md).

### Consistencia eventual

Si después de una escritura no llegan actualizaciones nuevas, todas las réplicas terminan coincidiendo en el último valor escrito. Con menos réplicas la distribución es más rápida, pero aumenta el riesgo de perder datos. [NS-T01, p. 9] Es la misma definición usada en [Almacenamiento distribuido](almacenamiento-distribuido-y-hdfs.md#consistencia).

### B+ Trees frente a LSM Trees

| B+ Tree | LSM Tree (*log-structured merge-tree*) |
|---|---|
| Índice de las bases tradicionales. | Índice de las bases estilo BigTable. |
| Organiza la información para leer eficientemente del file system. | Mantiene dos estructuras separadas, cada una optimizada para su medio (en general una en memoria y otra en disco). |
| Escribir exige muchos accesos a disco. | Está orientado a cargas de escritura altas. |
| | Las lecturas pagan una penalidad porque consultan ambas estructuras; los *Bloom filters* la reducen. |

Fuente: [NS-T01, p. 11]

## Tipos de stores

| Tipo | Ejemplos de la lámina |
|---|---|
| Key-value | Redis, CouchDB |
| Columnar | HBase, Cassandra, DynamoDB |
| Documentos | MongoDB |
| Grafos | Neo4j |

Fuente: [NS-T01, p. 10] (verificado visualmente). La presentación agrega al final la búsqueda como forma de NoSQL. [NS-T01, p. 83]

## Key-value stores

Un key-value store usa un vector asociativo (mapa o diccionario) como modelo: cada registro es un par clave-valor. La clave suele ser un string arbitrario (nombre de archivo, URI, hash, UUID); el valor puede ser cualquier cosa, normalmente un BLOB sin esquema. [NS-T01, p. 13]

- Inserción, búsqueda y borrado son por clave, y el valor es **opaco**: no se puede filtrar ni buscar por su contenido. [NS-T01, p. 13] [NS-T01, p. 17]
- En general no hay lenguaje de consulta, sólo `put`, `del` y `get`. Por eso no hacen falta índices complejos: el índice de claves ni siquiera es una estructura en memoria y suele apoyarse en el file system. El resultado es un store rápido para escribir y fácil de usar. [NS-T01, p. 14]

### Redis

Redis es un motor de base de datos **en memoria** basado en tablas de hash clave/valor. [NS-T01, p. 16] Estar en memoria lo hace más rápido, pero se puede perder la información; se puede activar persistencia a disco, con sus propios costos. [NS-T01, p. 18] Los casos de uso típicos son caches, sesiones de usuario, carritos de compra, contadores y estadísticas, locks y estados. [NS-T01, p. 20]

Además de clave/valor, Redis permite **tipar los valores** y operar con su semántica: string, bitmap, bitfield, hash, list, set, sorted set, geoespacial, HyperLogLog y stream. [NS-T01, p. 19]

| Tipo | Uso | Comandos de la presentación |
|---|---|---|
| String | Valor simple por clave. | `SET`, `GET`, `DEL` [NS-T01, p. 21] |
| Modificadores | Controlar la inserción. | `SET ... NX` (si no existe), `XX` (si existe), `EX 60` (expira en 60 s) [NS-T01, p. 23] |
| Contador | Incrementar una clave numérica. | `INCR`, `INCRBY` [NS-T01, p. 24] |
| Hash | Colección de pares campo-valor. | `HSET`, `HGET`, `HGETALL` [NS-T01, p. 25] [NS-T01, p. 26] [NS-T01, p. 27] |
| Set | Colección sin orden ni repetidos. | `SADD`, `SISMEMBER`, `SCARD` [NS-T01, p. 28] [NS-T01, p. 29] [NS-T01, p. 30] |
| Sorted set | Strings ordenados por un segundo valor (*score*). | `ZADD`, `ZRANGEBYSCORE ... WITHSCORES` [NS-T01, p. 31] [NS-T01, p. 32] |
| List | Lista enlazada de strings; sirve como cola. | `LPUSH`, `RPOP` [NS-T01, p. 33] [NS-T01, p. 34] |

Las claves son strings independientes entre sí; se suele usar `:` o `/` para dar sensación de jerarquía, como en `pc:1`. [NS-T01, p. 22]

**Pub/sub en Redis.** No es un tipo, pero Redis ofrece canales con `SUBSCRIBE`, `PUBLISH` y `UNSUBSCRIBE`. [NS-T01, p. 35] Un cliente puede suscribirse a varios canales, incluso por patrón, y bloquea una conexión para todas sus suscripciones. Es *fire and forget*, con semántica **at-most-once**, y no comparte el *keyspace* con el key/value store; para una semántica más robusta se pueden usar Streams. [NS-T01, p. 36] Comparar con el pub/sub persistente de Kafka en [Procesamiento distribuido y streaming](procesamiento-distribuido-y-streaming.md#apache-kafka).

## Almacenamiento columnar

Una base columnar está optimizada para leer columnas en lugar de filas. Su uso principal son las queries analíticas: se leen sólo las columnas necesarias en vez de hacer un *full scan*, lo que reduce mucho el I/O; los datos de cada archivo son más homogéneos y se comprimen mejor; y se diseña para escalar horizontalmente en hardware barato. [NS-T01, p. 38]

En una tabla de 3 filas y 3 columnas, una base por filas guarda conceptualmente `A1 B1 C1 A2 B2 C2 A3 B3 C3`, y una columnar guarda `A1 A2 A3 B1 B2 B3 C1 C2 C3`, probablemente con cada columna en un archivo o directorio separado. [NS-T01, p. 39] (verificado visualmente)

Este es el modelo que conviene a las queries de agregación que la unidad de sistemas distribuidos señalaba como problema de la RDBMS (**inferencia** que conecta [Problema 2: BI](sistemas-distribuidos-y-big-data.md#problema-2-bi-y-consultas-analíticas) con [NS-T01, p. 38]).

### HBase

Apache HBase es una base no relacional, columnar, distribuida, escalable, consistente, de baja latencia y con acceso aleatorio, construida sobre Hadoop. Se basa en el paper de **BigTable** de Google (un mapa múltiple, persistente y distribuido) y aporta funcionalidad NoSQL sobre Hadoop. [NS-T01, p. 42] Es la respuesta al acceso aleatorio ineficiente de HDFS que ya mencionaba la unidad de almacenamiento. [HZ-T01, p. 23]

**Modelo de datos.** Las tablas son mapas de filas. Cada fila tiene una *primary key* y un conjunto de **familias de columnas** definidas en el esquema; las columnas dentro de cada familia se agregan dinámicamente. Cada celda (fila y columna) es un `byte[]` con timestamp, y los `NULL` no ocupan espacio. [NS-T01, p. 43] El ejemplo crea una tabla `empl` con familias `personal data` y `professional data` y opera con `put`, `get` y `delete`. [NS-T01, p. 44]

**Componentes y escritura.** Una tabla se compone de una o más **regiones**. Un *RegionServer* puede tener varias, y las regiones se ubican junto a los Data Nodes de HDFS para conservar la localidad de los datos. Escribir en una región involucra tres elementos: [NS-T01, p. 45]

1. **HLog:** un *write-ahead log* secuencial e inmutable.
2. **MemStore:** un LSM Tree en memoria con las últimas inserciones.
3. **HFiles:** archivos *append-only* e inmutables generados cuando el MemStore supera cierto tamaño; si se acumulan demasiados en una región, una **compactación** los reduce.

**Lectura y borrado.** La lectura busca primero en el MemStore, después en el *block cache* del RegionServer (un cache LRU de filas) y por último en los HFiles. Borrar escribe un **tombstone** en el MemStore: la lectura lo encuentra y responde que el registro no existe. La eliminación física ocurre en la compactación. [NS-T01, p. 46]

| Ventajas | Desventajas |
|---|---|
| Lecturas y escrituras consistentes. | Sin SQL (Apache Phoenix lo agrega). |
| *Sharding* automático. | Sin transacciones. |
| *Failover* de RegionServers y compactación automáticos. | Requiere un cluster de Hadoop y otro de Zookeeper. |
| Integración con HDFS y soporte de MapReduce. | Tiende a generar *hot spots* si no se maneja con cuidado. |
| Cliente Java y APIs Thrift/REST. | |

Fuente: [NS-T01, p. 47]

### Cassandra

Cassandra se desarrolló en Facebook. Toma el modelo de datos del paper de BigTable de Google y las características de distribución de un paper de Amazon que la lámina llama "DynamoDB paper"; es proyecto Apache *top level* desde 2010. [NS-T01, p. 50] (verificado visualmente) El título de esa lámina ("What is NoSQL?") y el nombre del paper están registrados en [Dudas y conflictos](../dudas-y-conflictos.md).

Características: [NS-T01, p. 51]

- **Descentralizada:** todos los nodos tienen el mismo rol, sin *single point of failure*.
- **Escalabilidad lineal:** la capacidad de lectura y escritura crece linealmente con los nodos.
- **Consistencia configurable** (*tunable consistency*).
- Replicación entre varios datacenters, con soporte comercial de DataStax (DSE).

**Particionado.** Los nodos forman un anillo. El cliente envía la escritura a un nodo que actúa como **coordinador**; con un *keyspace* de factor de replicación 3, el dato se guarda en tres nodos consecutivos del anillo (R1, R2, R3). [NS-T01, p. 53] (verificado visualmente) Una lámina previa muestra la replicación de un dato primario hacia copias en dos regiones (*West* y *East*). [NS-T01, p. 52] (verificado visualmente)

**Niveles de consistencia** (cuántas réplicas deben confirmar con ACK): `ALL` (todas), `QUORUM` (más del 51 %), `LOCAL_QUORUM` (más del 51 % en el datacenter), `EACH_QUORUM` (más del 51 % en cada datacenter), `ONE`, `TWO`, `THREE` y `LOCAL_ONE` (una dentro del datacenter). [NS-T01, p. 54] El umbral "más del 51 %" se discute en [Dudas y conflictos](../dudas-y-conflictos.md).

**Gossip.** Una vez por segundo, cada nodo intercambia con hasta tres nodos su estado y lo que sabe de los demás. Los mensajes llevan versión para saber cuál es el más reciente. [NS-T01, p. 55]

**CQL.** El ejemplo crea un *keyspace* con `SimpleStrategy` y `replication_factor` 3, y una tabla con `PRIMARY KEY(deviceID, TIME)`. No hay *joins*, `LIKE`, subconsultas ni agregaciones, y el `WHERE` sólo admite campos de la *primary key*, salvo con `ALLOW FILTERING`. [NS-T01, p. 56]

**Modelo de datos guiado por consultas.** Como el `WHERE` sólo puede usar la *primary key*, se recomienda definir **una tabla por consulta**, aunque eso duplique información. El ejemplo tiene `comments_by_video` con `PRIMARY KEY((video_title), comment_id)` y `comments_by_user` con `PRIMARY KEY((user_login), comment_id)`. [NS-T01, p. 57] [NS-T01, p. 58] (verificado visualmente)

| Parte de la *primary key* | Rol |
|---|---|
| *Partition key* (entre los paréntesis internos) | Define qué nodo es dueño de la partición y cuáles tienen réplicas. Las queries deben incluirla en el `WHERE`, buscando por igualdad. [NS-T01, p. 59] [NS-T01, p. 60] [NS-T01, p. 61] |
| *Clustering column* | Segundo nivel de direccionamiento en disco. Se usa para rangos (`>`, `<`) y orden; es opcional en la query, pero hay que respetar el orden de definición. [NS-T01, p. 59] [NS-T01, p. 62] |

Ambas partes pueden ser compuestas, y la estructura de la *primary key* funciona como "índice físico" en el disco de cada nodo. [NS-T01, p. 59] [NS-T01, p. 60]

## Stores orientados a documentos

Son key-value stores cuyo valor es un **documento** (un objeto complejo). La diferencia principal es que el valor **no es opaco**: se puede filtrar y actualizar por sus componentes. Los documentos no necesitan cumplir un esquema, lo que los vuelve adecuados para información semiestructurada. [NS-T01, p. 65]

Beneficios: cada documento es una unidad independiente y completa, contigua y desnormalizada en disco, fácil de leer; la aplicación no necesita traducir objetos a tablas; y los datos no estructurados se escriben fácilmente. [NS-T01, p. 66]

### MongoDB

MongoDB es open source y ofrece alta performance, alta disponibilidad y escalamiento automático. [NS-T01, p. 68] Sus características son persistencia de alta performance; un lenguaje de consulta rico (CRUD, agregaciones, búsqueda de texto y geoespacial); alta disponibilidad con *replica sets* (*failover* automático y redundancia); escalabilidad horizontal incorporada; y varios motores de almacenamiento, como WiredTiger y MMAPv1. [NS-T01, p. 69]

- Los documentos son pares clave-valor presentados como JSON; en realidad son **BSON**. [NS-T01, p. 70] Se guardan en **colecciones** (similares a tablas), que se agrupan en bases de datos. [NS-T01, p. 71]
- CRUD: `insert`, `update`, `remove`, `drop`, `createIndex` y `dropDatabase`. [NS-T01, p. 72] Los ejemplos usan `insertOne`, `updateOne` con `$set` y `$currentDate`, y `deleteMany`. [NS-T01, p. 73]
- `find` recibe un documento con el criterio de *match*. [NS-T01, p. 74] Los ejemplos combinan igualdad, `$lt`, `$or` y expresiones regulares. [NS-T01, p. 75]
- `aggregate` recibe un **pipeline** de etapas que se ejecutan en orden; el ejemplo encadena `$match`, `$project` y `$group`. [NS-T01, p. 76]

## Bases de grafos

Guardan la información como nodos y aristas. Cada nodo representa una entidad con clave única, aristas de entrada y de salida, y propiedades clave-valor. Cada arista tiene clave única, nodo de origen, nodo de destino y sus propias propiedades. [NS-T01, p. 79] La lámina siguiente muestra el modelo de grafo de propiedades etiquetado: nodos `Person`/`Author` y `Book` unidos por relaciones `WROTE` y `PURCHASED`, esta última con fecha. [NS-T01, p. 80] (verificado visualmente) El ejemplo de consulta usa `MATCH` en la sintaxis de Cypher para encontrar conocidos en común. [NS-T01, p. 81]

## Búsqueda como NoSQL

Estos productos usan **Apache Lucene** como núcleo y estructura de datos, con una API más intuitiva sobre **índices invertidos**. Los principales son Elasticsearch y SolrCloud. Elasticsearch se diseñó para ser muy escalable y altamente disponible, ofrece una API REST y acceso directo para frameworks de procesamiento como Hadoop o Spark, y usa JSON con esquemas flexibles. [NS-T01, p. 83]

Elasticsearch es un motor open source de búsqueda *full-text* y de agregaciones analíticas que guarda, busca y analiza grandes volúmenes casi en tiempo real. Es una base distribuida, *multitenant*, con interfaz HTTP (REST) y documentos JSON. [NS-T01, p. 85] Los ejemplos muestran la definición de un *mapping* (`PUT /shakespeare`), una query `bool` con `must` y `must_not`, y una agregación `terms` anidada con `avg`. [NS-T01, p. 86] [NS-T01, p. 87] [NS-T01, p. 88]

## Conclusiones de la cátedra

- Los stores NoSQL nacieron para grandes volúmenes de datos **operacionales** y hoy también se usan para grandes volúmenes **analíticos**.
- La forma de guardar los datos difiere de SQL y depende mucho de las queries que se quieran hacer.
- Son "más simples" en funcionalidad, y eso los hace más fáciles de escalar.
- Con big data, el *one size fits all* de la RDBMS dejó de valer: es la era de la **persistencia políglota**, con varias bases en un mismo sistema, una por caso de uso.
- Con muchos stores en una empresa hace falta una capa de abstracción lógica que algunos llaman *Logical Datawarehouse*.

Fuente: [NS-T01, p. 89]

## Vínculos

- Hazelcast se presenta como un grid de datos en memoria que también puede funcionar como NoSQL en memoria: [Hazelcast](hazelcast-cluster-y-estructuras.md#modelo-de-datos). [HZ-T01, p. 28]
- HBase y Hive forman parte del ecosistema Hadoop descrito en [Procesamiento distribuido y streaming](procesamiento-distribuido-y-streaming.md#ecosistema-hadoop). [PD-T01, p. 10]
