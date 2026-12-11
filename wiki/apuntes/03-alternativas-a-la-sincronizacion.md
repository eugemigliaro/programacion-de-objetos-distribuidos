# Apunte 3: alternativas a la sincronización y `CompletableFuture`

> **Para qué sirve este apunte.** Sincronizar todo tiene costos. Este apunte presenta tres formas de **no necesitar** tanta sincronización (inmutabilidad, pub/sub y particionado), más dos herramientas para tareas especiales: las programadas y los `CompletableFuture`. Las tres estrategias reaparecen en la parte distribuida: pub/sub en Kafka y las APIs de eventos, particionado en Hazelcast y MapReduce.
>
> Requisito: [apunte 2](02-thread-safety.md). Fuente principal: [PC-T03].

## 1. Por qué buscar alternativas

Resolver todo con locks puede traer **sobre-sincronización**, threads bloqueados y problemas de memoria. Hay estrategias que evitan esos problemas desde el diseño: [PC-T03, p. 3]

1. objetos inmutables;
2. coordinar con comunicación pub/sub;
3. subprocesamientos independientes (particionar la tarea).

## 2. Objetos inmutables

Un objeto **inmutable** es uno cuyo estado no cambia una vez creado. Es seguro en ambientes concurrentes por construcción: no puede corromperse por interferencia entre threads ni tener problemas de consistencia, porque nadie escribe. [PC-T03, p. 4] Se puede compartir **sin sincronizar**.

### La receta

Para que un objeto sea inmutable: [PC-T03, p. 5]

1. **Todos los campos `private` y `final`**, y sin setters.
2. **Métodos `final` (o la clase `final`)**, para que una subclase no cambie el comportamiento.
3. **Si hay referencias a objetos mutables**, que ningún método de la clase los modifique y que **no escapen** para ser modificados desde afuera.

El punto 3 es el que se olvida. `final` hace que la **referencia** no cambie, no que el **objeto apuntado** sea inmutable.

### Copias defensivas

```java
public final class Subscriber {
    private final Integer id;
    private final Date dateOfBirth;

    public Subscriber(Integer id, Date dateOfBirth) {
        this.id = id;
        this.dateOfBirth = new Date(dateOfBirth.getTime());   // copia al recibir
    }

    public Date getDateOfBirth() {
        return new Date(dateOfBirth.getTime());               // copia al devolver
    }
}
```

`Date` es mutable. Si el constructor guardara la referencia recibida, quien la pasó podría cambiarla después; si el getter devolviera la interna, quien la recibe podría cambiarla. Por eso se copia **en los dos sentidos**. [PC-T03, p. 7] Para listas, la copia puede ser `List.copyOf(...)` o `Collections.unmodifiableList(...)` *(conocimiento general)*.

> No todo problema se resuelve con inmutables, pero es buena práctica **empezar** haciendo los objetos inmutables y volverlos mutables a medida que haga falta. [PC-T03, p. 8]

### Casos de final

- **`States` con `private final String[]` y `getStates()` que devuelve el arreglo.** No es inmutable: cualquiera puede hacer `getStates()[0] = "x"`. Es una referencia mutable que escapa. Solución: devolver una copia (`states.clone()`) o guardar una lista no modificable. [FN-X04] [PC-T03, p. 5] Ojo: `Collections.immutableList()`, que aparece en una respuesta de alumno, no existe.
- **`StringBuffer` propio cuyo `append` devuelve una instancia nueva.** Ningún método modifica el estado, así que se comporta como inmutable y es apto; para cumplir la receta completa faltan `final` en campos y clase. [FN-X02, p. 7]
- **¿Por qué son preferibles los inmutables?** Porque no pueden corromperse con escrituras concurrentes y se comparten sin locks. [FN-X05] [PC-T03, p. 4]

## 3. Pub/sub con colas

Cuando un thread depende del trabajo de otro, en lugar de compartir variables y locks se puede usar una estrategia **publisher/subscriber**: [PC-T03, p. 9]

- ambos threads comparten una **cola**;
- cuando el publisher termina su tarea, **publica un mensaje** en la cola;
- el subscriber **lee el mensaje** y arranca su tarea.

Ventajas: menos dependencia entre threads; según la cola, el tiempo ocioso se reduce al mínimo; y menos riesgo de errores al no usar `notifyAll` ni locks bloqueantes a mano. [PC-T03, p. 10]

### Qué cola elegir

| Cola | Comportamiento según la cátedra |
|---|---|
| `ArrayBlockingQueue` | Sobre un arreglo de tamaño fijo (acotada). |
| `LinkedBlockingQueue` | Sobre una lista enlazada, sin límite. |
| `PriorityBlockingQueue` | No es FIFO: ordena por prioridad. |
| `DelayQueue` | Cada elemento sale después de su propio *delay*. |
| `LinkedTransferQueue` | El productor se bloquea hasta que el consumidor toma el elemento. |
| `SynchronousQueue` | "Sólo acepta 1 elemento". |
| `ConcurrentLinkedQueue` | Thread safe, con métodos **no** bloqueantes. |

[PC-T03, p. 11]

> **Conocimiento general:** `SynchronousQueue` en realidad no tiene capacidad interna: cada `put` espera a un `take` (es un pase de mano). La otra lámina la describe como "sin capacidad" [PC-T02, p. 23]. Ver [Dudas y conflictos](../dudas-y-conflictos.md).

### Ejemplo

```java
SynchronousQueue<Integer> queue = new SynchronousQueue<>();

Runnable producer = () -> {
    try { queue.put(ThreadLocalRandom.current().nextInt()); }
    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
};
Runnable consumer = () -> {
    try { Integer x = queue.take(); /* usar x */ }
    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
};

ExecutorService executor = Executors.newFixedThreadPool(2);
executor.execute(producer);
executor.execute(consumer);
```

`put` y `take` bloquean cuando hace falta; ni el productor ni el consumidor tocan locks. [PC-T03, p. 12] [PC-T03, p. 13] [PC-T03, p. 14] [PC-T03, p. 15] El proyecto de la cátedra extiende el patrón con varios productores y consumidores, una cola acotada y *poison pills* (un mensaje especial que avisa "terminé") para cerrar. [PC-C03]

**Puente a lo distribuido:** pub/sub es una estrategia común de comunicación entre componentes remotos. [PC-T03, p. 16] Se retoma en las APIs de eventos y en Kafka ([apunte 10](10-apis-alternativas.md), [apunte 12](12-procesamiento-distribuido-y-streaming.md)).

## 4. Particionar la tarea

Para procesar muchos datos, si es posible: [PC-T03, p. 18]

1. **particionar** la información entre unidades de procesamiento (workers o threads);
2. cada worker calcula un **resultado parcial** sobre su partición;
3. con los resultados de todas las particiones se calcula el **resultado total**.

Es deseable porque: no hay interferencia (cada partición es independiente y debería ser inmutable); se procesa un subconjunto de los datos; y se pueden reutilizar workers si hay más particiones que workers. **La principal contra** es lograr describir la tarea de forma particionable. [PC-T03, p. 19]

Ejemplo canónico: **mergesort**, que parte los datos, ordena cada parte de forma independiente y combina. [PC-T03, p. 20] Esta estrategia se porta a sistemas distribuidos cuando los workers están en nodos distintos [PC-T03, p. 21]: es exactamente la idea de MapReduce ([apunte 9](09-mapreduce.md)).

### Streams paralelos

Java 8 permite paralelizar un `Stream` con `parallelStream()`: las operaciones corren en threads del `ForkJoinPool` y la JVM decide la división. Como es una solución genérica, no siempre es la óptima. [PC-T03, p. 22]

```java
double promedio = roster.parallelStream()
        .filter(p -> p.getGender() == Person.Sex.MALE)
        .mapToInt(Person::getAge)
        .average()
        .getAsDouble();
```

Como **no se garantiza el orden** (la división la hace un `Spliterator`), los lambdas que se pasan **no deben**: [PC-T03, p. 25]

- tener **efectos laterales** (modificar valores de la clase que los contiene);
- ser ***stateful*** (guardar estado interno).

**¿Paralelo siempre gana?** En el ejercicio de la cátedra, `Arrays.parallelSort` le gana a `Arrays.sort` cada vez por más margen a medida que crece el arreglo (10 M: 293 ms contra 46 ms; 50 M: 1320 ms contra 151 ms). Pero con arreglos chicos (10 K) el secuencial puede ser igual o mejor. [PC-T03, p. 24] ¿Por qué? Porque dividir, coordinar threads y combinar resultados tiene un costo fijo que con pocos datos supera la ganancia *(inferencia)*.

## 5. Resumen: ¿cuál uso?

| Situación | Estrategia |
|---|---|
| Datos que se leen mucho y no necesitan cambiar | Inmutables. |
| Un thread produce trabajo que otro consume | Pub/sub con una `BlockingQueue`. |
| Mucho dato que se puede procesar por partes | Particionar (o `parallelStream`). |
| Estado mutable compartido que no se puede evitar | Sincronización o atómicos ([apunte 2](02-thread-safety.md)). |

## 6. Tareas programadas

Un `ScheduledFuture` es un `Future` que se ejecuta con *delay*, periódicamente o ambas cosas. Su interfaz es la de `Future` más `Delayed` (que agrega `getDelay`). [PC-T03, p. 27] Se crean con un `ScheduledExecutorService`, por ejemplo `Executors.newSingleThreadScheduledExecutor()`. [PC-T03, p. 28]

| Método | Qué hace |
|---|---|
| `schedule(tarea, 1, SECONDS)` | Corre **una vez**, después del delay. [PC-T03, p. 29] |
| `scheduleAtFixedRate(tarea, 100, 450, MILLISECONDS)` | Después de 100 ms, **arranca** una ejecución cada 450 ms, salvo que la tarea tarde más. [PC-T03, p. 30] |
| `scheduleWithFixedDelay(tarea, 100, 150, MILLISECONDS)` | Después de 100 ms corre, y repite 150 ms **después de que termina** cada ejecución. [PC-T03, p. 30] |

Diferencia clave: *fixed rate* mide entre **inicios**; *fixed delay* mide desde el **fin** de una hasta el inicio de la siguiente. Las repeticiones terminan al cerrar el ejecutor o al cancelar la tarea. [PC-T03, p. 30]

## 7. `CompletableFuture`

Con un `Future` común, para reaccionar al resultado hay que bloquearse en `get()` o preguntar en bucle con `isDone()`. Un `CompletableFuture` es un `Future` que:

- puede **completarse programáticamente**;
- puede **encadenarse y combinarse** con otros, porque implementa `CompletionStage`. [PC-T03, p. 33]

### Construcción

```java
CompletableFuture<String> cf = new CompletableFuture<>();
cf.complete("resultado correcto");                    // o:
cf.completeExceptionally(new IllegalArgumentException("falló"));

CompletableFuture.completedFuture("resultado");       // ya terminado
CompletableFuture.runAsync(() -> System.out.println("tarea"));   // como Runnable
CompletableFuture.supplyAsync(() -> "resultado");     // como Supplier (≈ Callable)
```

`runAsync` y `supplyAsync` usan el `ForkJoinPool` común, salvo que se use la versión que recibe un `ExecutorService`. [PC-T03, p. 33] [PC-T03, p. 34]

### Encadenar

Cada método devuelve un **nuevo** `CompletableFuture` que se completa cuando termina la etapa anterior: [PC-T03, p. 35] [PC-T03, p. 36]

| Método | Recibe | Devuelve | Analogía |
|---|---|---|---|
| `thenRun(Runnable)` | nada | `CompletableFuture<Void>` | "después, hacé esto" |
| `thenAccept(Consumer<T>)` | el valor | `CompletableFuture<Void>` | "usá el resultado" |
| `thenApply(Function<T,U>)` | el valor | `CompletableFuture<U>` | `map` |
| `thenCompose(Function<T, CompletableFuture<U>>)` | el valor | `CompletableFuture<U>` (aplanado) | `flatMap` |

`thenApply` con una función que ya devuelve un futuro daría `CompletableFuture<CompletableFuture<U>>`; `thenCompose` lo aplana *(la analogía con `map`/`flatMap` es conocimiento general)*.

Estas versiones corren en el mismo thread que completó la etapa anterior; las variantes `...Async` corren en otro thread, del `ForkJoinPool` o de un ejecutor dado. [PC-T03, p. 36]

### Errores

```java
cf.exceptionally(th -> th.getMessage());          // transforma el error en un valor
cf.whenComplete((r, e) -> {                       // observa éxito o error
    if (e != null) log(e); else log(r);           // sólo uno de los dos tiene valor
});
```

`exceptionally` **recupera**: convierte la excepción en un valor. [PC-T03, p. 37] `whenComplete` **observa** ambos casos y deja pasar el resultado (o el error) a las etapas siguientes. [PC-T03, p. 38]

### Combinar

```java
CompletableFuture<String> name = CompletableFuture.supplyAsync(() -> "name", pool);
CompletableFuture<String> subs = CompletableFuture.supplyAsync(() -> "2000", pool);

name.thenCombineAsync(subs, (n, s) -> n + " with: " + s, pool);   // espera a los dos
name.applyToEither(otro, r -> "obtained: " + r);                    // usa el primero
```

`thenCombine` aplica una función a los resultados de **dos** futuros; `applyToEither`, al del **primero que termine**. [PC-T03, p. 39] [PC-T03, p. 40]

## 8. Cierre de la unidad

Además de sincronizar, para la thread safety hay inmutables, pub/sub y subdivisión de tareas; varias se retoman en programación distribuida; y para tareas especiales (subdividir, correr periódicamente) hay ejecutores específicos. [PC-T03, p. 41]

## 9. Autoevaluación

<details><summary>1. Una clase tiene todos sus campos <code>private final</code> y ningún setter. ¿Es inmutable?</summary>

No necesariamente: si algún campo apunta a un objeto mutable (un `Date`, un arreglo, una lista) y esa referencia se recibe sin copiar o se devuelve en un getter, se puede modificar desde afuera. También falta que la clase o sus métodos sean `final`. [PC-T03, p. 5] [PC-T03, p. 7]
</details>

<details><summary>2. ¿Qué tres ventajas da pub/sub frente a compartir variables con locks?</summary>

Reduce la dependencia entre threads, minimiza el tiempo ocioso según la cola y evita errores de `notifyAll` y locks bloqueantes. [PC-T03, p. 10]
</details>

<details><summary>3. ¿Por qué un lambda de un <code>parallelStream</code> no debería acumular en una lista externa?</summary>

Es un efecto lateral: varios threads del `ForkJoinPool` escribirían la lista a la vez, en orden indefinido. Hay que expresar el resultado con operaciones del stream (`collect`, `reduce`). [PC-T03, p. 25]
</details>

<details><summary>4. Una tarea tarda 300 ms. ¿Cada cuánto arranca con <code>scheduleAtFixedRate(…, 0, 450, ms)</code> y con <code>scheduleWithFixedDelay(…, 0, 450, ms)</code>?</summary>

Con *fixed rate*, cada 450 ms (entre inicios). Con *fixed delay*, cada 750 ms: 300 de ejecución más 450 de espera desde el fin. [PC-T03, p. 30]
</details>

<details><summary>5. ¿Cuándo uso <code>thenCompose</code> en lugar de <code>thenApply</code>?</summary>

Cuando la función que sigue ya devuelve un `CompletableFuture` (por ejemplo, otra llamada asincrónica): `thenCompose` evita el futuro anidado. [PC-T03, p. 36]
</details>

<details><summary>6. ¿Qué diferencia hay entre <code>exceptionally</code> y <code>whenComplete</code>?</summary>

`exceptionally` sólo actúa ante error y lo transforma en un valor (recupera). `whenComplete` actúa en ambos casos y no cambia el resultado que ven las etapas siguientes. [PC-T03, p. 37] [PC-T03, p. 38]
</details>

## Para practicar

- TP de alternativas: notificaciones con `parallelStream` y con `CompletableFuture`, y el contador de archivos combinando futuros. [PC-P03, p. 1] [PC-P03, p. 2]
- Código de apoyo: [PC-C03] y ejemplos de `CompletableFuture` en [PC-C02]. Resoluciones propias: [`practica/03-concurrency-iii/`](../../practica/03-concurrency-iii/).
- Resumen compacto: [Alternativas y futuros componibles](../temas/alternativas-y-completable-future.md).
