# Apunte 11: NoSQL

> **Para qué sirve este apunte.** Recorre las familias de bases NoSQL: qué resignan respecto de una RDBMS, qué ganan y para qué consultas sirve cada una. En el final aparecen **CAP**, **para qué consultas son eficientes las bases columnares** (tres fuentes) y preguntas sobre **Cassandra** y **Redis**.
>
> Requisitos: [apunte 6](06-sistemas-distribuidos-y-big-data.md) (por qué la RDBMS no alcanza) y [apunte 7](07-almacenamiento-distribuido.md) (particionado, replicación y consistencia). Fuente: [NS-T01].

## 1. Qué es NoSQL

No hay una definición exacta. En mayor o menor medida, un sistema NoSQL: [NS-T01, p. 4]

- **no usa el modelo relacional** para guardar ni **SQL** para consultar;
- **no fuerza un esquema**: distintos valores pueden tener campos distintos;
- corre en **clusters de hardware barato** y **escala horizontalmente por diseño**;
- **elige otras propiedades en lugar de ACID**.

Ataca la escalabilidad con una o más de estas estrategias: relajar (o eliminar) el esquema, relajar ACID, usar **índices acordes al tipo de operación** (por ejemplo, para escritura) y escalar horizontalmente. **Cada store elige qué resignar** según el problema que quiere resolver. [NS-T01, p. 5] El diagnóstico sobre la RDBMS es el del [apunte 6](06-sistemas-distribuidos-y-big-data.md#2-problema-1-el-sistema-crece). [NS-T01, p. 6]

## 2. El teorema CAP

| Propiedad | Definición de la cátedra |
|---|---|
| **C**onsistency | Todos los nodos devuelven el último dato escrito. |
| **A**vailability | Todo request se responde inmediatamente (puede ser con error). |
| **P**artition tolerance | El sistema sigue funcionando aunque esté particionado y algún nodo falle o pierda información. |

[NS-T01, p. 8]

**El teorema:** no se pueden tener las tres; hay que elegir dos. Como estas herramientas **escalan horizontalmente**, hay red entre nodos y la tolerancia a particiones **es obligatoria**: la elección real es **entre consistencia y disponibilidad**. En general (no siempre) las NoSQL eligen **disponibilidad** y aplican **consistencia eventual**. [NS-T01, p. 8]

Intuición *(inferencia)*: si la red parte el cluster en dos (como en el *split brain* del [apunte 8](08-hazelcast.md#5-split-brain)), un nodo que recibe una lectura tiene dos opciones. O **responde** con lo que tiene, aunque quizás esté viejo (elige A), o **se niega** hasta poder confirmar con los demás (elige C).

> La lámina define disponibilidad como "respuesta inmediata, aunque sea con error"; en la formulación habitual, en cambio, la respuesta no puede ser un error. Ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Consistencia eventual, otra vez

Dada una escritura, si no hay nuevas actualizaciones, **todas las réplicas coincidirán eventualmente** en el último valor escrito. La cantidad de réplicas afecta la velocidad: **con menos réplicas la distribución es más rápida, pero el riesgo de perder datos es mayor**. [NS-T01, p. 9] (Desarrollo completo en el [apunte 7](07-almacenamiento-distribuido.md#5-modelos-de-consistencia).)

## 3. Cómo indexan: B+ Tree frente a LSM Tree

| B+ Tree | LSM Tree (*log-structured merge-tree*) |
|---|---|
| Índice de las bases **tradicionales**. | Índice de las bases estilo **BigTable**. |
| Organiza los datos para **leer** eficientemente del disco. | Mantiene **dos estructuras**, cada una optimizada para su medio: en general una **en memoria** y otra **en disco**. |
| **Muchos accesos a disco al escribir.** | Orientado a **cargas de escritura altas**. |
| | Las **lecturas pagan una penalidad**: hay que mirar las dos estructuras (los *Bloom filters* ayudan). |

[NS-T01, p. 11]

Intuición *(conocimiento general)*: el LSM escribe primero en memoria (rapidísimo) y cada tanto vuelca a disco archivos ordenados de una sola vez, en forma secuencial. Escribir es barato; leer obliga a buscar en memoria y en varios archivos. HBase es un ejemplo concreto ([sección 5](#hbase)).

## 4. Las familias

| Tipo | Ejemplos |
|---|---|
| Key-value | Redis, CouchDB |
| Columnar | HBase, Cassandra, DynamoDB |
| Documentos | MongoDB |
| Grafos | Neo4j |
| Búsqueda | Elasticsearch, SolrCloud |

[NS-T01, p. 10] [NS-T01, p. 83]

### Key-value stores

La base "más simple": un **vector asociativo** (mapa o diccionario), donde cada registro es un par clave-valor. La clave suele ser un string arbitrario (nombre de archivo, URI, hash, UUID); el valor, cualquier cosa, normalmente un BLOB **sin esquema**. [NS-T01, p. 13]

- Como todo se busca por clave, no hace falta indexar. A cambio, **el valor es opaco**: no se puede filtrar ni buscar por su contenido. [NS-T01, p. 13]
- En general **no hay lenguaje de consulta**: sólo `put`, `del` y `get(key)`. Sin índices complejos (el de claves ni siquiera está en memoria; suele apoyarse en el file system), son **rápidos para escribir y fáciles de usar**. [NS-T01, p. 14]

### Redis

Motor **en memoria** basado en tablas de hash clave/valor. [NS-T01, p. 16] Estar en memoria lo hace más rápido, pero se puede perder la información; se puede activar persistencia a disco, con sus costos. [NS-T01, p. 18] Usos: caches, sesiones de usuario, carritos, contadores y estadísticas, locks y estados. [NS-T01, p. 20]

**Lo que lo distingue de un key-value clásico:** permite **tipar los valores** y operar con su semántica: string, hash, list, set, sorted set, bitmap, bitfield, geoespacial, HyperLogLog y stream. [NS-T01, p. 19] O sea, en Redis el valor **deja de ser opaco**.

```
SET pc:1 "Lenovo"            GET pc:1            DEL pc:1          # string
SET k v NX | XX | EX 60      # sólo si no existe | sólo si existe | expira en 60 s
INCR visitas    INCRBY visitas 10                                   # contador
HSET user:1 name "Ana" age 30    HGET user:1 name    HGETALL user:1 # hash
SADD tags java    SISMEMBER tags java    SCARD tags                 # set
ZADD ranking 100 ana    ZRANGEBYSCORE ranking 50 200 WITHSCORES     # sorted set
LPUSH cola tarea    RPOP cola                                       # list como cola
```

[NS-T01, p. 21] [NS-T01, p. 23] [NS-T01, p. 24] [NS-T01, p. 25] [NS-T01, p. 28] [NS-T01, p. 31] [NS-T01, p. 33] Las claves son independientes; `:` o `/` sólo dan sensación de jerarquía (`pc:1`). [NS-T01, p. 22]

**Pub/sub en Redis:** canales con `SUBSCRIBE`, `PUBLISH` y `UNSUBSCRIBE`. Es ***fire and forget***, con semántica ***at-most-once*** (si nadie escucha, el mensaje se pierde), y no comparte el *keyspace* con los datos; para algo más robusto están los Streams. [NS-T01, p. 35] [NS-T01, p. 36] Compará con Kafka, que **persiste** los mensajes ([apunte 12](12-procesamiento-distribuido-y-streaming.md#6-kafka)).

## 5. Almacenamiento columnar

Una base columnar está **optimizada para leer columnas** en lugar de filas. [NS-T01, p. 38]

Tabla de 3 filas × 3 columnas (A, B, C): [NS-T01, p. 39]

```
Por filas:    A1 B1 C1 | A2 B2 C2 | A3 B3 C3
Columnar:     A1 A2 A3 | B1 B2 B3 | C1 C2 C3     (probablemente un archivo por columna)
```

> **Pregunta de final: ¿para qué consultas son muy eficientes las bases columnares?** [FN-X01] [FN-X02, p. 16] [FN-X03]
>
> Para **consultas analíticas o de agregación** (sumas, promedios, conteos por dimensión) que usan **pocas columnas de muchas filas**. Porque: [NS-T01, p. 38]
>
> - **leen sólo las columnas que necesita la consulta**, en lugar de un *full scan* de filas completas: mucho menos I/O y menos datos que levantar;
> - los datos de cada columna son **homogéneos** (mismo tipo), así que **se comprimen mejor**;
> - se diseñan para escalar horizontalmente en hardware barato.
>
> Ejemplo *(inferencia)*: `SELECT AVG(monto) FROM ventas` sobre una tabla de 50 columnas lee 1 columna en lugar de 50. Es la respuesta al "Problema 2: BI" del [apunte 6](06-sistemas-distribuidos-y-big-data.md#3-problema-2-bi-y-consultas-analíticas). En cambio, son malas para leer o escribir **un registro completo**, que está repartido en muchos archivos *(conocimiento general)*.

### HBase

Base **no relacional, columnar, distribuida, escalable, consistente**, de baja latencia y con **acceso aleatorio**, construida **sobre Hadoop**. Se basa en el paper de **BigTable** de Google (un mapa múltiple, persistente y distribuido) y trae funcionalidad NoSQL a Hadoop. [NS-T01, p. 42] Resuelve justamente el acceso aleatorio ineficiente de HDFS ([apunte 7](07-almacenamiento-distribuido.md#problemas-de-hdfs)). [HZ-T01, p. 23]

**Modelo:** las tablas son mapas de filas. Cada fila tiene una *primary key* y **familias de columnas** definidas en el esquema; las **columnas** dentro de cada familia se agregan **dinámicamente**. Cada celda es un `byte[]` con timestamp, y los `NULL` no ocupan espacio. [NS-T01, p. 43]

**Arquitectura y escritura:** una tabla se divide en **regiones**, que viven en *RegionServers* ubicados junto a los Data Nodes de HDFS (localidad). Escribir involucra: [NS-T01, p. 45]

1. **HLog**: *write-ahead log* secuencial e inmutable (para no perder nada si se cae);
2. **MemStore**: un **LSM Tree en memoria** con lo último insertado;
3. **HFiles**: archivos inmutables, *append-only*, que se generan cuando el MemStore crece; si se acumulan, una **compactación** los reduce.

**Lectura:** MemStore → *block cache* (cache LRU) → HFiles. **Borrado:** se escribe un ***tombstone***; la eliminación física ocurre en la compactación. [NS-T01, p. 46]

| Ventajas | Desventajas |
|---|---|
| Lecturas y escrituras **consistentes**; *sharding*, *failover* y compactación automáticos; integración con HDFS y MapReduce. | Sin SQL (lo agrega Apache Phoenix); sin transacciones; necesita clusters de Hadoop y Zookeeper; propensa a *hot spots*. |

[NS-T01, p. 47]

### Cassandra

Desarrollada en Facebook, con el modelo de datos de **BigTable** y la distribución del paper de **Dynamo** de Amazon (la lámina dice "DynamoDB paper", ver [Dudas y conflictos](../dudas-y-conflictos.md)); proyecto Apache desde 2010. [NS-T01, p. 50] Características: [NS-T01, p. 51]

- **Descentralizada:** todos los nodos tienen el mismo rol, **sin SPOF**.
- **Escalabilidad lineal:** la capacidad de lectura y escritura crece linealmente con los nodos.
- **Consistencia configurable** (*tunable consistency*).
- Replicación entre datacenters.

**Particionado y replicación:** los nodos forman un **anillo**. El cliente escribe en **cualquier** nodo, que actúa como **coordinador**; el dato se guarda en tantos **nodos consecutivos del anillo** como diga el **factor de replicación** del *keyspace* (con RF = 3, en R1, R2 y R3). [NS-T01, p. 53] (verificado visualmente)

**Niveles de consistencia** (cuántas réplicas deben dar ACK), elegidos **por operación**: [NS-T01, p. 54]

| Nivel | Réplicas que confirman |
|---|---|
| `ONE`, `TWO`, `THREE` | 1, 2 o 3 |
| `QUORUM` | La mayoría (la lámina dice "> 51 %"; ver [Dudas y conflictos](../dudas-y-conflictos.md)) |
| `LOCAL_QUORUM` / `EACH_QUORUM` | Mayoría en el datacenter local / en cada datacenter |
| `LOCAL_ONE` | 1 del datacenter local |
| `ALL` | Todas |

Es el dial latencia ↔ consistencia del [apunte 7](07-almacenamiento-distribuido.md#el-trade-off-que-hay-que-saber-explicar), pero elegido en cada consulta. *(Conocimiento general:)* si las réplicas que confirman la escritura más las que se consultan en la lectura superan el factor de replicación (W + R > RF, por ejemplo `QUORUM` + `QUORUM`), toda lectura toca al menos una réplica con el último valor.

**Gossip:** cada segundo, cada nodo intercambia con hasta tres nodos su estado y lo que sabe de los demás, con versiones para saber qué es más nuevo. [NS-T01, p. 55]

**CQL y modelado:** el lenguaje se parece a SQL, pero **no hay *joins*, `LIKE`, subconsultas ni agregaciones**, y **el `WHERE` sólo admite campos de la *primary key*** (salvo `ALLOW FILTERING`). [NS-T01, p. 56] Por eso **se diseña una tabla por consulta**, aunque se duplique información: [NS-T01, p. 57] [NS-T01, p. 58]

```sql
CREATE TABLE comments_by_video (video_title text, comment_id timeuuid, ...,
                                PRIMARY KEY ((video_title), comment_id));
CREATE TABLE comments_by_user  (user_login text,  comment_id timeuuid, ...,
                                PRIMARY KEY ((user_login), comment_id));
```

| Parte de la *primary key* | Rol |
|---|---|
| ***Partition key*** (paréntesis internos) | Decide **qué nodo** es dueño de la partición y cuáles tienen réplicas. La query **debe** incluirla, por **igualdad**. [NS-T01, p. 59] [NS-T01, p. 60] [NS-T01, p. 61] |
| ***Clustering column*** | Orden dentro de la partición, en disco. Permite **rangos** (`>`, `<`) y orden; es opcional en la query, respetando el orden de definición. [NS-T01, p. 59] [NS-T01, p. 62] |

Es el modelado **al revés** que en una RDBMS: no se parte de las entidades, se parte **de las consultas** *(inferencia)*.

## 6. Bases de documentos

Un key-value donde el valor es un **documento** (un objeto complejo). La diferencia clave: **el valor no es opaco**; se puede filtrar y actualizar por sus campos. Los documentos no necesitan cumplir un esquema: sirven para información **semiestructurada**. [NS-T01, p. 65] Cada documento es una unidad completa, contigua y desnormalizada en disco (fácil de leer), la aplicación no traduce objetos a tablas y los datos no estructurados se escriben fácil. [NS-T01, p. 66]

### MongoDB

Open source, alta performance, alta disponibilidad y escalamiento automático. [NS-T01, p. 68] Lenguaje de consulta rico (CRUD, agregaciones, texto, geoespacial), **replica sets** con *failover* automático y escalado horizontal incorporado. [NS-T01, p. 69]

- Documentos que parecen JSON pero son **BSON**; se guardan en **colecciones** (≈ tablas) dentro de bases. [NS-T01, p. 70] [NS-T01, p. 71]
- `find` recibe un documento con el criterio: `db.users.find({ age: { $lt: 30 }, $or: [ ... ] })`. [NS-T01, p. 74] [NS-T01, p. 75]
- `aggregate` recibe un **pipeline** de etapas en orden, como `$match` → `$project` → `$group`. [NS-T01, p. 76]

## 7. Bases de grafos

Guardan **nodos** (entidades con clave única, aristas de entrada y salida y propiedades) y **aristas** (con clave, origen, destino y propiedades propias). [NS-T01, p. 79] Ejemplo: `(Person)-[:WROTE]->(Book)`, `(Person)-[:PURCHASED {fecha}]->(Book)`. [NS-T01, p. 80] Se consultan por patrones, como con `MATCH` de Cypher para encontrar conocidos en común: navegar relaciones es la operación natural, no un *join*. [NS-T01, p. 81]

## 8. Búsqueda como NoSQL

Productos con **Apache Lucene** como núcleo, sobre **índices invertidos** (de cada término a los documentos que lo contienen): Elasticsearch y SolrCloud. [NS-T01, p. 83] **Elasticsearch** es un motor open source de búsqueda *full-text* y agregaciones analíticas, casi en tiempo real, distribuido, con API REST y documentos JSON. [NS-T01, p. 85]

## 9. Cómo elegir y conclusiones

| Necesito… | Familia *(inferencia)* |
|---|---|
| Buscar por clave muy rápido: cache, sesiones, contadores | Key-value (Redis) |
| Agregaciones sobre pocas columnas de muchísimas filas; escritura masiva | Columnar (HBase, Cassandra) |
| Objetos de estructura variable, consultados por sus campos | Documentos (MongoDB) |
| Recorrer relaciones | Grafos (Neo4j) |
| Búsqueda de texto | Elasticsearch |

Conclusiones de la cátedra: [NS-T01, p. 89]

- NoSQL nació para grandes volúmenes **operacionales** y hoy también se usa para **analíticos**.
- **Cómo se guardan los datos depende de las consultas** que se quieran hacer.
- Son "más simples" en funcionalidad, y por eso **más fáciles de escalar**.
- El *one size fits all* se terminó: es la era de la **persistencia políglota**, con varias bases en un mismo sistema, una por caso de uso.
- Con muchos stores hace falta una capa de abstracción lógica (*Logical Datawarehouse*).

## 10. Autoevaluación

<details><summary>1. ¿Por qué en CAP la elección real es entre C y A?</summary>

Porque un sistema que escala horizontalmente está repartido en red y tiene que tolerar particiones: P es obligatoria. [NS-T01, p. 8]
</details>

<details><summary>2. ¿Por qué un LSM Tree es bueno para escribir y peor para leer?</summary>

Escribe en una estructura en memoria y vuelca a disco aparte; leer exige consultar las dos estructuras (los Bloom filters reducen esa penalidad). [NS-T01, p. 11]
</details>

<details><summary>3. ¿En qué se diferencia Redis de un key-value genérico?</summary>

El valor de un key-value genérico es opaco; Redis tipa los valores (hash, list, set, sorted set…) y permite operar con esa semántica. [NS-T01, p. 13] [NS-T01, p. 19]
</details>

<details><summary>4. ¿Para qué consultas es eficiente una base columnar y por qué?</summary>

Para consultas analíticas o de agregación: lee sólo las columnas necesarias en lugar de un *full scan* (menos I/O) y comprime mejor porque cada columna es homogénea. [NS-T01, p. 38]
</details>

<details><summary>5. En HBase, ¿qué es un tombstone?</summary>

La marca que se escribe al borrar: la lectura la encuentra y responde que el registro no existe; la eliminación física ocurre en la compactación. [NS-T01, p. 46]
</details>

<details><summary>6. En Cassandra, ¿por qué se diseña una tabla por consulta?</summary>

Porque el `WHERE` sólo admite campos de la *primary key* (la *partition key* por igualdad, las *clustering columns* para rangos), y no hay joins: cada consulta necesita una tabla cuya clave le sirva. [NS-T01, p. 56] [NS-T01, p. 57] [NS-T01, p. 61]
</details>

<details><summary>7. Escribo con <code>ONE</code> y leo con <code>ONE</code> en Cassandra con RF = 3. ¿Puedo leer un valor viejo?</summary>

Sí: la escritura pudo confirmarse en una réplica y la lectura ir a otra que todavía no la recibió. Es consistencia eventual. Con `QUORUM` en ambas, no. [NS-T01, p. 54] *(el razonamiento de quórum es conocimiento general)*
</details>

<details><summary>8. En Cassandra, ¿qué decide el factor de replicación y qué decide el nivel de consistencia?</summary>

El factor de replicación, cuántas copias del dato se guardan (en nodos consecutivos del anillo). El nivel de consistencia, cuántas de esas réplicas tienen que confirmar cada operación. [NS-T01, p. 53] [NS-T01, p. 54]
</details>

<details><summary>9. ¿Qué diferencia un store de documentos de un key-value?</summary>

En el de documentos el valor no es opaco: se puede filtrar y actualizar por sus campos. [NS-T01, p. 65]
</details>

## Para seguir

- Resumen compacto con más detalle de comandos: [NoSQL](../temas/nosql.md).
