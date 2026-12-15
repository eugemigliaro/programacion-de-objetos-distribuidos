# Apuntes de final

Los [doce apuntes](README.md) condensados en uno, para leer de corrido **antes de ponerse a resolver finales**. Cada tema tiene lo mínimo que hay que saber y, si ya se tomó, una **respuesta modelo** para escribir en el examen. Si algo no se entiende, al principio de cada parte está el enlace al apunte completo.

- Las respuestas salen de las láminas de la cátedra. Lo que no está ahí va marcado como *(conocimiento general)* o *(inferencia)*.
- Las fuentes `FN-*` son exámenes recopilados por alumnos: sirven para saber qué se pregunta, no como respuesta oficial.

**Contenido:** [1. El examen](#1-el-examen) · [2. Concurrencia](#2-concurrencia) · [3. Analizar código](#3-analizar-código-concurrente) · [4. Almacenamiento distribuido](#4-almacenamiento-distribuido) · [5. Hazelcast](#5-hazelcast) · [6. MapReduce](#6-mapreduce) · [7. APIs](#7-apis) · [8. gRPC](#8-grpc) · [9. NoSQL](#9-nosql) · [10. Sistemas distribuidos y streaming](#10-sistemas-distribuidos-big-data-y-streaming) · [11. Errores que restan puntos](#11-errores-que-restan-puntos) · [12. Lo que dejó de tomarse](#12-lo-que-dejó-de-tomarse)

## 1. El examen

Desde 2023 son **10 preguntas**: teoría corta, análisis de código concurrente y una o dos de MapReduce "en palabras". Se conocen ocho exámenes completos, cuatro de 2018 a 2021 y cuatro desde 2023. Cuántos traen cada tema: [FN-X03] [FN-X04] [FN-X05] [FN-X06] [FN-X07]

| Tema | Desde 2023 (de 4) | 2018 a 2021 (de 4) | Dónde |
|---|---|---|---|
| MapReduce "en palabras" | 4 | 4 | [6](#6-mapreduce) |
| Split brain | 4 | 3 | [5](#split-brain) |
| Analizar una clase concurrente | 3 | 4 | [3](#3-analizar-código-concurrente) |
| Consistencia eventual | 3 | 3 | [4](#consistencia) |
| Tres características de REST | 3 | 0 | [7](#rest) |
| Batch loader de GraphQL | 3 | 0 | [7](#graphql) |
| Elasticidad | 2 | 2 | [4](#elasticidad-y-tolerancia-a-fallos) |
| Combiner (función o `reset`) | 2 | 2 | [6](#combiner) |
| Bases columnares | 2 | 0 | [9](#bases-columnares) |
| Livelock | 2 | 0 | [2](#liveness-deadlock-livelock-y-starvation) |
| Cassandra | 1 | 2 | [9](#cassandra) |
| Dueño de una partición en Hazelcast | 1 | 1 | [5](#particiones-dueño-y-réplicas) |
| Teorema CAP | 0 | 2 | [9](#cap) |

Desde 2023 salieron una sola vez: stub de gRPC, factor de replicación, particionado y replicación, API de eventos, objetos inmutables y `ExecutorService`. El detalle por examen está en [Examen final](../temas/examen-final.md#qué-se-repite).

**Cómo contestar.** Tres o cuatro oraciones alcanzan, pero completas: definición, por qué pasa y qué consecuencia tiene. Si la consigna tiene varias partes ("justifique y proponga una solución"), contestá **todas**. Una frase sin terminar sobre el combiner valió 3 de 5. [FN-X07, p. 2] [FN-X07, p. 3]

## 2. Concurrencia

Completo en los apuntes [1](01-concurrencia-y-threads.md), [2](02-thread-safety.md) y [3](03-alternativas-a-la-sincronizacion.md).

### Threads y ejecutores

- **Proceso:** programa en ejecución con memoria y recursos propios. **Thread:** subunidad de ejecución que **comparte** la memoria del proceso; es más barato de crear y de cambiar de contexto. [PC-T01, p. 3] [PC-T01, p. 19]
- **Secuencial:** cada proceso corre completo. **Intercalado:** se reparte un núcleo en *time slices*; todos empiezan antes y aprovechan tiempos cedidos, pero **un proceso solo no gana nada**. **Concurrente:** el programa se divide en threads. [PC-T01, p. 7] [PC-T01, p. 12] [PC-T01, p. 16] [PC-T01, p. 18]
- **Concurrente ≠ paralelo:** concurrente es avanzar en períodos superpuestos (puede ser en un núcleo); paralelo es ejecutar a la vez en varios núcleos. [PC-T01, p. 18]
- `start()` crea el thread, que ejecuta `run()`. Se prefiere `Runnable` a extender `Thread` porque Java no tiene herencia múltiple. [PC-T01, p. 21] [PC-T01, p. 22]
- `Runnable`: tarea sin resultado. `Callable<V>`: devuelve un valor y puede lanzar excepciones. `Future<V>`: el resultado pendiente; `get()` **bloquea**, `isDone()` no. [PC-T01, p. 33] [PC-T01, p. 34]

> **¿Para qué sirve un `ExecutorService`?** Permite lanzar tareas `Runnable` y `Callable` sin manejar los threads a mano. Cada tarea enviada devuelve un `Future`, con el que se espera, consulta o cancela. Además ejecuta colecciones de tareas (`invokeAll`, `invokeAny`), administra el ciclo de vida (`shutdown`, `awaitTermination`) y, con un *thread pool*, reutiliza threads en lugar de crear uno por tarea. [PC-T01, p. 35] [PC-T01, p. 36] [PC-T01, p. 37] [PC-T01, p. 39]

Cierre recomendado: `shutdown()` → `awaitTermination(plazo)` → si no terminó, `shutdownNow()`. [PC-T01, p. 38]

### Los dos errores de memoria compartida

| Error | Qué pasa | Ejemplo | Se arregla con |
|---|---|---|---|
| **Interferencia** | Dos threads se pisan y se pierde una actualización. | `c++` son tres pasos: leer, sumar, escribir. | Exclusión mutua o atómicos. |
| **Visibilidad** | Un thread no ve lo que otro ya escribió. | `while (!done)` con `done` común. | Una relación *happens-before*. |

[PC-T02, p. 11] [PC-T02, p. 12] [PC-T02, p. 15]

***Happens-before*** es la garantía de que una acción ocurre antes que otra y sus efectos se ven. Java la da en cinco casos: orden del programa dentro de un thread; liberar un monitor → adquirir **el mismo** monitor; escribir una `volatile` → leerla; `start()` → acciones del thread; acciones del thread → `join()` sobre él. [PC-T02, p. 14]

### Herramientas

| Herramienta | Qué da | Ojo con |
|---|---|---|
| `volatile` | Visibilidad. Alcanza para un flag. | **No** vuelve atómico a `c++`. [PC-T02, p. 15] |
| `synchronized (obj)` | Exclusión mutua **y** visibilidad, entre los que usan el **mismo** objeto. Reentrante. | No tiene timeout. [PC-T02, p. 16] [PC-T02, p. 17] [PC-T02, p. 18] |
| Método `synchronized` | Equivale a `synchronized (this)` en todo el cuerpo. Si es `static`, usa el objeto `Class`. | Son monitores distintos: no se excluyen entre sí. [PC-T02, p. 18] [PC-T02, p. 19] |
| `ReentrantLock`, `ReadWriteLock` | Lo mismo, con `tryLock` y plazo; muchos lectores o un escritor. | `unlock()` siempre en `finally`. [PC-T02, p. 21] |
| `AtomicInteger`, `AtomicLong`… | Operaciones atómicas sin locks. | [PC-T02, p. 22] |
| `ConcurrentHashMap` y otras | Cada operación **suelta** es segura. | La **secuencia** de dos operaciones no lo es. [PC-T02, p. 24] *(conocimiento general)* |
| `Semaphore` · `CountDownLatch` · `CyclicBarrier` | *n* permisos · esperar *n* avisos · *n* threads que se esperan entre sí. | [PC-T02, p. 30] |

### Liveness: deadlock, livelock y starvation

| | Qué hacen los threads | ¿Hay actividad? |
|---|---|---|
| **Deadlock** | Cada uno tiene un lock y espera el del otro, para siempre. | No |
| **Livelock** | Liberan, esperan, reintentan y vuelven a chocar. | Sí, sin progreso |
| **Starvation** | Uno nunca consigue el recurso, porque siempre lo tienen otros. | Sí, para los demás |

[PC-T02, p. 26] [PC-T02, p. 27] [PC-T02, p. 29]

> **¿Cómo se produce un livelock?** Aparece al intentar evitar un deadlock. Dos threads necesitan dos locks; cada uno toma el primero y, si no consigue el segundo, **libera el que tiene, espera y reintenta**. Si los dos repiten lo mismo al mismo ritmo, el ciclo puede ser infinito: los threads están activos, pero ninguno progresa. En un deadlock, en cambio, quedan bloqueados. [PC-T02, p. 27] [PC-T02, p. 28]

El deadlock se evita tomando los locks **siempre en el mismo orden**, con `tryLock` y plazo, o con un único lock *(conocimiento general)*.

### Alternativas a sincronizar

> **¿Por qué son preferibles los objetos inmutables?** Porque su estado no cambia después de creados: ningún thread puede corromperlos ni verlos a medio modificar, y se comparten **sin sincronizar**. Para lograrlo: campos `private final`, sin setters, clase o métodos `final`, y **no dejar escapar referencias mutables** (copia defensiva al recibir y al devolver). [PC-T03, p. 4] [PC-T03, p. 5] [PC-T03, p. 7]

- **Pub/sub con colas:** el productor publica en una cola compartida y el consumidor lee. Reduce la dependencia entre threads, el tiempo ocioso y los errores de locks. [PC-T03, p. 9] [PC-T03, p. 10]
- **Particionar:** cada worker procesa su parte, sin interferencia, y al final se combinan los parciales. Lo difícil es que la tarea sea particionable. Es la idea de MapReduce. [PC-T03, p. 18] [PC-T03, p. 19]
- **`parallelStream()`:** no garantiza orden; los lambdas no deben tener estado ni efectos laterales. Con pocos datos puede ser más lento que el secuencial. [PC-T03, p. 24] [PC-T03, p. 25]
- **Tareas programadas:** `scheduleAtFixedRate` mide entre **inicios**; `scheduleWithFixedDelay`, desde el **fin** de una hasta el inicio de la siguiente. [PC-T03, p. 30]
- **`CompletableFuture`:** un `Future` que se puede completar a mano y encadenar. `thenApply` transforma el valor, `thenCompose` encadena otro futuro, `thenCombine` junta dos, `exceptionally` recupera de un error. [PC-T03, p. 33] [PC-T03, p. 36] [PC-T03, p. 37] [PC-T03, p. 39]

## 3. Analizar código concurrente

La pregunta es siempre parecida: "¿es apto para un ambiente concurrente? Justifique y, si no lo es, proponga una solución".

### Qué mirar

1. ¿Qué campos son **compartidos y mutables**? Si no hay ninguno, es apta.
2. ¿**Todas** las lecturas y escrituras de ese campo usan el **mismo** monitor?
3. ¿Hay secuencias que deberían ser atómicas (comprobar y después actuar)?
4. ¿El lock es `private final` y no es `null`?
5. ¿Se toman dos locks? ¿Siempre en el mismo orden?
6. ¿Se **escapa** una referencia mutable por un getter o un constructor?

Respondé en tres partes: **veredicto**, **escenario** (qué hace el thread A, qué hace el B, qué sale mal) y **solución**.

### Casos que ya se tomaron

**`Servlet`: dos monitores distintos.** Está en cinco de los ocho exámenes. `responseRequest` hace `counter++` dentro de `synchronized (lockCounterLock)`, y `getCount()` es un método `synchronized`. [FN-X04] [FN-X05] [FN-X07, p. 2] [FN-X07, p. 15] [FN-X07, p. 22]

> **¿Está protegido `counter`?** No. La escritura usa el monitor de `lockCounterLock` y la lectura, el de `this`. Como son monitores distintos, no se excluyen ni hay *happens-before* entre ellos: `getCount()` puede devolver un valor viejo. Se corrige usando el mismo lock en los dos accesos. [PC-T02, p. 14] [PC-T02, p. 16] [PC-T02, p. 19]

```java
private final Object lock = new Object();
private int counter;

public void responseRequest(Request request) {
    synchronized (lock) { counter++; }
}
public int getCount() {
    synchronized (lock) { return counter; }
}
```

Detalle extra: en el original el lock nunca se inicializa, y `synchronized` sobre `null` lanza `NullPointerException` *(conocimiento general)*.

> **Verdadero o falso: "`synchronized (lockCounterLock)` indica que ningún otro código puede modificar la variable `lockCounterLock`".** **Falso.** El bloque adquiere el monitor del objeto referenciado y sólo frena a quien pida ese mismo monitor. No protege la variable: cualquier código puede reasignarla, y por eso conviene que sea `final`. [PC-T02, p. 16] [FN-X07, p. 15]

**`Friend`: deadlock.** `bow` y `bowBack` son `synchronized`, y `bow` llama a `bower.bowBack(this)`. [FN-X06]

> **No es apta.** Si un thread ejecuta `f1.bow(f2)` y otro `f2.bow(f1)`, el primero toma el monitor de `f1` y el segundo el de `f2`. Cada uno necesita el del otro para llamar a `bowBack`: **deadlock**. Se corrige con un lock compartido por todas las instancias, que serializa las reverencias, o tomando los dos monitores siempre en el mismo orden. [PC-T02, p. 26] *(la corrección es inferencia)*

```java
private static final Object LOCK = new Object();

public void bow(Friend bower) {
    synchronized (LOCK) {                 // reentrante: bowBack vuelve a tomarlo
        System.out.format("%s: %s has bowed to me!%n", name, bower.getName());
        bower.bowBack(this);
    }
}
public void bowBack(Friend bower) {
    synchronized (LOCK) {
        System.out.format("%s: %s has bowed back to me!%n", name, bower.getName());
    }
}
```

**`States`: referencia que escapa.** Tiene un `private final String[]` y un getter que lo devuelve. [FN-X04] [FN-X07, p. 7]

> **Riesgo:** `final` protege la referencia, no el contenido. Cualquier thread puede hacer `getStates()[0] = "x"` y alterar los valores para todos. **Solución:** devolver una copia (`states.clone()`) o guardar una lista no modificable (`List.of(...)`). [PC-T03, p. 5] [PC-T03, p. 7]

**El resto, en una tabla:**

| Clase | Veredicto | Por qué | Solución |
|---|---|---|---|
| **`Locker`** con `ConcurrentHashMap`: `if (!containsKey) put` [FN-X09, p. 27] | No apta | Dos threads ven la clave ausente y los dos reciben `true`. El mapa es seguro; la secuencia no es atómica. | `return locks.putIfAbsent(path, "locked") == null;` |
| **Pila**: `push` y `pop` sincronizados, `peek` e `isEmpty` no [FN-X07, p. 16] | No apta | `peek` e `isEmpty` leen `size` sin el monitor que lo protege. | El mismo lock en los cuatro. |
| **`CountingFactorizer`**: `synchronized (count)` con `Long count` y `++count` [FN-X09, p. 23] | No apta | `++count` apunta a **otro** `Long`: los threads usan monitores distintos. | Lock `final` o `AtomicLong`. |
| **`StringBuffer`** propio: `append` devuelve una instancia nueva [FN-X07, p. 22] | **Apta** | Es inmutable: nadie modifica el estado. | Para la receta completa, campos y clase `final`. |

> **¿Por qué no conviene `synchronized` en la firma del método?** Porque sincroniza todo el cuerpo sobre `this` y vuelve serial al servicio: cada cliente espera a todos los anteriores. La sección crítica debe ser lo más chica posible. Se justifica sólo en métodos muy cortos, como actualizar una variable y volver. [PC-T02, p. 18] [PC-T02, p. 19] [FN-X07, p. 20]

## 4. Almacenamiento distribuido

Completo en el [apunte 7](07-almacenamiento-distribuido.md).

### Particionado y replicación

> **¿Qué son y para qué se usan?** **Particionar** es dividir los datos entre los nodos: permite guardar lo que no entra en uno solo y hace más eficientes las lecturas y escrituras. Exige coordinar dónde está cada partición, y una mala estrategia deja los datos **sesgados** en pocos nodos. **Replicar** es guardar copias de cada partición en otros nodos: si uno cae, los datos no se pierden. Su propósito es la **tolerancia a fallos**; el costo es mantener la **consistencia** entre copias. [HZ-T01, p. 4] [HZ-T01, p. 5] [HZ-T01, p. 6] [HZ-T01, p. 7]

### Consistencia

Al replicar hay que decidir **cuándo se considera escrito un dato**: en la principal, en la principal y una réplica, o en todas. La **consistencia en escritura** es cuántas copias confirman antes de avisarle al cliente; la **consistencia en lectura**, cuántas tienen que reportar el mismo valor. [HZ-T01, p. 7] [HZ-T01, p. 9]

> **¿Qué es la consistencia eventual?** Después de una escritura, **si no hay escrituras nuevas**, pasado cierto tiempo todas las lecturas reflejan el último valor escrito, porque todas las réplicas convergen. Mientras tanto, una lectura puede devolver un dato desactualizado (*stale*). **No hay un plazo garantizado.** Se opone a la consistencia **estricta**, donde toda escritura es visible de inmediato para todos. Se acepta para ganar disponibilidad y velocidad. [HZ-T01, p. 11] [HZ-T01, p. 43] [NS-T01, p. 8] [NS-T01, p. 9]

> **¿Cómo afecta el factor de replicación a la latencia y a la consistencia?** El **factor de replicación** es cuántas copias se guardan de cada dato. Más copias dan más tolerancia a fallos, pero son más copias para mantener iguales. El efecto sobre la escritura depende de **cuántas tienen que confirmar** antes de responder:
>
> - si se espera a **todas**, sube la latencia y mejora la consistencia;
> - si se espera a **una**, la latencia es baja, pero otra réplica puede devolver un dato viejo (consistencia eventual), y si el nodo cae antes de replicar se pierde la escritura *(inferencia)*.
>
> [HZ-T01, p. 9] [HZ-T01, p. 39] [HZ-T01, p. 43] [NS-T01, p. 9] [NS-T01, p. 53] [NS-T01, p. 54]

### Elasticidad y tolerancia a fallos

> **¿Qué significa que un sistema sea elástico?** Que se pueden **agregar o quitar nodos sin apagar el cluster**, y que pasan a participar (o dejan de hacerlo) de forma transparente. Al agregar uno, el cluster lo detecta, le asigna particiones primarias y de backup, coordina la transferencia y lo marca disponible. Al quitarlo, sus particiones se reasignan. [HZ-T01, p. 13] [HZ-T01, p. 14] [FN-X07, p. 11]

**Tolerancia a la pérdida de datos:** se logra replicando. Si un nodo cae, una réplica pasa a ser la principal y se crea otra para reponerla. Lo coordina un master, que puede ser un nodo especial (HDFS) o cualquiera (Hazelcast). [HZ-T01, p. 6] [HZ-T01, p. 14] [HZ-T01, p. 40]

### HDFS

File system distribuido de Hadoop, para **archivos muy grandes** y hardware barato. [HZ-T01, p. 17]

- Parte los archivos en **bloques de 128 MB**, replicados. El **Name Node** es el índice (qué bloques forman cada archivo y dónde están); los **Data Nodes** guardan los bloques y reportan cada 3 s. [HZ-T01, p. 19] [HZ-T01, p. 20] [HZ-T01, p. 22]
- **Problemas:** el Name Node es un SPOF (resuelto con HA en 3.x), el acceso aleatorio es ineficiente y muchos archivos chicos lo degradan. [HZ-T01, p. 23]

## 5. Hazelcast

Completo en el [apunte 8](08-hazelcast.md).

Es un **grid de datos en memoria, distribuido**, con colecciones que respetan las interfaces de Java (`IMap`, `IList`, `IQueue`, `ITopic`). Un `HashMap` común no se distribuye. [HZ-T01, p. 26] [HZ-T01, p. 27]

- **Member:** guarda datos y ejecuta tareas. **Lite member:** no guarda datos; lanza tareas y registra *listeners*. **Native client:** no es nodo; se conecta como cliente. [HZ-T01, p. 32]
- Es ***peer-to-peer***, sin master fijo y por eso **sin SPOF**. El nodo **más antiguo** es el **coordinador**; si cae, lo reemplaza el siguiente más antiguo. [HZ-T01, p. 33] [HZ-T01, p. 34]

### Particiones, dueño y réplicas

> **Por defecto, ¿cómo se selecciona al nodo dueño de una partición?** Las **271 particiones** se distribuyen uniformemente entre los nodos, así que cada uno es dueño de aproximadamente 271 / cantidad de nodos. La asignación la hace el **coordinador** (el nodo más antiguo) y la guarda en una **tabla de particiones**, que dice quién es dueño y quién backup de cada una y se replica en todos los nodos. Cuando entra o sale un nodo, la recalcula y la redistribuye. [HZ-T01, p. 33] [HZ-T01, p. 34] [HZ-T01, p. 35] [HZ-T01, p. 38] [FN-X07, p. 28]

Son dos preguntas distintas, y confundirlas valió **0**: [FN-X07, p. 27] [FN-X07, p. 28]

| Pregunta | Respuesta |
|---|---|
| ¿En qué partición cae una **clave**? | `hash(clave) % 271` (lo que la lámina llama *consistent hashing*). [HZ-T01, p. 36] |
| ¿Qué **nodo** es dueño de una **partición**? | El que le asignó el coordinador en la tabla. [HZ-T01, p. 34] |

**Réplicas:** por defecto hay **una** y es **sincrónica** (la escritura espera). Las **asincrónicas** responden más rápido, pero sólo garantizan consistencia eventual. Principal y réplica nunca quedan en el mismo nodo. Si cae el dueño, su réplica pasa a ser la principal y se crea otra. [HZ-T01, p. 39] [HZ-T01, p. 40] [HZ-T01, p. 43]

### Split brain

La pregunta más repetida: está en **siete de los ocho** exámenes. El enunciado es "Explique el concepto de split brain. ¿Puede ocurrir utilizando Hazelcast? Si es así, ¿cómo?". Como el "¿cómo?" es ambiguo, conviene contestar **cómo ocurre y cómo se resuelve**.

> **Qué es.** Por un **problema de comunicación de red**, el cluster queda dividido en dos partes autónomas. Los nodos no se cayeron: cada parte sigue operando como un cluster independiente y acepta lecturas y escrituras. El problema aparece al reconectarse, porque la misma clave puede tener valores distintos en cada parte y hay que decidir cómo combinarlos.
>
> **¿Puede ocurrir en Hazelcast?** Sí, por ejemplo si los nodos están en dos redes y se corta la conexión entre ellas. Hazelcast lo resuelve así:
>
> 1. elige como **líder** al más viejo de los dos líderes;
> 2. decide **qué cluster se integra** al otro: el más chico, o según una función;
> 3. cada miembro de ese cluster **pausa** su operación, **cierra** su conexión, **se une** al otro, pide el **merge** de los mapas de los que es dueño y **reanuda**.
>
> Qué valor gana en cada mapa lo decide la ***merge policy*** configurada (por ejemplo, el actualizado más recientemente). Las otras colecciones no se combinan: queda una de las dos versiones.
>
> [HZ-T01, p. 49] [HZ-T01, p. 50] [HZ-T01, p. 51] [FN-X07, p. 10] [FN-X07, p. 27]

**No lo causa la caída del coordinador**: en ese caso asume el siguiente más antiguo y el cluster sigue siendo uno. [HZ-T01, p. 34]

### Configuración y serialización

- Se configura por XML, Java, propiedades o Spring. *Discovery* por **multicast** (no recomendado en producción) o **TCP/IP**. El `<group>` separa clusters que comparten red. Por mapa: `backup-count`, `async-backup-count`, `read-backup-data` y `merge-policy`. [HZ-T01, p. 45] [HZ-T01, p. 46] [HZ-T01, p. 47] [HZ-T01, p. 48] [HZ-T01, p. 51]
- Todo lo que se guarda **viaja por la red**, así que debe ser serializable. Se recomienda `DataSerializable`: constructor vacío y leer en el mismo orden en que se escribe. Si se usa como clave en MapReduce, también `equals` y `hashCode`. [HZ-T01, p. 69] [HZ-T01, p. 70] [HZ-T01, p. 71] [HZ-T03, p. 27]
- `map.executeOnKey(clave, processor)` modifica una entrada de forma **atómica** en su nodo dueño. [HZ-T01, p. 76]

## 6. MapReduce

Completo en el [apunte 9](09-mapreduce.md). Aparece en **todos** los exámenes, a veces dos veces.

### El modelo

Procesa grandes volúmenes en paralelo, trabajando sobre los datos locales de cada nodo. Todo es clave/valor. [HZ-T02, p. 2] [HZ-T02, p. 3] [HZ-T02, p. 4]

| Etapa | Qué hace | En SQL |
|---|---|---|
| **Map** | Recibe un par y emite **0, 1 o más** pares. Filtra, proyecta, expande o multiplica. | `SELECT`, `WHERE` |
| **Shuffle** (lo hace el framework) | Junta todos los valores de la misma clave y los manda a su reducer por la red. | `GROUP BY` |
| **Reduce** | Uno **por clave**: recibe todos sus valores y emite un resultado. | `SUM`, `COUNT`, `MAX`, `HAVING` |
| **Post-proceso** | Ordenar, top *n*. En Hazelcast, un **collator**, que corre en el cliente. | `ORDER BY`, `LIMIT` |

[HZ-T02, p. 5] [HZ-T02, p. 7] [HZ-T02, p. 11] [HZ-T02, p. 12] [HZ-T02, p. 24] [HZ-T03, p. 15] [HZ-T03, p. 16]

**No hay orden global dentro del modelo:** cada reducer ve sólo su clave. Se ordena en el post-proceso o con un segundo job. [HZ-T02, p. 24]

### Cómo resolver la consigna

Por **cada job** piden cinco cosas: comportamiento del mapper, clave y valor que emite, comportamiento del reducer, clave y valor que emite, y si hay post-proceso. [FN-X03]

1. Pensá la consulta en SQL. El `WHERE` es el **filtro** del mapper; el `GROUP BY`, la **clave**; la agregación, el **reducer**; `ORDER BY` y `LIMIT`, el **post-proceso**.
2. Si agrupa por dos cosas, usá una **clave compuesta**. Si un registro aporta a varios grupos (una película con varios directores), emití **varios pares**.
3. Si pide "el mayor **de cada** grupo", después de sumar falta un paso: un **segundo job** con el grupo como clave, un mapa dentro del reducer o un post-proceso.
4. Releé la consulta y verificá que la salida la responda **entera**.

| La consulta pide… | El reducer… |
|---|---|
| Cantidad o total | suma (de unos o de montos) |
| Cantidad de **distintos** | junta un **conjunto** y emite su tamaño |
| Máximo de un valor **acumulado** (likes en cada retweet) | toma el **máximo**, no suma |
| Promedio | suma y divide al final |

### Ejemplo completo: molinetes

"Estación con más pasajeros de cada línea en 2023, con el total, ordenado por línea". Registros: `id → (estación, línea, fechaHora, pasajeros)`. [FN-X04] [FN-X05]

> **Job 1**
>
> - **Mapper:** descarta las mediciones que no son de 2023. Por cada una de las restantes emite clave `(línea, estación)` y valor `pasajeros`.
> - **Reducer:** suma los pasajeros. Emite clave `(línea, estación)` y valor `total`.
>
> **Job 2**
>
> - **Mapper:** recibe la salida anterior y emite clave `línea` y valor `(estación, total)`.
> - **Reducer:** se queda con la estación de mayor total. Emite clave `línea` y valor `(estación, total)`.
>
> **Post-proceso:** ordenar alfabéticamente por línea.

También vale en **un solo job**: el mapper emite `(línea, (estación, pasajeros))` y el reducer suma por estación en un mapa y devuelve la mayor. [FN-X06] Lo que no puede faltar es **elegir la mayor por línea**: a un alumno que sólo sumó le marcaron "no está sacando cual es la estación más concurrida de cada linea". [FN-X05]

### Las otras consultas que se tomaron

| Consulta | Mapper emite | Reducer | Después |
|---|---|---|---|
| **Árboles:** top 10 barrios con más especies distintas [FN-X03] [FN-X06] | `(barrio, especie)` | tamaño del **conjunto** de especies | ordenar desc., tomar 10 |
| **Vuelos:** top 10 destinos de despegues desde EZE [FN-X04] | filtra tipo Despegue **y** origen EZE; `(destino, 1)` | suma | ordenar desc., tomar 10 |
| **Películas:** director más taquillero por década [FN-X03] | `((década, director), taquilla)`, **un par por director** | suma | job 2: `(década, (director, total))` y máximo |
| **Películas:** reviewer "ochentoso" más popular [FN-X06] [FN-X07, p. 7] | filtra estrenos de 1980 a 1989; `(username, likes)`, **un par por review** | suma | quedarse con el mayor |
| **Ventas:** promedio diario por año y ciudad [FN-X07, p. 14] | `((año, ciudad), monto)` | suma y divide por 365 | nada |
| **Ventas:** año de mayor venta de cada ciudad [FN-X07, p. 28] | `(ciudad, (año, monto))` | suma por año en un mapa, devuelve el mayor | nada |
| **Retweets:** ranking de tweets por likes [FN-X07, p. 23] | `(idTweetOriginal, likes)` | **máximo** | ordenar desc. |
| **Retweets:** top 10 usuarios que llegaron a más gente [FN-X07, p. 13] | `(autorOriginal, seguidoresDelQueRetuiteó)` | suma | ordenar desc., tomar 10 |
| **Retweets:** veces que se tuiteó (no retuiteó) cada hashtag [FN-X07, p. 4] | `(hashtag, idTweetOriginal)`, un par por hashtag | tamaño del **conjunto** de ids | nada |
| **Departamentos** que aparecen en al menos *n* provincias [FN-X02, p. 11] | `(departamento, provincia)` | tamaño del **conjunto** de provincias | filtrar ≥ *n*, ordenar desc. |

Si la consigna habla de MapReduce **genérico**, escribí "procesamiento posterior": el collator es de Hazelcast. [FN-X07, p. 24] Si hay una ambigüedad (¿cuánto suma cada codirector?), **aclará el supuesto**.

### Combiner

> **¿Cuál es la función del combiner?** Es un paso **opcional** que funciona como un reducer **en el mismo nodo del mapper**: acumula los valores de cada clave antes de mandarlos. Así viaja `("the", 1000000)` en lugar de un millón de `("the", 1)`, y **no se congestiona la red**. No espera todos los valores: emite resultados parciales por *chunk*. Su tipo de salida debe coincidir con el de entrada del reducer. [HZ-T03, p. 8] [HZ-T03, p. 9] [HZ-T03, p. 12]

> **¿Por qué hay que implementar `reset()`?** Porque la misma instancia procesa varios chunks. Al completar uno, `finalizeChunk` emite el parcial y después se llama a `reset`, que vuelve el acumulador a su estado inicial. Sin eso, el chunk siguiente arrastraría la suma anterior y el reducer contaría valores dos veces. [HZ-T03, p. 11] [HZ-T03, p. 12] [FN-X07, p. 12]

- **Sirve** para sumas, conteos, máximos y mínimos. **No sirve tal cual** para promedios (hay que emitir suma y cantidad) ni para contar distintos (hay que emitir el conjunto parcial). *(inferencia)*
- Ciclo de vida: `beginCombine` (una vez) → `combine` (por valor) → `finalizeChunk` y `reset` (por chunk) → `finalizeCombine` (una vez). [HZ-T03, p. 12]

### API de Hazelcast, por si preguntan

`JobTracker` → `newJob(KeyValueSource)` → `.keyPredicate()` → `.mapper()` → `.combiner()` → `.reducer()` → `.submit(collator)`, que devuelve un `ICompletableFuture`. Reducer y combiner se crean con una **factory**, porque hay uno por clave. Todos los nodos necesitan las clases en el CLASSPATH. [HZ-T02, p. 15] [HZ-T02, p. 17] [HZ-T02, p. 18] [HZ-T02, p. 19] [HZ-T02, p. 21] [HZ-T03, p. 6] [HZ-T03, p. 13] [HZ-T03, p. 18]

## 7. APIs

Completo en el [apunte 10](10-apis-alternativas.md).

### REST

Estilo arquitectónico basado en **recursos** (sustantivos) sobre HTTP, a diferencia de RPC, que modela **acciones** (verbos): `POST /authors` frente a `createAuthor(name)`. [API-T01, p. 43] [API-T01, p. 44]

> **Tres características de las APIs REST.**
>
> 1. **Cliente-servidor:** separa responsabilidades. La dependencia es a través del mensaje, así que se puede cambiar un lado sin afectar al otro.
> 2. **Stateless:** el estado de la petición lo mantiene el cliente y el servidor recibe todo en cada pedido. Por eso distintas instancias pueden atender llamadas sucesivas del mismo cliente, y el servicio escala.
> 3. **Cacheable:** los recursos se deben poder cachear mientras tenga sentido, lo que optimiza la comunicación.
>
> [API-T01, p. 45] [API-T01, p. 46] [API-T01, p. 47] [API-T01, p. 61]

Las otras: sistema en **capas**, **interfaz uniforme** (recursos identificados, representaciones, mensajes autodescriptivos y HATEOAS: links para descubrir el resto) y **código a demanda**, en desuso. [API-T01, p. 48] [API-T01, p. 49] [API-T01, p. 50]

**Desventajas:** cuesta modelar lo que no es un sustantivo o un CRUD, y si cada cliente necesita otra parte del recurso se termina con muchos endpoints o con uno que devuelve de más. [API-T01, p. 62]

### GraphQL

Lenguaje de consulta para APIs, con esquema tipado y una sola URL, donde **el cliente elige qué campos recibir**. Operaciones: *query*, *mutation* y *subscription*. Un **resolver** por campo permite juntar datos de varias fuentes. [API-T02, p. 4] [API-T02, p. 5] [API-T02, p. 7] [API-T02, p. 18]

> **¿Cuál es la utilidad del batch loader?** Mitigar el problema de las **N+1 consultas**: se pide una lista (1 consulta) y, para resolver un campo de cada elemento, se hace otra por cada uno (N consultas). El batch loader **acumula** los pedidos a ese campo y, en lugar de N llamados con un elemento, hace **un llamado con los N elementos** juntos. Ejemplo: 100 posts y el autor de cada uno son 2 consultas en lugar de 101. [API-T02, p. 20] [API-T02, p. 21]

### APIs de eventos

> **¿Qué significa que una API sea basada en eventos?** Que la comunicación **se inicia cuando ocurre el evento**, no cuando el cliente pregunta. El cliente se suscribe una vez y después recibe los eventos. Ejemplo: un **webhook** de pagos, donde el sistema hace un request HTTP a la URL que configuró el cliente cada vez que se acredita un pago. [API-T02, p. 29] [API-T02, p. 30] [GR-T01, p. 11]

| Mecanismo | Idea |
|---|---|
| **Webhook** | *Callback* HTTP a una URL del cliente. [API-T02, p. 30] |
| **WebSocket** | Conexión permanente, en los **dos** sentidos (chat, juegos). [API-T02, p. 31] |
| **Server-Sent Events** | Conexión permanente, **sólo** del servidor al cliente (cotizaciones). [API-T02, p. 32] |
| **Broker** (Kafka, RabbitMQ) | El productor deja el mensaje y se desentiende; queda guardado hasta que lo consumen. [API-T02, p. 33] |

### SOAP y tira de bytes

- **SOAP:** protocolo que intercambia **XML**. Es extensible, neutral (HTTP, SMTP, JMS) e independiente del lenguaje. Mensaje: `Envelope`, `Header` opcional, `Body` y `Fault` para errores. Contrato en **WSDL** (qué operaciones hay y en qué URL) y **XSD** (qué campos lleva cada XML). Es verboso; se usa en B2B y finanzas. [API-T01, p. 19] [API-T01, p. 20] [API-T01, p. 21] [API-T01, p. 29] [API-T01, p. 40] [API-T01, p. 41]
- **Tira de bytes:** un socket y un formato acordado por documentación (opcode y campos en orden). [API-T01, p. 12] [API-T01, p. 13]

## 8. gRPC

Completo en los apuntes [4](04-grpc-fundamentos.md) y [5](05-grpc-streaming-errores-interceptores.md).

**RPC** permite ejecutar funciones remotas como si fueran locales: un **middleware** se ocupa de la comunicación, la serialización y los errores. **gRPC** es la implementación de Google, con **Protocol Buffers** (contrato y formato binario tipado) sobre **HTTP/2** (una conexión permanente con streams multiplexados). [GR-T01, p. 25] [GR-T01, p. 26] [GR-T01, p. 32] [GR-T01, p. 34] [GR-T01, p. 36]

### Stub, skeleton y servant

> **¿Cuál es la función del stub?** Es un **proxy del objeto remoto en el cliente**. Implementa los mismos métodos que la interfaz remota: recibe la invocación, envía por la red el método y los parámetros, espera el resultado y se lo entrega al cliente. Así la llamada remota no se distingue de una local. [GR-T01, p. 26] [GR-T01, p. 28]

- **Skeleton** (servidor): recibe el pedido, obtiene los parámetros, llama al objeto remoto y devuelve la respuesta. [GR-T01, p. 29]
- **Servant** (servidor): la implementación **real** de la lógica. El skeleton lo llama **localmente**. [GR-T01, p. 37]

**Flujo:** el stub serializa → POST por HTTP/2 → el servidor lee los headers y elige el skeleton → deserializa → llama al servant → camino inverso. [GR-T01, p. 37]

**Serializar** es convertir el estado de un objeto en bytes; **marshalizar** incluye además su definición, o cómo encontrarla. [GR-T01, p. 35]

### Tipos de stub y de método

| Stub | Cómo responde |
|---|---|
| `BlockingStub` | Sincrónico: espera la respuesta. |
| `BlockingV2Stub` | Sincrónico, con excepciones chequeadas. |
| `FutureStub` | Asincrónico: devuelve un futuro. |
| `Stub` | Asincrónico con `StreamObserver`. |

[GR-T01, p. 45]

| Método | Cliente → servidor | Stubs posibles |
|---|---|---|
| Unario | 1 → 1 | todos |
| Server streaming | 1 → varios | bloqueante (como iterador) o `Stub` |
| Client streaming | varios → 1 | sólo `Stub` |
| Bidireccional | varios → varios | sólo `Stub` |

[GR-T03, p. 3] [GR-T03, p. 13] [GR-T03, p. 18] [GR-T03, p. 24]

> **¿`stream` o `repeated`?** Los dos envían varios elementos. `repeated` modifica un **campo** de un mensaje: la lista viaja completa y sirve si está disponible de inmediato. `stream` modifica el **mensaje** de entrada o salida: los elementos viajan por separado y conviene si tardan en obtenerse. [GR-T03, p. 8]

### Contrato, errores y operación

- **`.proto`:** cada `rpc` tiene **exactamente un** mensaje de entrada y uno de salida, aunque esté vacío (`Empty`). Cada campo lleva un número único. Los enums arrancan con `..._UNSPECIFIED = 0`. [GR-T01, p. 43] [GR-T01, p. 44] [GR-T02, p. 22] [GR-T02, p. 24] [GR-T02, p. 26]
- **`StreamObserver`:** `onNext` (un elemento), `onCompleted` (terminé), `onError` (fallé). [GR-T01, p. 53]
- **Errores:** `onError(Status.NOT_FOUND.withDescription(...).asRuntimeException())`. Si el servant lanza una excepción sin manejar, el cliente sólo ve `UNKNOWN`. En un stream, `onError` **corta todo**: si debe seguir, el error va como dato en la respuesta. [GR-T03, p. 28] [GR-T03, p. 31]
- **Interceptores:** lógica transversal a todas las llamadas (logs, autenticación, errores), encadenable, en cliente o servidor. `GrpcExceptionHandler` traduce excepciones a status. [GR-T03, p. 33] [GR-T03, p. 34] [GR-T03, p. 41]
- **Deadlines:** por defecto **no hay**. Si vence, el cliente recibe `DEADLINE_EXCEEDED`, pero el trabajo lanzado en el servidor no se detiene solo: hay que consultar `Context.current().isCancelled()`. [GR-T02, p. 15] [GR-T02, p. 16]

## 9. NoSQL

Completo en el [apunte 11](11-nosql.md).

No usan el modelo relacional ni SQL, no fuerzan un esquema, escalan horizontalmente en hardware barato y resignan parte de ACID. Cada una elige qué resignar. [NS-T01, p. 4] [NS-T01, p. 5]

### CAP

> **¿Cuáles son los tres componentes y qué dice el teorema?**
>
> - **Consistencia:** todos los nodos devuelven el último dato escrito.
> - **Disponibilidad:** todo request se responde, aunque sea con un error.
> - **Tolerancia a particiones:** el sistema sigue funcionando aunque la red se parta o fallen nodos.
>
> No se pueden garantizar las tres a la vez, sólo dos. Como un sistema distribuido **necesita** tolerar particiones, la elección real es **entre consistencia y disponibilidad**. Las NoSQL, en general, eligen disponibilidad con consistencia eventual. [NS-T01, p. 8] [FN-X07, p. 8]

### Bases columnares

> **¿Para qué consultas son muy eficientes?** Para consultas **analíticas o de agregación** (sumas, promedios, conteos) que usan **pocas columnas de muchas filas**. Como guardan los datos por columna, leen **sólo las columnas necesarias** en lugar de hacer un *full scan*, lo que reduce la E/S. Además comprimen mejor, porque los datos de una columna son homogéneos. [NS-T01, p. 38] [NS-T01, p. 39]

### Cassandra

> **¿Cómo escribe y replica un dato?** El cliente escribe en **cualquier nodo**, que actúa como **coordinador** (no hay master). El coordinador calcula, a partir de la *partition key*, qué nodo es dueño del dato, y lo envía a tantos **nodos consecutivos del anillo** como indique el **factor de replicación**. Cuando recibe los ACK que exige el **nivel de consistencia** de la operación (`ONE`, `QUORUM`, `ALL`…), le confirma la escritura al cliente. [NS-T01, p. 53] [NS-T01, p. 54] [NS-T01, p. 60] [FN-X07, p. 9]

> **¿Qué restricción tiene para filtrar, por qué y qué desafío trae?** El `WHERE` sólo admite campos de la **primary key** (salvo `ALLOW FILTERING`, no recomendado), porque los datos están ubicados en los nodos y en el disco según esa clave. Como además no hay *joins*, si los mismos datos se consultan de varias formas hay que diseñar **una tabla por consulta**, aunque se duplique información. [NS-T01, p. 56] [NS-T01, p. 57] [NS-T01, p. 60] [FN-X07, p. 24]

- ***Partition key*:** decide el nodo y va por igualdad. ***Clustering column*:** ordena dentro de la partición y permite rangos. [NS-T01, p. 60] [NS-T01, p. 62]
- **Gossip** propaga el **estado** de los nodos, **no** las escrituras. [NS-T01, p. 55] [FN-X07, p. 9]

### El resto de las familias

| Familia | Qué saber |
|---|---|
| **Key-value** | Mapa de clave a valor **opaco**: sólo se busca por clave. Rápidas y simples. [NS-T01, p. 13] [NS-T01, p. 14] |
| **Redis** | Key-value **en memoria** que **tipa los valores** (hash, list, set, sorted set) y opera con su semántica: por eso su tratamiento del valor es más avanzado. Su pub/sub es *at-most-once*. [NS-T01, p. 16] [NS-T01, p. 19] [NS-T01, p. 36] |
| **HBase** | Columnar sobre HDFS, **consistente**, con acceso aleatorio. Escribe en HLog → MemStore → HFiles. Borrar deja un *tombstone*, que elimina la compactación. [NS-T01, p. 42] [NS-T01, p. 45] [NS-T01, p. 46] [NS-T01, p. 47] |
| **MongoDB** | Documentos BSON sin esquema fijo; el valor **no** es opaco: se filtra por sus campos. [NS-T01, p. 65] [NS-T01, p. 70] |
| **Grafos** (Neo4j) | Nodos y aristas con propiedades; recorrer relaciones es lo natural. [NS-T01, p. 79] [NS-T01, p. 81] |
| **Búsqueda** (Elasticsearch) | Índices invertidos sobre Lucene. [NS-T01, p. 83] [NS-T01, p. 85] |

**B+ Tree o LSM Tree:** el B+ (bases tradicionales) está optimizado para **leer** de disco; el LSM escribe primero en memoria y está optimizado para **escribir**, con una penalidad al leer porque hay que mirar las dos estructuras. [NS-T01, p. 11]

## 10. Sistemas distribuidos, big data y streaming

Completo en los apuntes [6](06-sistemas-distribuidos-y-big-data.md) y [12](12-procesamiento-distribuido-y-streaming.md). En los exámenes conocidos casi no hay preguntas directas de esta parte: alcanza con manejar los conceptos.

### Sistemas distribuidos y big data

- **Sistema distribuido:** componentes en distintas computadoras que se comunican **por mensajes** y se presentan **como un único sistema coherente**. Nodos autónomos, sin memoria compartida. [SD-T01, p. 41] [SD-T01, p. 44]
- **Fallas:** componentes, nodos, **red** (los nodos andan pero no se comunican) y coordinación. [SD-T01, p. 45]
- **Por qué no alcanza la RDBMS:** escalar verticalmente tiene un límite, y cada parche (cache, desnormalizar, sacar índices) resigna algo de ACID o de comodidad. Además, el modelo por fila es malo para agregaciones, que exigen *full scans*. [SD-T01, p. 16] [SD-T01, p. 20] [SD-T01, p. 24] [SD-T01, p. 40]
- **ACID:** atomicidad, consistencia, aislamiento y durabilidad. [SD-T01, p. 8]
- **OLAP y data warehouse:** un **ETL** periódico lleva los datos a un modelo por dimensiones (cubo). Sólo guarda lo agregado, así que no responde preguntas nuevas sobre datos viejos. [SD-T01, p. 25] [SD-T01, p. 27] [SD-T01, p. 29]
- **Las 3 V:** **volumen**, **velocidad** y **variedad** (estructurados, semiestructurados como JSON, no estructurados como un PDF). [SD-T01, p. 33] [SD-T01, p. 36]

**Transparencias (RM-ODP):** lo que el usuario no debe notar. [SD-T01, p. 52] [SD-T01, p. 53] [SD-T01, p. 54] [SD-T01, p. 55]

| Transparencia | Esconde… |
|---|---|
| Acceso | la complejidad de invocar servicios remotos |
| Fallas | errores, reintentos y recuperaciones |
| Ubicación | dónde está físicamente el componente |
| Migración | que cambió de lugar **entre** usos |
| Reubicación | que cambia de lugar **mientras** se usa |
| Replicación | que hay varias copias |
| Transacción | que intervienen varios objetos |

### Procesamiento y streaming

- **Hadoop** = HDFS + MapReduce + YARN. Sus dos críticas: hay problemas difíciles de modelar como MapReduce, y persistir cada paso en disco lo hace lento. **Pig** y **Hive** permiten escribir jobs en alto nivel; **Spark** trabaja en memoria. [PD-T01, p. 7] [PD-T01, p. 9] [PD-T01, p. 14] [PD-T01, p. 23] [PD-T01, p. 51]
- **Stream:** flujo de eventos que no termina. Para agregarlo se usan **ventanas**, por *event time* (cuándo ocurrió) o *processing time* (cuándo se procesa). [PD-T01, p. 29] [PD-T01, p. 33] [PD-T01, p. 34]
- **Guardar eventos crudos** (inmutables, fuente de verdad) y calcular vistas agregadas permite recalcular ante errores o preguntas nuevas. [PD-T01, p. 35] [PD-T01, p. 36]
- **Lambda:** una capa batch (completa, atrasada) y una de tiempo real (lo último), combinadas en una *serving layer*. **Kappa** critica tener el mismo cálculo en dos códigos y deja **un solo camino** de streaming. [PD-T01, p. 40] [PD-T01, p. 41]
- **Storm:** *spouts* (fuentes) y *bolts* (procesan). Para contar por palabra se usa *fields grouping*, que manda la misma palabra a la misma instancia. [PD-T01, p. 44] [PD-T01, p. 49]
- **Kafka:** un **log** persistente, ordenado y *append-only*. Desacopla productores de consumidores, que leen a su ritmo desde un **offset** y pueden releer. Los tópicos se dividen en **particiones**: su cantidad fija el paralelismo, y **el orden sólo se garantiza dentro de una partición**. [PD-T01, p. 55] [PD-T01, p. 56] [PD-T01, p. 60] [PD-T01, p. 63]
- **Grupos de consumidores:** dentro de un grupo se reparten los mensajes; cada grupo distinto los recibe todos. [PD-C01] *(el reparto por partición es conocimiento general)*

## 11. Errores que restan puntos

Errores de respuestas reales de alumnos, con su corrección. Los que tienen un puntaje o un comentario del corrector van primero.

| Error | Lo correcto |
|---|---|
| El dueño de una partición se elige por *consistent hashing*. **Valió 0.** [FN-X07, p. 27] [FN-X07, p. 28] | El hash ubica la **clave** en una partición; el **dueño** lo asigna el coordinador en la tabla. |
| La consistencia eventual se da "cuando alguien quiere leer". **Valió 0.** [FN-X07, p. 3] | No depende de la lectura: se da con el **tiempo**, si no hay escrituras nuevas. |
| Split brain son dos **procesos** que se separan. **Valió la mitad.** [FN-X07, p. 3] | Es de **almacenamiento**: se parte el cluster y las dos partes reciben escrituras. |
| En Cassandra la escritura circula por el anillo con **Gossip**. **Valió la mitad.** [FN-X07, p. 9] | La manda el **coordinador** a las réplicas. Gossip sólo pasa estado. |
| Sumar por estación y línea, y no elegir la mayor de cada línea. **Lo marcó el corrector.** [FN-X05] | Falta el segundo paso: el máximo **por grupo**. |
| El split brain ocurre cuando se cae el nodo maestro. [FN-X06] | Lo causa la **red**. Si cae el coordinador, asume el siguiente. |
| Más factor de replicación sube la latencia "porque más nodos deben confirmar". [FN-X06] | El factor dice cuántas **copias** hay; cuántas **confirman** es otro parámetro. |
| La consistencia eventual llega "en un delta de tiempo definido". [FN-X05] | No hay un plazo garantizado. |
| La replicación sirve para "verificar la consistencia". [FN-X05] | Sirve para **tolerar fallos**; la consistencia es su costo. |
| Livelock: "un proceso agarra recursos y nunca los suelta". [FN-X05] | Al revés: los **suelta** y reintenta sin parar. |
| Detectar el deadlock de `Friend` y no dar la solución. [FN-X06] | La consigna pide las dos cosas. |
| Sumar los likes que trae cada retweet. [FN-X08, p. 8] | Cada valor ya es un acumulado: va el **máximo**. |

## 12. Lo que dejó de tomarse

Se preguntó entre 2017 y 2021 y no aparece en ningún examen completo desde 2023. Que no entre es una **inferencia**: conviene confirmarlo con la cátedra.

- **RMI** (pasaje de parámetros, RMID, *leasing*, registry). El material de este año usa gRPC. Lo básico: los objetos **no remotos** se pasan **por valor** y deben ser `Serializable`; los **remotos**, **por referencia**. [FN-X07, p. 26] El resto está enlazado en [Examen final](../temas/examen-final.md#finales-de-2017-a-2021).
- ***Streams* de Java 8.** No están en las láminas. Estos tres patrones cubren lo que se tomó: [FN-X07, p. 1] [FN-X07, p. 2] [FN-X07, p. 7] [FN-X09, p. 21] *(soluciones: conocimiento general)*

```java
// Menores de edad por provincia, sin distinguir mayúsculas
Map<String, Long> menores = users.stream()
        .filter(u -> u.getEdad() < 18)
        .collect(Collectors.groupingBy(
                u -> u.getVivienda().getProvincia().toLowerCase(),
                Collectors.counting()));

// Nombres en minúsculas, sin repetidos, ordenados y separados por comas
String nombres = users.stream()
        .map(u -> u.getNombre().toLowerCase())
        .distinct()
        .sorted()
        .collect(Collectors.joining(","));

// "int sum = 0; list.forEach(e -> sum += e.length())" NO compila:
// un lambda sólo captura variables finales o efectivamente finales
int total = list.stream().mapToInt(String::length).sum();
```

## Y ahora, a resolver

1. Hacé un final completo sin mirar, con los enunciados de [FN-X06](../../material/extraido/FN-X06.txt) o el de [2025](../../material/externo/finales/POD-2025_1C_1er_llamado.txt).
2. Corregilo contra este apunte y contra [Examen final](../temas/examen-final.md). Ojo: las respuestas de `FN-X06` son de un ex alumno y [algunas tienen errores](../temas/examen-final.md#las-respuestas-de-fn-x06).
3. Para lo que haya fallado, volvé al [apunte completo](README.md) del tema o a las [preguntas de repaso](../repaso/preguntas.md).
