# Apunte 7: almacenamiento distribuido y HDFS

> **Para qué sirve este apunte.** Presenta los conceptos que reaparecen en Hazelcast, NoSQL y Kafka: **particionado**, **replicación**, **consistencia**, **elasticidad** y **tolerancia a fallos**. Es de los temas más preguntados en el final: consistencia eventual y elasticidad aparecen en casi todos los exámenes. Cierra con HDFS, el file system distribuido de Hadoop.
>
> Requisito: [apunte 6](06-sistemas-distribuidos-y-big-data.md). Fuente: primera parte de [HZ-T01].

## 1. El problema

El almacenamiento distribuido resuelve guardar información que **por su volumen no entra en un nodo servidor**, ya sea porque un elemento solo no entra o porque la suma de los elementos supera la capacidad de los nodos. [HZ-T01, p. 2] Se habla de "elementos" porque se distribuyen cosas distintas: hay stores distribuidos que son **file systems**, **bases de datos** o **colecciones de objetos**. [HZ-T01, p. 3]

Para fijar ideas, pensá en un `Map<String, Cliente>` con mil millones de clientes y cuatro máquinas.

## 2. Particionado: repartir los datos

Lo más lógico con varios nodos es **dividir la tarea de almacenar** entre ellos: **particionar** la información. Los datos se dividen en particiones y cada nodo guarda algunas. [HZ-T01, p. 4]

```
          Partición 1  Partición 2  Partición 3  Partición 4  Partición 5  Partición 6
Nodo A:   P1, P4
Nodo B:   P2, P5
Nodo C:   P3, P6
```

**A favor:** una buena partición hace las escrituras más rápidas y eficientes, y el *lookup* (encontrar un dato) más rápido. [HZ-T01, p. 5]

**En contra:** [HZ-T01, p. 5]

- hay que **coordinar** el cluster para saber dónde está cada partición y a qué partición va cada valor;
- con una mala estrategia los datos quedan **sesgados** en pocos servidores, que se sobrecargan.

> **Ejemplo de sesgo** *(inferencia)*: particionar clientes por la inicial del apellido manda muchísimos más datos a la "G" que a la "X". Por eso se suele usar un *hash* de la clave, que reparte de forma pareja. Hazelcast hace `hash(clave) % 271` ([apunte 8](08-hazelcast.md#3-particiones-y-réplicas)).

## 3. Replicación: no perder datos

Con **una sola copia** de cada partición, si se cae un nodo sus particiones dejan de existir. La solución es tener **varias copias de cada partición** en nodos distintos: **replicar**. [HZ-T01, p. 6]

```
Nodo A:   P1, P4  | réplicas de P6, P2
Nodo B:   P2, P5  | réplicas de P4, P3
Nodo C:   P3, P6  | réplicas de P1, P5
```

Si cae B, P2 sobrevive en A y P5 en C. La cantidad de réplicas puede ser más de una, según las necesidades. [HZ-T01, p. 6]

> **El propósito de replicar es la tolerancia a fallos** (no perder datos ante la caída de un nodo). No es "verificar la consistencia": al contrario, la consistencia es el **costo** que aparece al tener varias copias. [HZ-T01, p. 6] [HZ-T01, p. 7] Es un error de una respuesta de final. [FN-X05]

## 4. Consistencia: ¿cuándo está escrito un dato?

Con varias copias hay que decidir **cuándo se considera escrito un dato** (y cuándo puede leerse). Opciones: [HZ-T01, p. 7]

1. cuando se escribió en la **partición principal**;
2. cuando está escrita la partición **y al menos una réplica**;
3. cuando están escritas **todas las réplicas**.

Y otra decisión: **¿se puede leer o escribir en las réplicas?** [HZ-T01, p. 7]

Todas son válidas según el sistema: si se necesita mucha capacidad de lectura **y** datos consistentes (similar a ACID), la opción 3; si no, 1 y 2 son válidas. [HZ-T01, p. 8]

### Los dos parámetros

[HZ-T01, p. 9]

- **Consistencia en escritura:** cuántas copias tienen que confirmar la escritura antes de avisarle al cliente que terminó.
- **Consistencia en lectura:** cuántas copias tienen que reportar el mismo valor antes de devolverlo como cierto. (La lámina dice "particiones"; por contexto son las copias de una partición.)

### El trade-off que hay que saber explicar

Pregunta de final: *¿cómo afecta el factor de replicación a la latencia y a la consistencia?* [FN-X04]

| Si la escritura espera… | Latencia | Consistencia | Riesgo |
|---|---|---|---|
| sólo a la principal (opción 1) | baja | baja: una lectura en una réplica puede ver un dato viejo | si la principal cae antes de replicar, se pierde un dato que el cliente cree escrito *(inferencia)* |
| a la principal y una réplica (2) | media | media | |
| a todas (3) | alta: la escritura es tan lenta como la réplica más lenta | alta | |

Más réplicas: más tolerancia a fallos, pero más copias que mantener coherentes. Con menos réplicas la distribución es más rápida, pero aumenta el riesgo de perder datos. [NS-T01, p. 9] Las réplicas **sincrónicas** son más lentas que las **asincrónicas**, que sólo garantizan consistencia eventual. [HZ-T01, p. 39] [HZ-T01, p. 43] En Cassandra este mismo dial es el *consistency level* de cada operación ([apunte 11](11-nosql.md)). [NS-T01, p. 54]

> **Error típico: mezclar dos parámetros.** Una respuesta de alumno dice que subir el factor de replicación sube la latencia "ya que más nodos deben confirmar la operación". [FN-X06] El **factor de replicación** fija **cuántas copias** se guardan [NS-T01, p. 53]; **cuántas tienen que confirmar** antes de responder es la consistencia en escritura (en Cassandra, el nivel de consistencia de cada operación). [HZ-T01, p. 9] [NS-T01, p. 54] Con más copias pero confirmando sólo una, la escritura no se hace más lenta: lo que crece es el trabajo de mantener las copias coherentes y la tolerancia a fallos *(inferencia)*. En la respuesta, separar los dos efectos.

## 5. Modelos de consistencia

Un **modelo de consistencia** es un conjunto de reglas de lectura y escritura que, si el programador las sigue, garantizan que sus lecturas serán consistentes con las escrituras. Se usan en stores distribuidos y en memoria distribuida compartida (DSM). [HZ-T01, p. 10] Los dos más comunes en store distribuido: [HZ-T01, p. 11] [HZ-T01, p. 12]

**Consistencia estricta.** El modelo **ideal**: toda escritura está **inmediatamente** disponible para lectura para todos, y se respeta el **orden global** de las operaciones.

**Consistencia eventual.** Después de una escritura, **si no hay escrituras nuevas**, pasado cierto tiempo todas las lecturas reflejarán el valor escrito.

> **Cómo responder "¿qué es la consistencia eventual?"** (la pregunta más repetida después de *split brain*) [FN-X01] [FN-X02, p. 9] [FN-X03] [FN-X05]
>
> 1. Puede pasar que una lectura en una réplica devuelva un valor **desactualizado** (*stale*), porque la escritura todavía no se propagó.
> 2. Pero si dejan de llegar escrituras sobre ese dato, **eventualmente todas las réplicas convergen** al último valor escrito y todas las lecturas lo devuelven.
> 3. **No hay un plazo garantizado**: "eventualmente" no es "en un delta de tiempo definido" (error de una respuesta de alumno). [FN-X05]
> 4. Contraste: la estricta, donde la escritura es visible al instante para todos.
> 5. Por qué se acepta: a cambio se gana disponibilidad y latencia (CAP, [apunte 11](11-nosql.md#2-el-teorema-cap)). [NS-T01, p. 8]

## 6. Elasticidad y tolerancia a fallos

**Elasticidad** es la capacidad de un cluster de **modificar la cantidad de nodos** que lo componen, de modo que participen de la operación **sin que el cluster quede completamente offline**. En un cluster de storage, al agregar un nodo el cluster tiene que: [HZ-T01, p. 13]

1. **detectar** al nodo nuevo;
2. **asignarle particiones** primarias y de backup;
3. **coordinar la transferencia** de esas particiones;
4. **marcarlo disponible** para seguir operando.

**Tolerancia a fallos:** si un nodo se cae, sus particiones (primarias y de backup) se tienen que **reasignar**. Eso requiere coordinación; en general hay un nodo **master o coordinador**, con más o menos redundancia. Lo que cambia entre diseños es si el master es un **nodo especial** o si **cualquier nodo puede asumir el rol**. [HZ-T01, p. 14] HDFS es del primer tipo (Name Node); Hazelcast, del segundo (el coordinador es el miembro más antiguo).

> **Pregunta de final:** *¿cómo se implementa tolerancia a fallos ante la pérdida de datos en un store distribuido?* Replicando: cada partición tiene copias en otros nodos; si un nodo cae, una réplica pasa a ser la principal y se crean réplicas nuevas para volver al factor configurado. [FN-X02, p. 9] [HZ-T01, p. 6] [HZ-T01, p. 14]

## 7. HDFS

### Hadoop

Hadoop tiene tres componentes: [HZ-T01, p. 16]

| HDFS | Hadoop MapReduce | YARN |
|---|---|---|
| File system distribuido. | Framework de procesamiento distribuido ([apunte 9](09-mapreduce.md)). | Framework de manejo de recursos y tareas distribuidas. |

### Características de HDFS

[HZ-T01, p. 17]

- Modelado a partir del paper de **Google File System**.
- Optimizado para ***high throughput***: rinde mejor leyendo y escribiendo **archivos muy grandes** (gigas o más).
- **Bloques muy grandes.**
- **Replicación** para tolerancia a fallos.
- Pensado para ***commodity hardware*** (sin RAID, NFS, etc.).

### Arquitectura

| Pieza | Qué hace |
|---|---|
| **Bloque** | Unidad en que se parte un archivo: **128 MB por defecto**, configurable. Cada bloque se replica en varios nodos (cantidad configurable). Un archivo menor que un bloque ocupa sólo su tamaño real. Tener tamaño máximo simplifica todo: un nodo siempre puede manejar un bloque. [HZ-T01, p. 19] |
| **Name Node** | El "índice": administra el *namespace* y el acceso de clientes; guarda la metadata de carpetas y archivos (permisos, tamaños, ubicaciones); sabe qué bloques forman cada archivo y el estado de los Data Nodes; responde búsquedas y escrituras de bloques. [HZ-T01, p. 20] Persiste su estado con una **FsImage** (snapshot periódico) más un ***transaction log*** con las escrituras posteriores. [HZ-T01, p. 21] |
| **Data Node** | Guarda los bloques. Se reporta al Name Node periódicamente (**cada 3 s** por defecto) para decir que sigue vivo y qué bloques tiene. Se comunica con otros Data Nodes para replicar. [HZ-T01, p. 22] |

Leer un archivo, entonces *(inferencia sobre la arquitectura)*: el cliente le pregunta al Name Node qué bloques lo forman y dónde están, y lee los bloques directamente de los Data Nodes.

### Problemas de HDFS

[HZ-T01, p. 23]

1. **El Name Node es un SPOF** (*single point of failure*). HDFS 2.x lo mitigó con "federación"; 3.x lo resolvió con alta disponibilidad (HA).
2. **Acceso aleatorio ineficiente:** está optimizado para leer bloques enteros, no un byte en el medio. Para eso se crearon bases como **HBase** sobre HDFS ([apunte 11](11-nosql.md)).
3. **Muchos archivos chicos degradan la performance** (cada uno es metadata en el Name Node): conviene combinarlos o particionar de otra forma.

### Uso

`hadoop fs -<comando> <args>`, con comandos parecidos a los de Unix: `-get`, `-put`, `-cp`, `-mv`, `-mkdir`, `-ls`, `-rm`, `-rmdir`, `-tail`, `-getmerge`. [HZ-T01, p. 24]

## 8. Autoevaluación

<details><summary>1. ¿Qué dos problemas trae particionar?</summary>

Coordinar dónde está cada partición y a cuál va cada valor; y el riesgo de sesgo, si la estrategia concentra datos en pocos nodos. [HZ-T01, p. 5]
</details>

<details><summary>2. ¿Para qué se replica?</summary>

Para tolerar fallos: si un nodo cae, sus particiones siguen existiendo en otros. [HZ-T01, p. 6]
</details>

<details><summary>3. Un sistema necesita muchas lecturas y datos consistentes, similar a ACID. ¿Cuándo considera escrito un dato?</summary>

Cuando están escritas todas las réplicas (opción 3). [HZ-T01, p. 8]
</details>

<details><summary>4. Definí consistencia eventual en dos oraciones.</summary>

Después de una escritura, una lectura puede devolver un valor viejo. Si no hay escrituras nuevas, pasado cierto tiempo, no acotado, todas las lecturas reflejan el último valor escrito. [HZ-T01, p. 11]
</details>

<details><summary>5. ¿Qué pasos implica agregar un nodo a un cluster elástico?</summary>

Detectarlo, asignarle particiones primarias y de backup, coordinar la transferencia y marcarlo disponible, sin dejar el cluster offline. [HZ-T01, p. 13]
</details>

<details><summary>6. ¿Por qué HDFS no es bueno con muchos archivos de 1 KB?</summary>

Está optimizado para archivos grandes y bloques grandes; muchos archivos chicos degradan la performance (cada uno es metadata que administra el Name Node). [HZ-T01, p. 17] [HZ-T01, p. 23]
</details>

<details><summary>7. ¿Qué es la FsImage?</summary>

Un snapshot periódico del estado del file system que persiste el Name Node; las escrituras posteriores van al transaction log hasta el próximo snapshot. [HZ-T01, p. 21]
</details>

## Para seguir

- Resumen compacto: [Almacenamiento distribuido y HDFS](../temas/almacenamiento-distribuido-y-hdfs.md).
- Cómo lo implementa Hazelcast: [apunte 8](08-hazelcast.md).
