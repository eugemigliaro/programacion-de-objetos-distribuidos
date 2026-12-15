# Examen final: preguntas tomadas y cómo responderlas

Esta página reúne las preguntas de final que circulan entre alumnos y las contrasta con el material de la cátedra. Las fuentes son **externas** (`FN-*`): capturas y recopilaciones hechas por alumnos. Las consignas reflejan lo que la cátedra pregunta, pero **las respuestas que traen no son oficiales** y varias tienen errores. Por eso cada respuesta de abajo se apoya en las láminas, y las de alumnos sólo se citan para marcar qué conviene evitar. La excepción son los exámenes corregidos de `FN-X07`: las capturas de Campus muestran la "Respuesta correcta" y los comentarios del corrector. Ver [Las respuestas correctas de Campus](#las-respuestas-correctas-de-campus).

## Fuentes

| ID | Qué es | Contenido |
|---|---|---|
| `FN-X01` | Notion de un alumno, "Preguntas para estudiar (Final)" | 30 preguntas cortas con respuesta. Separa las que vienen de láminas "naranjas", que según el autor los docentes marcaron como muy importantes, de las que "repite bastante". [FN-X01] El enlace original está en [FN-R01]. |
| `FN-X02` | Compilado "POD FINAL" (PDF de julio de 2025, 23 páginas) | Ejercicios por unidad con respuestas de alumnos, y tres exámenes rotulados "2023 2C 1", "2023 2C 2" y "Preguntas Bruzo". [FN-X02, p. 1] [FN-X02, p. 16] [FN-X02, p. 19] [FN-X02, p. 22] |
| `FN-X03` | Final 2025 1C, primer llamado | Enunciado de 10 preguntas, sin respuestas. [FN-X03] |
| `FN-X04` | Final 2023 2C | Examen de 10 preguntas resuelto por un alumno, capturado del Campus. Es el mismo examen que `FN-X02` titula "2023 2C 2", de donde sale la fecha. [FN-X04] [FN-X02, p. 19] |
| `FN-X05` | Final de julio de 2024 | Examen de 10 preguntas resuelto por un alumno, con un comentario del corrector fechado el 15/7/24, la única fecha que trae. [FN-X05] |
| `FN-X06` | Finales resueltos por Nash, ex alumno de la materia | Cuatro exámenes completos de 10 preguntas, cada una con su respuesta, rotulados "Final 1Jul2025", "Final 1Dic2024", "Final 2Dic2023" y "Final 1Dic2023". Las cuatro capturas de código que trae se transcribieron en `material/extraido/FN-X06.txt`. [FN-X06] |
| `FN-X07` | Capturas de Campus de cuatro exámenes completos de 13 preguntas (PDF, 29 páginas) | Julio de 2018 [FN-X07, p. 1], diciembre de 2021 (sólo enunciado) [FN-X07, p. 7], julio de 2019 [FN-X07, p. 8] y diciembre de 2018 [FN-X07, p. 21]. Los de julio de 2019 y diciembre de 2018 traen la **respuesta correcta** de Campus. |
| `FN-X08` | Preguntas de finales de 2017 a 2021 resueltas por Marti y Justi (PDF, 10 páginas) | Las mismas preguntas que `FN-X07` y `FN-X09`, con respuestas cortas; las últimas cinco páginas repiten los ejercicios prácticos. [FN-X08, p. 1] [FN-X08, p. 6] |
| `FN-X09` | Compilado "Preguntas Final" de Pat (PDF, 38 páginas) | Capturas y respuestas de los exámenes de `FN-X07`, más preguntas de diciembre de 2017 [FN-X09, p. 21], febrero de 2021 [FN-X09, p. 27] y un examen del 25/9/2017 [FN-X09, p. 31] que no están en otra fuente. |

Sobre cómo se fecharon `FN-X04`, `FN-X05` y los exámenes de `FN-X07` a `FN-X09`, ver [Dudas y conflictos](../dudas-y-conflictos.md).

`FN-X06` no trae exámenes nuevos: los cuatro coinciden, pregunta por pregunta, con exámenes que ya estaban. Lo que aporta son respuestas para todos y el enunciado completo de "2023 2C 1", del que `FN-X02` sólo transcribe seis preguntas. [FN-X06] [FN-X02, p. 16] [FN-X02, p. 19]

| `FN-X06` | Mismo examen que | Coincidencia |
|---|---|---|
| "Final 1Jul2025" | `FN-X03` (2025 1C, primer llamado) | Las mismas 10 preguntas, en otro orden. |
| "Final 1Dic2024" | `FN-X05` (julio de 2024) | Las mismas 10 preguntas, en el mismo orden. La fecha correcta es julio de 2024: el comentario del corrector es del 15/7/24. Ver [Dudas y conflictos](../dudas-y-conflictos.md). |
| "Final 2Dic2023" | `FN-X04` y "2023 2C 2" de `FN-X02` | Las mismas 10 preguntas, en el mismo orden; el molinete pide el año 2021. |
| "Final 1Dic2023" | "2023 2C 1" de `FN-X02` | Las seis preguntas que transcribe `FN-X02` están en `FN-X06`, que agrega árboles, split brain, función del combiner y REST. |

## Formato del examen

Los exámenes completos de 2023 en adelante tienen **10 preguntas** y mezclan cuatro tipos: [FN-X03] [FN-X04] [FN-X05] [FN-X06] Los de 2018 a 2021 tenían 13 y sumaban RMI y *streams* de Java 8; ver [Finales de 2017 a 2021](#finales-de-2017-a-2021). [FN-X07, p. 1] [FN-X07, p. 7]

1. **Teoría corta:** definir o explicar un concepto (split brain, consistencia eventual, elasticidad, batch loader, características de REST).
2. **Análisis de código concurrente:** decidir si una clase es apta para un ambiente concurrente, justificar y proponer una solución. A veces viene como verdadero o falso.
3. **MapReduce "en palabras":** dado un dataset y una consulta, describir sin codificar cada job de la cadena. Ver la [plantilla](#plantilla-para-las-preguntas-de-mapreduce).
4. **Comparación de alternativas:** por ejemplo, cómo afecta el factor de replicación a la latencia y la consistencia. [FN-X04]

De los exámenes de 2023 en adelante, el único comentario de corrección disponible es sobre MapReduce: una respuesta que sumaba pasajeros por estación y línea, pero no elegía la estación con más pasajeros de cada línea, recibió "no está sacando cual es la estación más concurrida de cada linea". [FN-X05] Leer la consulta entera y verificar que la salida la responda es parte de la nota.

`FN-X02` también trae ejercicios de *streams* y `Optional` de Java 8. [FN-X02, p. 1] [FN-X02, p. 2] Se tomaron en julio de 2018 y diciembre de 2021 [FN-X07, p. 1] [FN-X07, p. 2] [FN-X07, p. 7], pero no en los exámenes completos de 2023 en adelante ni están en el material de la cátedra catalogado. Ver [Dudas y conflictos](../dudas-y-conflictos.md).

## Qué se repite

### Por examen

De 2023 en adelante se conocen completos cuatro exámenes: "2023 2C 1" (A), "2023 2C 2" (B), julio de 2024 (C) y 2025 1C (D). Qué preguntas trae cada uno: [FN-X06] [FN-X03] [FN-X04] [FN-X05]

| Pregunta | A | B | C | D | Exámenes |
|---|---|---|---|---|---|
| Split brain en Hazelcast | ✓ | ✓ | ✓ | ✓ | 4 |
| Batch loader en GraphQL | ✓ | | ✓ | ✓ | 3 |
| Consistencia eventual | ✓ | | ✓ | ✓ | 3 |
| Tres características de REST | ✓ | ✓ | | ✓ | 3 |
| Bases columnares | ✓ | | | ✓ | 2 |
| Elasticidad | | ✓ | | ✓ | 2 |
| Livelock | | | ✓ | ✓ | 2 |
| `Servlet` con `counter` (en B, como verdadero o falso) | | ✓ | ✓ | | 2 |
| MapReduce de árboles (top 10 barrios por especies distintas) | ✓ | | | ✓ | 2 |
| MapReduce de películas (A: reviewer ochentoso; D: director por década) | ✓ | | | ✓ | 2 |
| MapReduce de molinetes (B: 2021; C: 2023) | | ✓ | ✓ | | 2 |
| Combiner (A: función; C: `reset`) | ✓ | | ✓ | | 2 |
| Una sola vez | `Friend`, stub | `States`, dueño de partición, Cassandra, factor de replicación, vuelos desde EZE | API de eventos, inmutables, particionado y replicación | `ExecutorService` | |

Cada examen comparte al menos cinco preguntas con alguno de los otros (contando como iguales las de MapReduce sobre el mismo dataset). Split brain está en los cuatro.

### Finales de 2017 a 2021

Cuatro exámenes completos más: 4/7/2018 (E), 21/12/2018 (F), julio de 2019 (G) y 15/12/2021 (H). [FN-X07] De diciembre de 2017 [FN-X09, p. 21] y febrero de 2021 [FN-X09, p. 27] sólo hay preguntas sueltas.

| Pregunta vigente | E | F | G | H | ¿Volvió desde 2023? |
|---|---|---|---|---|---|
| Split brain en Hazelcast | ✓ | ✓ | ✓ | | Sí, en los cuatro |
| Consistencia eventual | ✓ | ✓ | | ✓ | Sí |
| `synchronized (lockCounterLock)`, verdadero o falso | ✓ | ✓ | ✓ | | Sí |
| MapReduce de ventas (E, G y H: promedio diario; F: mejor año por ciudad) | ✓ | ✓ | ✓ | ✓ | No |
| MapReduce de retweets (E: veces por hashtag; F: ranking por likes; G: top 10 por alcance) | ✓ | ✓ | ✓ | | No |
| Elasticidad | | ✓ | ✓ | | Sí |
| Combiner (E: función; G: `reset`) | ✓ | | ✓ | | Sí |
| Teorema CAP | | | ✓ | ✓ | No |
| Cassandra (F: restricción al filtrar; G: escritura y replicación) | | ✓ | ✓ | | Sí |
| `States` | | | | ✓ | Sí |
| Dueño de una partición | | ✓ | | | Sí |
| Reviewer "ochentoso" | | | | ✓ | Sí |
| `StringBuffer` inmutable (F), pila (G) | | ✓ | ✓ | | No |

Split brain está en siete de los ocho exámenes completos que se conocen: falta en el de diciembre de 2021. [FN-X07, p. 7]

**Lo que probablemente ya no entra.** RMI ocupa entre cuatro y seis de las 13 preguntas de cada examen: pasaje de parámetros, RMID y `Activatable`, *leasing*, RMI Registry, `serialVersionUID` y *security manager*. [FN-X07, p. 4] [FN-X07, p. 7] [FN-X07, p. 17] [FN-X07, p. 25] El material de este año usa gRPC y sólo nombra RMI al pasar [GR-T01, p. 14], y ningún examen completo desde 2023 lo pregunta. Que no entre es una inferencia. Si hiciera falta, las respuestas correctas de Campus están en [FN-X07, p. 17], [FN-X07, p. 18], [FN-X07, p. 19], [FN-X07, p. 25] y [FN-X07, p. 26]. Las semánticas *at least once* [FN-X07, p. 5] y *at most once* [FN-X07, p. 7] también se preguntaban en ese contexto, pero el concepto sigue apareciendo con Redis. [NS-T01, p. 36]

El examen del 25/9/2017 tiene otro formato: ejercicios largos, con un sistema para programar entero en RMI. [FN-X09, p. 31] [FN-X09, p. 35] Puede ser un parcial; no consta.

### Por fuente

Cuántas fuentes distintas traen cada pregunta (`FN-X02` "2023 2C 2" y `FN-X04` cuentan como una; `FN-X06` no se cuenta, porque repite exámenes que ya están, ni `FN-X07` a `FN-X09`, que son de 2017 a 2021):

| Pregunta | Fuentes | Tema |
|---|---|---|
| Split brain: qué es y cómo lo resuelve Hazelcast | 5 | [Hazelcast](hazelcast-cluster-y-estructuras.md#split-brain) |
| Consistencia eventual | 4 | [Almacenamiento distribuido](almacenamiento-distribuido-y-hdfs.md#consistencia) |
| Batch loader en GraphQL | 4 | [APIs alternativas](apis-alternativas.md#el-problema-n1-y-los-batch-loaders) |
| Tres características de REST | 3 | [APIs alternativas](apis-alternativas.md) |
| Bases columnares | 3 | [NoSQL](nosql.md#almacenamiento-columnar) |
| Dueño de una partición en Hazelcast | 3 | [Hazelcast](hazelcast-cluster-y-estructuras.md#coordinación) |
| Elasticidad | 3 | [Almacenamiento distribuido](almacenamiento-distribuido-y-hdfs.md#elasticidad-y-tolerancia-a-fallos) |
| Livelock | 3 | [Thread safety](thread-safety-y-coordinacion.md) |
| `Servlet` con `counter` y dos monitores | 3 | [Thread safety](thread-safety-y-coordinacion.md) |
| MapReduce de molinetes de subte | 2 | [MapReduce](mapreduce-con-hazelcast.md) |
| Stub, skeleton, servant | 3 | [gRPC](grpc-fundamentos-y-patrones.md) |
| Objetos inmutables, combiner y `reset`, particionado y replicación, API basada en eventos, Cassandra | 2 cada una | |

Las fuentes: split brain [FN-X01] [FN-X02, p. 10] [FN-X03] [FN-X04] [FN-X05]; consistencia eventual [FN-X01] [FN-X02, p. 9] [FN-X03] [FN-X05]; batch loader [FN-X01] [FN-X02, p. 19] [FN-X03] [FN-X05]; REST [FN-X01] [FN-X03] [FN-X04]; columnares [FN-X01] [FN-X02, p. 16] [FN-X03]; dueño de partición [FN-X01] [FN-X02, p. 10] [FN-X04]; elasticidad [FN-X02, p. 9] [FN-X03] [FN-X04]; livelock [FN-X02, p. 22] [FN-X03] [FN-X05]; `Servlet` [FN-X02, p. 5] [FN-X04] [FN-X05]; molinetes [FN-X04] [FN-X05]; stub [FN-X01] [FN-X02, p. 8] [FN-X02, p. 19].

## Las respuestas correctas de Campus

Los exámenes de julio de 2019 y diciembre de 2018 muestran la "Respuesta correcta" cargada en Campus. [FN-X07, p. 8] [FN-X07, p. 22] Llegaron por alumnos y son de otros años, así que las láminas actuales tienen prioridad, pero son la mejor referencia de **cuánto hay que escribir y qué mira el corrector**:

- **Dueño de una partición: el *consistent hashing* vale 0.** Un alumno respondió eso y recibió 0 de 0,5: "Responde como se elige el dueño del dato, no de la partición". La respuesta correcta es que las particiones se distribuyen uniformemente entre los nodos (cantidad de particiones / cantidad de nodos) y la relación partición → *owner* se guarda en una tabla replicada en todo el cluster. [FN-X07, p. 27] [FN-X07, p. 28] Es el mismo error que tiene `FN-X06`.
- **Consistencia eventual no depende de la lectura.** Decir que el dato se vuelve consistente "cuando alguien quiere leer" valió 0 de 5. [FN-X07, p. 3]
- **Split brain es de almacenamiento, no de procesamiento.** Explicarlo con procesos que se separan valió la mitad. [FN-X07, p. 3] Alcanza con: falla de red, dos partes que reciben lecturas y escrituras por su cuenta, conflicto al volver a unirse, y que Hazelcast permite configurar cómo resolverlo. [FN-X07, p. 10] [FN-X07, p. 27]
- **Combiner.** "Combina lo que llega del map" y una frase sin terminar valió 3 de 5. [FN-X07, p. 2] [FN-X07, p. 3]
- **En Cassandra, Gossip pasa estado, no escrituras.** La escritura la manda el coordinador a las réplicas, no circula por el anillo; confundirlo costó la mitad. [FN-X07, p. 9]
- **MapReduce genérico no tiene collator.** Si la consigna no menciona Hazelcast, conviene escribir "procesamiento posterior"; el corrector aclaró que "no hay collator", aunque dio el puntaje completo. [FN-X07, p. 24]
- **Se aceptan caminos alternativos.** Para el mejor año de cada ciudad valen tanto un mapa por año dentro del reducer como la clave `(ciudad, año)` con un post-proceso. [FN-X07, p. 29]
- **CAP.** Disponibilidad no impide responder con un error: "simplemente que contesta". [FN-X07, p. 8]

Sobre `reset`, la respuesta de Campus no coincide con la lámina actual: ver [Combiner y `reset`](#mapreduce).

## Las respuestas de `FN-X06`

Las respuestas de Nash son, en general, las más cuidadas de las fuentes de alumnos: cortas, en el vocabulario de las láminas y sin errores graves en la mayoría. Varias se repiten casi textuales de un examen a otro. [FN-X06] Coinciden con las láminas, por ejemplo, las de consistencia eventual [HZ-T01, p. 11], livelock [PC-T02, p. 27] [PC-T02, p. 28], `Servlet` con dos monitores [PC-T02, p. 18], `States` con copia defensiva [PC-T03, p. 7], combiner y `reset` [HZ-T03, p. 9] [HZ-T03, p. 12], escritura en Cassandra [NS-T01, p. 53] [NS-T01, p. 54] y stub [GR-T01, p. 28]. Lo que conviene corregir o completar:

- **Split brain** (la misma respuesta en los cuatro exámenes). Dice que en Hazelcast puede pasar "cuando se cae el nodo maestro" y no explica cómo lo resuelve. [FN-X06] La causa es un problema de comunicación que parte el cluster [HZ-T01, p. 49]; si cae el coordinador, el siguiente más antiguo toma su lugar y el cluster sigue siendo uno. [HZ-T01, p. 34] La pregunta "¿cómo?" pide los pasos de recuperación de la lámina, que la respuesta omite. [HZ-T01, p. 50]
- **Dueño de una partición.** Atribuye la elección del dueño al *consistent hashing*. [FN-X06] El hash sólo decide la partición de cada clave; el dueño de cada partición lo asigna el coordinador en la tabla de particiones. [HZ-T01, p. 33] [HZ-T01, p. 36] El resto de la respuesta es correcto.
- **Factor de replicación.** Dice que aumentar el factor sube la consistencia y la latencia "ya que más nodos deben confirmar la operación". [FN-X06] Mezcla dos parámetros: el factor de replicación fija cuántas copias se guardan, en nodos consecutivos del anillo [NS-T01, p. 53]; cuántas deben confirmar lo fija el nivel de consistencia de cada operación. [NS-T01, p. 54] Con un factor mayor y nivel `ONE`, la escritura sigue esperando una sola confirmación (inferencia).
- **`synchronized (lockCounterLock)` como verdadero o falso.** Concluye bien que es falso, pero lo justifica con los dos monitores que protegen a `counter`, no con lo que pregunta la consigna. [FN-X06] Lo que hay que decir es que el bloque adquiere el monitor del objeto referenciado y no impide reasignar el campo. [PC-T02, p. 16]
- **`Friend`.** Detecta el deadlock, pero la solución quedó marcada "[FALTA LA SOLUCIÓN]". [FN-X06] Ver la [resolución de abajo](#análisis-de-código).
- **Vuelos desde EZE.** Filtra por origen EZE, pero no por tipo Despegue. [FN-X06] Si el dataset registra también el aterrizaje del mismo vuelo con ese origen, se cuenta dos veces (inferencia).
- **Director por década.** Emite "el director" de cada película, pero el campo es una lista: hay que emitir un par por director. [FN-X06]
- **Objetos inmutables y `ExecutorService`.** Correctas, pero cortas: conviene agregar la receta de inmutabilidad [PC-T03, p. 5] y la separación entre qué se ejecuta y cómo. [PC-T01, p. 35]

## Concurrencia

**¿Cómo se produce un livelock?** Para evitar un deadlock, cada thread que no consigue el segundo lock libera el primero, espera y reintenta. Si los threads se siguen cediendo el paso, el ciclo de probar y reintentar puede volverse infinito: hay actividad, pero nadie progresa. [PC-T02, p. 27] [PC-T02, p. 28] La respuesta de `FN-X05` ("un proceso agarra recursos y nunca los suelta") describe otra cosa: eso se parece más a starvation [PC-T02, p. 29] o a un deadlock. [FN-X05]

**¿Para qué sirve un `ExecutorService`?** [FN-X03] Recibe tareas `Runnable` o `Callable`, devuelve un `Future` por cada una, puede ejecutar colecciones de tareas y administra el ciclo de vida del ejecutor. Separa qué se ejecuta de cómo y con cuántos threads, y permite reutilizarlos con *thread pools*. [PC-T01, p. 35] [PC-T01, p. 37] [PC-T01, p. 39]

**¿Por qué son preferibles los objetos inmutables?** [FN-X05] [FN-X02, p. 22] Un objeto que no cambia después de construirse no puede ser corrompido por escrituras concurrentes, así que se comparte sin sincronizar. [PC-T03, p. 4] Para que lo sea: campos privados y finales, sin setters, sin subclases que cambien el comportamiento y sin dejar escapar referencias mutables internas. [PC-T03, p. 5]

**Modelo secuencial, intercalado y concurrente.** [FN-X01] En el modelo secuencial cada proceso corre completo. [PC-T01, p. 7] Intercalar procesos en un solo núcleo hace que cada uno comience antes, obtenga resultados parciales, aproveche el tiempo cedido por otros y, en general, la mayoría termine antes; pero esos beneficios son para varios procesos: un solo proceso no gana nada intercalándose. [PC-T01, p. 16] Concurrente no implica paralelo: un thread *podría* correr en paralelo sólo si hay varios núcleos. [PC-T01, p. 18] Los threads son más eficientes que los procesos porque tienen menos overhead de creación y cambio de contexto. [PC-T01, p. 19] [PC-T01, p. 20]

### Análisis de código

**`Servlet` con `counter`.** [FN-X02, p. 5] [FN-X05] `responseRequest` incrementa `counter` dentro de `synchronized (lockCounterLock)`, pero `getCount` es un método `synchronized`, que sincroniza sobre `this`. [PC-T02, p. 18] Son dos monitores distintos, así que la lectura no queda ordenada con la escritura y **no está debidamente protegido**. Si `9.txt` es la respuesta del alumno a esta pregunta, "VERDADERO" es incorrecto. [FN-X05] La solución es usar el mismo monitor en los dos accesos, declarado `private final Object lock = new Object()`.

> **Conocimiento general, no está en las láminas:** tal como está escrito, `lockCounterLock` nunca se inicializa, y `synchronized` sobre una referencia `null` lanza `NullPointerException`. Vale la pena mencionarlo.

**Variante verdadero o falso** [FN-X04]: "`synchronized (lockCounterLock)` indica que ningún otro código de la clase puede modificar `lockCounterLock`". **Falso.** El bloque adquiere el monitor del objeto referenciado, y sólo excluye a otros threads que intenten adquirir ese mismo monitor. [PC-T02, p. 16] No protege el campo: cualquier código puede reasignarlo, y por eso conviene que el lock sea `final`.

**`Locker` con `ConcurrentHashMap`.** [FN-X02, p. 6] `lock` hace `containsKey` y después `put`. Cada operación del mapa es segura, pero la secuencia no es atómica: dos threads pueden ver la clave ausente y ambos creer que obtuvieron el lock. [PC-T02, p. 15] Hay que volver atómica la operación compuesta: sincronizar `lock` y `unlock` sobre el mismo monitor, como propone `FN-X02`, o, más directo, usar `putIfAbsent(path, "locked") == null` y `remove(path)`. También se tomó en febrero de 2021. [FN-X09, p. 27]

La versión de 2017 guarda un `ReentrantLock` por clave y suma otros errores: `lock` nunca llama a `lock()` sobre el objeto que crea y siempre devuelve `false`. [FN-X09, p. 31] Por eso `unlock` lanza `IllegalMonitorStateException`: libera un lock que el thread no tiene (conocimiento general).

**`CountingFactorizer` con `synchronized (count)` sobre un `Long`.** [FN-X09, p. 23] No es apto: `++count` hace que el campo apunte a **otro** objeto `Long`, así que los threads terminan sincronizando sobre monitores distintos y la exclusión se pierde. Se corrige con un lock `private final` o con `AtomicLong`. Es el ejercicio 4a del TP de thread safety. [PC-P02, p. 2]

**Pila con `push` y `pop` sincronizados, pero no `peek` ni `isEmpty`.** [FN-X02, p. 6] No es segura: las lecturas sin el mismo monitor no tienen *happens-before* con las escrituras y pueden ver un estado intermedio. Todas las operaciones sobre el mismo invariante deben usar el mismo mecanismo. Es el ejercicio de la pila insegura del TP de thread safety. [PC-P02, p. 1] La respuesta de Campus coincide: hay que proteger igual `peek` y, sobre todo, `isEmpty`, porque ambos leen `size`. [FN-X07, p. 16]

**`StringBuffer` propio cuyo `append` devuelve una instancia nueva.** [FN-X02, p. 7] No tiene métodos que modifiquen el estado, así que en la práctica se comporta como inmutable y puede compartirse. Para cumplir la receta de la cátedra faltan `final` en los campos y en la clase. [PC-T03, p. 5] La respuesta de Campus es que es inmutable y, por lo tanto, *thread safe*. [FN-X07, p. 22]

**`States` con un `private final String[]`.** [FN-X04] El campo es `final`, pero el arreglo al que apunta no es inmutable, y `getStates()` devuelve esa misma referencia: cualquier thread puede hacer `getStates()[0] = ...`. Es una referencia mutable que escapa. [PC-T03, p. 5] Solución: devolver una copia defensiva [PC-T03, p. 7] o guardar una lista no modificable. La respuesta de `FN-X04` propone `Collections.immutableList()`, que no existe en Java; los nombres correctos son `Collections.unmodifiableList(...)` o `List.of(...)` (conocimiento general).

**`Friend` con `bow` y `bowBack` sincronizados.** [FN-X02, p. 16] [FN-X02, p. 17] Si un thread ejecuta `f1.bow(f2)` y otro `f2.bow(f1)`, cada uno toma el monitor de su objeto y queda esperando el del otro: **deadlock**. [PC-T02, p. 26] La solución de `FN-X02` usa un lock global estático; funciona, pero serializa todas las reverencias. Una alternativa es adquirir los dos monitores siempre en el mismo orden.

**¿Por qué no conviene `synchronized` en la firma del método?** [FN-X02, p. 7] Equivale a sincronizar todo el cuerpo sobre `this`. [PC-T02, p. 18] La sección crítica debe ser lo más chica posible para no serializar trabajo que no lo necesita. [PC-T02, p. 19] La respuesta de Campus agrega cuándo sí se justifica: métodos muy simples y cortos, como actualizar una variable de instancia y volver. [FN-X07, p. 20]

## Sistemas distribuidos y almacenamiento

**Consistencia eventual.** Si después de una escritura no hay escrituras nuevas, pasado cierto tiempo todas las lecturas reflejan el último valor escrito. [HZ-T01, p. 11] [NS-T01, p. 9] No hay un plazo fijo garantizado: la respuesta de `FN-X05` habla de "un delta de tiempo definido", y eso no es parte de la definición. [FN-X05] El contraste es la consistencia **estricta**, el modelo ideal, en el que toda escritura queda disponible de inmediato para todos con un orden global. [HZ-T01, p. 11] [FN-X01]

**Elasticidad.** Capacidad de agregar o quitar nodos sin dejar el cluster completamente offline. Al agregar un nodo hay que detectarlo, asignarle particiones primarias y de backup, coordinar la transferencia y marcarlo disponible. [HZ-T01, p. 13] Al quitarlo, sus particiones deben reasignarse y una réplica pasa a ser dueña. [HZ-T01, p. 14] [HZ-T01, p. 40]

**Particionado y replicación.** Particionar es dividir los datos entre los nodos para repartir el almacenamiento y el trabajo. [HZ-T01, p. 4] [HZ-T01, p. 5] Replicar es guardar copias de cada partición en otros nodos para que la caída de uno no haga desaparecer sus datos. [HZ-T01, p. 6] La respuesta de `FN-X05` dice que la replicación sirve "para verificar la consistencia de los datos": su propósito es la tolerancia a fallos, y la consistencia es justamente el costo que hay que administrar al replicar. [HZ-T01, p. 7] [FN-X05]

**Factor de replicación, latencia y consistencia.** [FN-X04] Hay que decidir cuándo se considera escrito un dato: al escribirse la partición principal, la principal y al menos una réplica, o todas las réplicas. [HZ-T01, p. 7] La consistencia en escritura fija cuántas copias deben confirmar antes de avisarle al cliente. [HZ-T01, p. 9] Esperar más confirmaciones sube la latencia y mejora la consistencia: las réplicas sincrónicas son más lentas que las asincrónicas, que sólo garantizan consistencia eventual. [HZ-T01, p. 39] [HZ-T01, p. 43] Con menos réplicas la distribución es más rápida, pero aumenta el riesgo de perder datos. [NS-T01, p. 9] Si se confirma antes de replicar y el nodo cae, se pierde un dato que el cliente cree escrito (inferencia). En Cassandra esto se expresa con el nivel de consistencia de cada operación. [NS-T01, p. 54]

## Hazelcast

**¿Cómo se selecciona por defecto el dueño de una partición?** El nodo más antiguo del cluster es el **coordinador**: mantiene la tabla de particiones, que dice qué nodo es *owner* y cuál *backup* de cada una, y la distribuye a todos. Cuando entra o sale un nodo la recalcula; si cae el coordinador, el siguiente más viejo toma su lugar. [HZ-T01, p. 33] [HZ-T01, p. 34] La partición de cada clave sale de `hash(clave) % 271`. [HZ-T01, p. 36] La respuesta de `FN-X01` ("el nodo más antiguo") se queda corta: el más antiguo no es el dueño, sino quien asigna los dueños. [FN-X01]

**Split brain.** Una falla de comunicación divide el cluster en partes autónomas que siguen funcionando, pueden recibir escrituras en conflicto para la misma clave y, al reconectarse, deben combinar sus datos. [HZ-T01, p. 49] Puede ocurrir en Hazelcast, que lo resuelve así: [HZ-T01, p. 50]

1. elige como líder al más viejo de los dos líderes;
2. decide qué cluster se integra al otro (el más chico, o según una función);
3. cada miembro del cluster que se integra pausa su operación, cierra su conexión, se une al otro cluster, pide combinar los mapas de los que es dueño según la *merge policy* configurada y reanuda;
4. las otras colecciones (listas, colas) no se combinan: se conserva una de las dos versiones.

El Notion transcribe esa misma lámina. [FN-X01] La respuesta de `FN-X05` invierte el orden (primero integra, después elige al más antiguo). [FN-X05] `FN-X02` agrega que se puede exigir una cantidad mínima de nodos para operar y que si no se alcanza se lanza una `SplitBrainException`; eso no aparece en las láminas. [FN-X02, p. 10]

**Tipos de nodo.** Member (guarda datos y ejecuta tareas), lite member (no guarda datos; lanza tareas y registra *listeners*) y native client (no es nodo del cluster; se conecta en modo cliente/servidor). [HZ-T01, p. 32] [FN-X01]

## MapReduce

**Combiner y `reset`.** [FN-X02, p. 10] [FN-X05] El combiner actúa como un reducer en el nodo del mapper: acumula valores antes de enviarlos y evita congestionar la red. [HZ-T03, p. 8] [HZ-T03, p. 9] No espera a todos los valores: emite un resultado parcial por *chunk* con `finalizeChunk`, y después de cada chunk se llama a `reset`. [HZ-T03, p. 12] `reset` es necesario porque la misma instancia sigue recibiendo valores de la misma clave: si no vuelve el acumulador a cero, el chunk siguiente arrastra la suma anterior y el reducer cuenta valores dos veces. El ejemplo de la cátedra pone `sum = 0` en `reset`. [HZ-T03, p. 11]

> **Cuidado:** la respuesta correcta de Campus de 2019 da otro motivo: que los mappers reutilizan la instancia del combiner "para diferentes claves". [FN-X07, p. 12] La lámina actual dice que se instancia uno **por clave** y que `reset` prepara el siguiente **chunk**. [HZ-T03, p. 9] [HZ-T03, p. 12] Responder según la lámina: `reset` limpia el estado acumulado para reutilizar la instancia con el chunk siguiente. El alumno que lo explicó por chunks tuvo el puntaje completo. [FN-X07, p. 12]

### Plantilla para las preguntas de MapReduce

La consigna pide, por cada job: comportamiento del mapper, clave y valor que emite, comportamiento del reducer, clave y valor que emite, y si hace falta post-procesamiento. [FN-X03] Conviene responder siempre los cinco puntos y cerrar comprobando que la salida responda **toda** la consulta.

- El modelo no ordena globalmente: ordenar, filtrar por umbral o quedarse con un top *n* se hace en el post-procesamiento (en Hazelcast, un **collator** en el cliente) o en un segundo job. [HZ-T02, p. 24] [HZ-T03, p. 15] [HZ-T03, p. 17]
- "Uno por grupo" (la estación con más pasajeros de cada línea) necesita reagrupar por el grupo: un segundo job o un post-procesamiento que lo haga.
- Contar **distintos** no es sumable: el reducer junta un conjunto, y un combiner que contara antes daría un resultado incorrecto.
- Un combiner sirve cuando el reducer suma, cuenta o toma un máximo. [HZ-T03, p. 8]

Las resoluciones de abajo son **propias** (inferencia aplicando el modelo de [HZ-T02] y [HZ-T03]); las de los alumnos se citan cuando coinciden o fallan.

| Consulta | Job 1: mapper → reducer | Después |
|---|---|---|
| Top 10 barrios con más especies distintas de árboles [FN-X03] [FN-X06] | Emite `(barrio, especie)`; el reducer junta las especies en un conjunto y emite `(barrio, tamaño)`. | Ordenar descendente y tomar 10. Coincide con `FN-X02` y `FN-X06`. [FN-X02, p. 11] [FN-X06] |
| Departamentos que aparecen en al menos *n* provincias, descendente [FN-X02, p. 11] | Emite `(departamento, provincia)`; el reducer cuenta provincias **distintas** con un conjunto. | Filtrar ≥ *n* y ordenar. Sumar 1 por valor sólo sirve si un departamento no se repite dentro de una provincia. [FN-X02, p. 12] |
| Top 10 destinos de despegues desde EZE [FN-X04] | Filtra tipo Despegue y origen EZE; emite `(destino, 1)`; el reducer suma. | Ordenar descendente y tomar 10. La respuesta de `FN-X04` es correcta; la de `FN-X06` no filtra el tipo. [FN-X04] [FN-X06] |
| Estación con más pasajeros de cada línea en un año, por línea [FN-X04] [FN-X05] | Filtra el año; emite `((línea, estación), pasajeros)`; el reducer suma. | Job 2 (o post-proceso): reagrupar por línea y quedarse con la estación de mayor total; ordenar por línea. Es exactamente lo que faltaba en `FN-X05`. [FN-X05] `FN-X06` lo resuelve en un solo job: emite `(línea, (estación, pasajeros))` y el reducer suma por estación en un mapa y devuelve la de mayor total, que también es válido. [FN-X06] |
| Ranking de tweets por likes [FN-X02, p. 14] [FN-X07, p. 23] | Emite `(idTweetOriginal, likes)`; el reducer toma el **máximo**, porque los likes no bajan y cada retweet trae una foto del momento. | Ordenar descendente. Sumar, como hace una de las versiones de `FN-X08`, es incorrecto. [FN-X08, p. 8] Coincide con Campus, que ofrece además guardar la fecha y quedarse con el valor más reciente, por si hubiera *unlikes*. [FN-X07, p. 24] |
| Cuántas veces se tuiteó (no retuiteó) cada hashtag [FN-X07, p. 4] | Por cada hashtag del set emite `(hashtag, idTweetOriginal)`; el reducer junta los ids en un conjunto y emite `(hashtag, tamaño)`. | Nada. El conjunto es imprescindible: el mismo tweet llega una vez por cada retweet. Esa respuesta tuvo el puntaje completo. [FN-X07, p. 4] |
| Top 10 usuarios que llegaron a más gente con sus tweets [FN-X02, p. 14] [FN-X07, p. 13] | Emite `(autorOriginal, seguidoresDelQueRetuiteó)`; el reducer suma. | Ordenar y tomar 10. La consigna aclara que no importan repetidos ni los seguidores del autor. Campus acepta sumar o no 1 por quien retuiteó. [FN-X07, p. 13] |
| Venta diaria promedio por ciudad y año (365 días) [FN-X02, p. 15] [FN-X07, p. 14] | Emite `((ciudad, año), monto)`; el reducer suma y divide por 365. | Ordenar si se pide. Un combiner puede sumar, pero la división va sólo en el reducer. |
| Año de mayor venta de cada ciudad [FN-X02, p. 15] [FN-X07, p. 28] | Emite `((ciudad, año), monto)`; el reducer suma. | Job 2: emite `(ciudad, (año, total))` y el reducer se queda con el máximo. `FN-X02` lo hace en un solo reducer con un mapa por año, que también es válido; es la respuesta principal de Campus. [FN-X07, p. 29] |
| Director más taquillero por década [FN-X03] [FN-X06] | Por cada director de la película emite `((década, director), taquilla)`; el reducer suma. | Job 2: `(década, (director, total))` y máximo por década. Aclarar qué se hace con películas de varios directores. La clave es el `id`, así que los títulos repetidos no molestan. `FN-X06` lo hace en un job con un mapa por director en el reducer de cada década. [FN-X06] |
| Reviewer "ochentoso" más popular [FN-X02, p. 19] [FN-X06] | Filtra películas estrenadas entre 1980 y 1989; por cada review emite `(username, likes)`; el reducer suma. | Quedarse con el máximo. Coincide con `FN-X06`. [FN-X06] |

## APIs

**Tres características de REST.** Cliente-servidor, *stateless* y *cacheable*. [API-T01, p. 45] [API-T01, p. 46] [API-T01, p. 47] La cátedra lista también el sistema en capas. [API-T01, p. 48]

**Batch loader.** Pedir una lista cuyo contenido requiere una consulta más por elemento produce el problema de N+1 queries. [API-T02, p. 20] El batch loader acumula los pedidos a un campo y hace un único llamado con los N ids, para que la implementación los resuelva juntos. [API-T02, p. 21]

**API basada en eventos.** La comunicación con el cliente se inicia cuando ocurre el evento, no con un pedido del cliente. [API-T02, p. 29] Ejemplos: webhooks, WebSockets, Server-Sent Events y pub/sub con un broker como Kafka o RabbitMQ. [API-T02, p. 30] [API-T02, p. 31] [API-T02, p. 32] [API-T02, p. 33] La respuesta de `FN-X05` da una idea, pero no nombra ningún mecanismo concreto. [FN-X05] `FN-X02` agrega *client-side polling*, que no está en las láminas. [FN-X02, p. 9]

## gRPC

- **Stub:** proxy del servicio remoto en el cliente; recibe la invocación y sus parámetros, los envía por la red y entrega el resultado. [GR-T01, p. 28]
- **Skeleton:** proxy del lado servidor; interpreta el pedido, obtiene los parámetros e invoca al objeto remoto. [GR-T01, p. 29]
- **Servant:** implementación local de la lógica del servicio en el servidor. [GR-T01, p. 37]
- **Serializar y marshalizar:** serializar convierte el estado de un objeto en bytes; marshalizar codifica además la definición del objeto, o cómo encontrarla. Los inversos son deserializar y *unmarshalling*. En algunos lenguajes se usan como sinónimos. [GR-T01, p. 35]
- **Tipos de stub:** bloqueante, `FutureStub` y asincrónico con observers; el material también menciona `BlockingV2Stub`. [GR-T01, p. 45]
- **`repeated` frente a `stream`:** `repeated` modifica un campo dentro de un mensaje; `stream`, la entrada o salida del método. [GR-T03, p. 7] [GR-T03, p. 8]

## NoSQL

**CAP.** No se pueden tener consistencia, disponibilidad y tolerancia a particiones a la vez; como estas herramientas escalan horizontalmente, la elección queda entre consistencia y disponibilidad, y en general eligen disponibilidad con consistencia eventual. [NS-T01, p. 8] [FN-X02, p. 15]

**Bases columnares.** Son eficientes para consultas **analíticas o de agregación** sobre pocas columnas: leen sólo esas columnas en lugar de hacer un *full scan*, y los datos homogéneos de cada columna se comprimen mejor. [NS-T01, p. 38] [NS-T01, p. 39]

**Redis.** A diferencia de un key-value clásico, permite tipar los valores (listas, sets, hashes, contadores) y operar con su semántica. [NS-T01, p. 19] `FN-X02` dice al mismo tiempo que Redis agrega semántica y que sus valores son opacos: lo opaco es el valor de un key-value genérico. [NS-T01, p. 13] [FN-X02, p. 15]

**HBase.** La cátedra la presenta como consistente en lecturas y escrituras. [NS-T01, p. 42] [NS-T01, p. 47] La explicación de `FN-X02` (replicación *master/slave*) no está en las láminas. [FN-X02, p. 15]

**Cassandra.** No tiene master: el cliente escribe en cualquier nodo, que actúa como coordinador, y el dato se replica en tantos nodos consecutivos del anillo como indique el factor de replicación del *keyspace*. [NS-T01, p. 51] [NS-T01, p. 53] Cada operación elige cuántas réplicas deben confirmar (`ONE`, `QUORUM`, `ALL`, etc.). [NS-T01, p. 54] El `WHERE` sólo admite campos de la *primary key*, por eso se diseña una tabla por consulta. [NS-T01, p. 56] [FN-X02, p. 15] La respuesta de Campus dice lo mismo. [FN-X07, p. 24] El diagrama de escritura de `FN-X02` (commit log, memtable y SSTable) es correcto como descripción de un LSM Tree [NS-T01, p. 11], pero no está en las láminas de Cassandra. [FN-X02, p. 16]

## Relación con otras páginas

- Preguntas de repaso por unidad: [Preguntas de repaso](../repaso/preguntas.md).
- Los ejercicios de las presentaciones resueltos: [`practica/`](../../practica/README.md).
