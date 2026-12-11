# Apunte 6: sistemas distribuidos, de la RDBMS al escalamiento horizontal

> **Para qué sirve este apunte.** Abre la segunda mitad de la materia. Cuenta **por qué** existen Hazelcast, MapReduce, NoSQL y Kafka: qué problemas aparecieron cuando el par "servidor + base relacional" dejó de alcanzar. Al terminarlo tenés que poder explicar los límites de la RDBMS, BI/OLAP/ETL, las 3 V de big data, las características y fallas de un sistema distribuido y las transparencias de RM-ODP.
>
> Fuente: [SD-T01]. Es teoría sin código: se estudia entendiendo la historia.

## 1. El punto de partida: cliente/servidor con RDBMS

Un sistema con sólo un cliente y un servidor es extremadamente raro. Lo normal es separar la persistencia, que como mínimo tiene **una base de datos** y **archivos de logs**. [SD-T01, p. 2] [SD-T01, p. 3]

Una **RDBMS** es un programa o servicio que crea, modifica y administra bases de datos relacionales. [SD-T01, p. 5] Durante décadas fue "la norma" porque trae mucho resuelto:

| Beneficio | En qué consiste |
|---|---|
| **Modelo relacional** | Tablas (relaciones) con filas (registros) y columnas (atributos); *primary key*, posiblemente compuesta; relaciones por *foreign keys*; *constraints* que validan unicidad y relaciones. [SD-T01, p. 6] |
| **Esquema** | Implementación física del modelo: tipos por atributo, *constraints*, optimizaciones de guardado e **índices** para buscar y filtrar. [SD-T01, p. 7] |
| **Transacciones ACID** | Varias operaciones como una sola operación lógica (ver abajo). [SD-T01, p. 8] |
| **SQL** | Lenguaje de dominio específico con DDL, DML, DCL y consultas; estándar ANSI/ISO para el modelo de Codd y casi sinónimo de RDBMS. [SD-T01, p. 9] [SD-T01, p. 10] [SD-T01, p. 11] |

**ACID**, porque se usa de contraste en todo lo que sigue: [SD-T01, p. 8]

- **Atomicidad:** cada transacción es todo o nada; no se persisten cambios a medias.
- **Consistencia:** todo lo escrito cumple las restricciones definidas.
- **Aislamiento:** una transacción no se ve afectada por otras concurrentes.
- **Durabilidad:** lo escrito es permanente y las lecturas posteriores devuelven el dato nuevo.

Mientras los requerimientos sean de tipo ***book keeping*** (llevar registros), esta solución es "mágica" y *one tool fits all*: simple de aprender, usar y mantener. [SD-T01, p. 12] El problema es que aparecieron necesidades nuevas y se **forzó** a este mismo modelo a responderlas, con la herramienta equivocada. De ahí nacen otras herramientas. [SD-T01, p. 13]

## 2. Problema 1: el sistema crece

La historia típica de un servicio exitoso, parche por parche: [SD-T01, p. 15] [SD-T01, p. 16] [SD-T01, p. 17] [SD-T01, p. 18] [SD-T01, p. 19]

| Etapa | Parche | Lo que se pierde |
|---|---|---|
| Lanzamiento: servidor + base externa, esquema normalizado. | — | — |
| **Muchas lecturas.** | Un cache (memcache) para las consultas comunes, o réplicas. | Las lecturas cacheadas **dejan de ser ACID** y hay que expirar el cache; las réplicas suman infraestructura y mantenimiento. |
| **Muchas escrituras.** | Escalar **verticalmente**. | Plata en mejores componentes. |
| Features nuevas: **demasiados *joins***, lecturas lentas. | **Desnormalizar.** | Mantener redundancia, más capacidad, actualizaciones más complejas. |
| **Mucho volumen**, escrituras cada vez más lentas. | Eliminar *triggers* e índices secundarios. | Los mecanismos que hacían cómoda a la RDBMS. |

Conclusión de la cátedra: la RDBMS es demasiado rígida para estos escenarios, la idea de "una herramienta para todo" ya no aplica, no es ideal para datos no estructurados, es difícil de escalar con millones de registros y sus estructuras están optimizadas para **lecturas con poca memoria**. [SD-T01, p. 20]

## 3. Problema 2: BI y consultas analíticas

Las empresas notaron que sus datos (y otras fuentes) podían generar "nuevo conocimiento" y, con él, decisiones. [SD-T01, p. 22] Las preguntas nuevas empiezan con **¿cuántos…?, ¿cuánto cuesta…?, ¿cuál es el promedio…?**, calculadas combinando **dimensiones**. [SD-T01, p. 23]

Son **queries de agregación**, y en una RDBMS rinden mal porque: [SD-T01, p. 24]

- el modelo **por fila** no es el óptimo para agregar;
- agregar por dimensiones no indexadas exige ***full scans***;
- tardan más, y si hay locks los retienen más tiempo;
- todo eso afecta también a las demás queries concurrentes.

### OLAP, data warehouse y ETL

- **OLAP** (*Online Analytical Processing*): software cuyo modelo guarda la información **por dimensiones** para agregarla fácilmente. [SD-T01, p. 25] Conceptualmente es un **cubo** según la granularidad de las dimensiones, sobre el que se aplican operaciones: [SD-T01, p. 26]
  - *slice*: fijar una dimensión;
  - *dice*: fijar más de una;
  - *pivot*: rotar la selección de dimensiones;
  - *drill down* y *roll up*: la lámina dice "drill down: agregar" y "roll up: desagregar". **Conocimiento general:** la terminología habitual es la inversa (*drill down* baja al detalle, *roll up* sube y agrega). Ver [Dudas y conflictos](../dudas-y-conflictos.md).
- **Data warehouse:** sistema que lleva los datos de las RDBMS a los modelos OLAP con un pipeline de **ETL**: extracción (E), transformación (T) y carga (L), quizás en varias etapas con stores intermedios. [SD-T01, p. 27]

**Limitaciones del esquema DW/OLAP:** el ETL es *batch*, periódico y lento; por espacio no se guarda la historia granular, sólo lo agregado mínimo necesario; por eso los modelos y preguntas quedan **predefinidos**. "Si quiero hacer nuevas preguntas sobre la data del año pasado, no puedo." [SD-T01, p. 29]

Este problema motiva las bases **columnares** ([apunte 11](11-nosql.md#5-almacenamiento-columnar)) y el procesamiento masivo ([apunte 9](09-mapreduce.md)).

## 4. Problema 3: big data

Varias definiciones: [SD-T01, p. 31] [SD-T01, p. 32]

- Lo que obtenés al instrumentar un sistema y **guardar todo** lo que la instrumentación captura, al nivel más granular.
- Datos que **una sola máquina no puede manejar**.
- El "problema de big data" aparece en 1997 en un paper de la NASA: datos que no entran en memoria, ni en el disco local, ni siquiera en un disco remoto.

### Las 3 V (Doug Laney, Gartner, 2001)

| V | Qué significa | Ejemplo de la cátedra |
|---|---|---|
| **Volumen** | La cantidad de datos crece de manera geométrica. | En 2013-2014 se crearon más datos que en toda la historia previa. [SD-T01, p. 34] |
| **Velocidad** | Crece la velocidad con que se generan. | En 2015, unos 6000 tweets por segundo. [SD-T01, p. 35] |
| **Variedad** | Aparecen datos sin estructura fija. | Ver tabla de abajo. [SD-T01, p. 36] |

[SD-T01, p. 33]

| Estructurados | Semiestructurados | No estructurados |
|---|---|---|
| Esquema fijo, fácil de replicar en una RDBMS. | Generalmente texto, con un "esquema" que puede cumplirse o no: JSON, XML. | Sin esquema aparente, pueden no ser texto: mails, documentos, PDFs, imágenes. |

[SD-T01, p. 36]

Las fuentes ya no son sólo los datos **organizacionales** (stocks, ventas, transacciones): se suman **máquinas** (sensores, satélites, logs, IoT) y **personas** (redes sociales, fotos, videos, comentarios). [SD-T01, p. 37]

Como big data excede por definición a una máquina, cada paso de la cadena necesita estrategias nuevas: [SD-T01, p. 38]

1. **Adquisición:** soportar volumen, velocidad y variedad de fuentes, probablemente con *buffering*.
2. **Procesamiento:** en un tiempo útil para la organización, quizás particionando por prioridad y complejidad.
3. **Guardado:** estrategias acordes a los datos y a las necesidades de respuesta.
4. **Vista:** formas útiles de mostrar la información.

## 5. Sistemas distribuidos

Los tres problemas llevan a un sinceramiento: escalar "poniendo fierros más grandes" (**escalamiento vertical**) tiene un límite. Lo común pasa a ser buscar sistemas que **escalan horizontalmente** (agregando máquinas). [SD-T01, p. 40]

> **Sistema distribuido:** sistema cuyos componentes están en distintas computadoras, que se comunican por mensajes de una red, y que se presenta ante sus usuarios **como un único sistema coherente**. Sus componentes dividen una tarea coordinando recursos para completarla más eficientemente que una sola computadora. [SD-T01, p. 41] [SD-T01, p. 42]

### Qué se reparte

Las tareas se particionan entre las partes del sistema, y son de tres tipos: [SD-T01, p. 43]

| Almacenamiento | Procesamiento | Responsabilidades |
|---|---|---|
| Guardar elementos o volúmenes que no entran en un nodo. | Subdividir una tarea y obtener resultados parciales de cada subconjunto. | Dividir una tarea en partes "lógicas", probablemente con sentido semántico propio. |
| → Hazelcast, HDFS, NoSQL | → MapReduce, Spark | → microservicios |

### Características

[SD-T01, p. 44]

- Hay **más de un nodo** (computadora, máquina virtual, dispositivo).
- Cada nodo es **autónomo y débilmente acoplado**: tiene todo para operar por sí solo.
- Cada proceso tiene **su propio espacio de direcciones** (no hay memoria compartida entre nodos, a diferencia de los threads).
- Los nodos se comunican **por red**.
- Cada nodo ofrece sus recursos mediante **servicios**.

### Fallas propias de la distribución

[SD-T01, p. 45]

| Dónde | Ejemplo |
|---|---|
| Componentes lógicos | Bugs, falta de memoria. |
| Nodos | Hardware o recursos. |
| **Red** | Los nodos funcionan pero no pueden comunicarse. (Es lo que produce el *split brain*: [apunte 8](08-hazelcast.md#5-split-brain).) |
| Coordinación | Mensajes perdidos, tareas mal distribuidas. |

## 6. El modelo de referencia RM-ODP

La ISO definió el **RM-ODP** (*Reference Model for Open Distributed Processing*): una recopilación de conceptos y buenas prácticas, mayormente preexistentes, para estandarizar y simplificar la especificación de sistemas distribuidos. [SD-T01, p. 47] Tiene cuatro elementos: [SD-T01, p. 48]

1. **Modelado de objetos:** el análisis y diseño orientado a objetos, por ser lo más natural para describir elementos independientes que interactúan. [SD-T01, p. 49]
2. ***Viewpoints***: como una descripción única sería larga e inútil, el sistema se describe desde varios puntos de vista, cada uno con un objetivo y una audiencia; la forma es libre (texto, diagramas, UML). [SD-T01, p. 50] El diagrama los asocia con propósito (*enterprise*), semántica (*information*), descomposición funcional (*computational*), mecanismos de distribución (*engineering*) y selección de tecnologías (*technology*). [SD-T01, p. 51]
3. **Transparencias.**
4. **Framework de conformidad:** medir si el sistema cumple, con pruebas manuales o automáticas o revisando requisitos.

### Transparencias (lo más preguntable de la unidad)

Una transparencia "se cumple" si un problema de la distribución **queda oculto para el cliente**. Si se cumplieran todas (un ideal difícil), el cliente no notaría que habla con un sistema distribuido. [SD-T01, p. 52]

| Transparencia | El usuario no debe notar… | Ejemplo *(inferencia)* |
|---|---|---|
| **Acceso** | …la complejidad de invocar servicios remotos ni la heterogeneidad de representación: accede a todo de manera uniforme. | Un stub gRPC; un `IMap` de Hazelcast que se usa como un `Map`. |
| **Fallas** | …errores, reintentos ni *recoveries*. | Una réplica que toma el lugar de un nodo caído. |
| **Ubicación** | …la ubicación física: el acceso es lógico. | Pedir una clave sin saber en qué nodo está. |
| **Migración** | …que un objeto cambió de ubicación **entre** usos. | Rebalanceo de particiones. |
| **Reubicación** | …que un objeto cambia de ubicación **mientras** se usa. | |
| **Replicación** | …que un componente está replicado: parece uno solo. | |
| **Transacción** | …la interacción de varios objetos detrás de una operación transaccional. | |

[SD-T01, p. 53] [SD-T01, p. 54] [SD-T01, p. 55]

Al escalar horizontalmente se sigue buscando mantener las transparencias, **sobre todo la de acceso**: usar un servicio sabiendo lo menos posible de que es distribuido. Y se habla de "sistemas" en plural porque no suele ser una aplicación distribuida sola, sino varios sistemas que cooperan. [SD-T01, p. 56] Los ejemplos de cierre: los microservicios de LinkedIn antes de Kafka, el stack de Hadoop, un pipeline analítico con Twitter como fuente y el stack de Flowics. [SD-T01, p. 58] [SD-T01, p. 59] [SD-T01, p. 60] [SD-T01, p. 61]

## 7. Mapa de la segunda mitad

| Problema | Respuesta en la materia |
|---|---|
| Datos que no entran en un nodo, con lecturas y escrituras rápidas | Store distribuido: particionado, replicación ([apunte 7](07-almacenamiento-distribuido.md)) y Hazelcast ([apunte 8](08-hazelcast.md)). |
| Procesar todo el dataset en paralelo | MapReduce ([apunte 9](09-mapreduce.md)). |
| Muchos clientes distintos consumiendo servicios | APIs alternativas ([apunte 10](10-apis-alternativas.md)). |
| Modelos de datos que no son tablas; agregaciones | NoSQL ([apunte 11](11-nosql.md)). |
| Datos que llegan sin parar | Streaming y Kafka ([apunte 12](12-procesamiento-distribuido-y-streaming.md)). |

## 8. Autoevaluación

<details><summary>1. ¿Por qué poner un cache delante de la RDBMS "rompe" ACID?</summary>

Porque una lectura del cache puede devolver un dato viejo: ya no se garantiza que una lectura posterior a una escritura vea el valor nuevo. Además el cache hay que expirarlo. [SD-T01, p. 16]
</details>

<details><summary>2. ¿Por qué una RDBMS rinde mal con consultas de BI?</summary>

Son agregaciones: el modelo por fila no es óptimo, agregar por dimensiones no indexadas exige *full scans*, se retienen locks más tiempo y eso perjudica a las otras consultas. [SD-T01, p. 24]
</details>

<details><summary>3. ¿Qué limitación del data warehouse impide responder preguntas nuevas sobre datos viejos?</summary>

No guarda la historia granular, sólo lo agregado mínimo para los modelos predefinidos. [SD-T01, p. 29]
</details>

<details><summary>4. Enunciá las 3 V y clasificá un JSON, un PDF y una tabla de ventas.</summary>

Volumen, velocidad y variedad. El JSON es semiestructurado, el PDF no estructurado y la tabla estructurada. [SD-T01, p. 33] [SD-T01, p. 36]
</details>

<details><summary>5. ¿Qué tipo de falla distingue a un sistema distribuido de uno centralizado?</summary>

Las de red y de coordinación: nodos que funcionan pero no se comunican, mensajes perdidos, tareas mal repartidas. [SD-T01, p. 45]
</details>

<details><summary>6. Diferenciá transparencia de migración y de reubicación.</summary>

Migración: el objeto cambia de ubicación **entre** usos. Reubicación: cambia **mientras** se lo usa. En ambos casos el usuario no debe notarlo. [SD-T01, p. 54]
</details>

## Para seguir

- Resumen compacto: [Sistemas distribuidos: de la RDBMS al escalamiento horizontal](../temas/sistemas-distribuidos-y-big-data.md).
