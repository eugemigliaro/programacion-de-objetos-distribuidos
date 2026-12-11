# Apunte 1: concurrencia y threads

> **Para qué sirve este apunte.** Es la base de toda la primera mitad de la materia. Al terminarlo tenés que poder explicar qué es un thread, en qué se diferencia de un proceso, por qué *concurrente* no es lo mismo que *paralelo* y cómo se lanzan tareas en Java con `Thread`, `Runnable`, `Callable`, `Future` y `ExecutorService`.
>
> Fuente principal: la presentación de threads [PC-T01]. Las marcas *(conocimiento general)* señalan lo que no está en las láminas.

## 1. Programa, proceso y computadora

Arrancamos desde lo más básico. La computadora "clásica" de Von Neumann es un procesador que hace cálculos y guarda datos en memoria volátil (RAM y caché), más dispositivos de entrada y salida. Con el tiempo ese modelo se fue complicando para ganar rendimiento. [PC-T01, p. 2]

| | Programa | Proceso |
|---|---|---|
| Qué es | Una secuencia de instrucciones para hacer una tarea. | Un programa **en ejecución**. |
| Dónde vive | En almacenamiento no volátil (disco), esperando que lo ejecuten. | En memoria volátil: el sistema operativo le asigna CPU, RAM y recursos. |
| Naturaleza | Estático. | Dinámico: su memoria cambia mientras corre. |

[PC-T01, p. 3]

La cátedra presenta tres **modelos de programación**: secuencial, concurrente y distribuido. [PC-T01, p. 4] Este apunte cubre los dos primeros; el distribuido es el resto de la materia.

## 2. El modelo secuencial y por qué no alcanza

En el modelo secuencial cada proceso corre **completo** antes de que empiece el siguiente. Es el modelo natural de un procesador que ejecuta instrucciones en orden. [PC-T01, p. 7]

### Ejemplo resuelto: tres procesos en un solo núcleo

Llegan tres procesos: P1 tarda 120 s, P2 60 s y P3 30 s. Cada casillero de abajo son 10 s.

**A) Por orden de llegada (P1, P2, P3).** P1 termina a los 120 s, P2 a los 180 s y P3 a los 210 s. [PC-T01, p. 8]

**B) El más corto primero (P3, P2, P1).** P3 termina a los 30 s, P2 a los 90 s y P1 a los 210 s. [PC-T01, p. 9]

Si medimos cuánto **espera cada proceso hasta recibir CPU por primera vez**: con A, P1 espera 0, P2 120 y P3 180; con B, P1 espera 90, P2 30 y P3 0. B gana. [PC-T01, p. 10] Pero B tiene una trampa: para ordenar por duración, el scheduler necesitaría que todos los procesos lleguen antes de empezar, y eso no es realista. [PC-T01, p. 11]

### Intercalar: *time slice* y *context switching*

Los sistemas operativos resolvieron esto intercalando procesos:

- **Time slice:** el tiempo de procesador se divide en porciones chicas que se reparten entre los procesos.
- **Context switching:** cuando se acaba la porción (o el proceso cede el turno), el sistema operativo guarda el estado del proceso actual y carga el del siguiente.

Así parece que los programas corren "al mismo tiempo", aunque haya un solo núcleo. [PC-T01, p. 12]

**C) Intercalando por orden de llegada** (P1, P2, P3, P1, P2, P3…): P3 termina a los 90 s, P2 a los 150 s y P1 a los 210 s. [PC-T01, p. 13] La espera hasta la primera porción es 0, 10 y 20 s. Promedio de espera: A = 100 s, B = 40 s, **C = 10 s**. [PC-T01, p. 14] [PC-T01, p. 15]

> **Ojo con la conclusión.** Intercalar hace que cada proceso empiece antes, que obtenga resultados parciales en tiempos razonables, que aproveche el tiempo que otros ceden y que, en general, la mayoría termine antes. Pero esos beneficios aparecen **cuando hay varios procesos**: un proceso solo no gana nada por intercalarse. [PC-T01, p. 16] Fijate que P1 termina a los 210 s en los tres casos.

## 3. El modelo concurrente

La programación concurrente aprovecha dos cosas: los **threads** y los procesadores **multinúcleo**. El algoritmo identifica zonas de código que pueden avanzar en forma independiente y las pone en threads que corren de manera concurrente (y semi independiente) respecto del proceso principal. Si hay varios núcleos, esos threads **podrían** correr en paralelo. [PC-T01, p. 18]

> **PARALELO ≠ CONCURRENTE.** [PC-T01, p. 18]
>
> - **Concurrente:** varias tareas avanzan en períodos de tiempo superpuestos; en un solo núcleo, intercalándose.
> - **Paralelo:** varias tareas se ejecutan *literalmente al mismo tiempo*, en núcleos distintos.
>
> Todo lo paralelo es concurrente, pero no al revés.

### Thread frente a proceso

Un **thread** es una subunidad de ejecución dentro de un proceso, que puede correr independientemente del proceso principal y de otros threads. [PC-T01, p. 19]

| | Proceso | Thread |
|---|---|---|
| Memoria y recursos | Propios, asignados por el sistema operativo. | **Comparte** el espacio de memoria, los *file descriptors* y demás recursos del proceso. |
| Comunicación | Sólo por IPC (comunicación entre procesos). | Directa, por la memoria compartida; un thread puede afectar el comportamiento de otro. |
| Costo de crear y cambiar de contexto | Alto. | Mucho menor en tiempo y recursos. |
| Quién controla inicio y fin | El sistema operativo. | El programador. |

[PC-T01, p. 19]

Por tener menos *overhead*, los threads son más eficientes y se usan mucho, pero "requieren ciertos cuidados". [PC-T01, p. 20] Esos cuidados son el tema del [apunte 2](02-thread-safety.md): que compartan memoria es justamente lo que los hace rápidos y peligrosos.

## 4. Threads en Java

### Dos formas de crear un thread

**Extender `Thread`** e implementar `run()`:

```java
public class HelloThread extends Thread {
    @Override
    public void run() {
        System.out.println("Hola desde un thread");
    }
}

new HelloThread().start();
```

Es la forma menos usada: Java no tiene herencia múltiple y extender `Thread` te impide extender otra clase. [PC-T01, p. 21]

**Implementar `Runnable`** y pasárselo a un `Thread`:

```java
Runnable tarea = () -> System.out.println("Hola desde un thread");
Thread t = new Thread(tarea);
t.start();
```

Es más genérica: la tarea (`Runnable`) queda separada de quién la ejecuta (`Thread`). `Runnable` es una interfaz funcional, así que se puede escribir como lambda. [PC-T01, p. 22] [PC-T01, p. 26]

> **`start()` frente a `run()`.** `run()` contiene el trabajo; `start()` crea el thread nuevo y hace que ese thread ejecute `run()`. [PC-T01, p. 21] Llamar `t.run()` directamente ejecuta el código en el thread actual, sin ninguna concurrencia *(conocimiento general)*.

### Métodos que hay que conocer

Estáticos (actúan sobre el thread que los llama): [PC-T01, p. 23]

| Método | Qué hace |
|---|---|
| `Thread.currentThread()` | Devuelve el thread actual. |
| `Thread.sleep(ms)` | Suspende el thread actual. Lanza `InterruptedException` si lo interrumpen mientras duerme. [PC-T01, p. 24] |
| `Thread.interrupted()` | Dice si el thread actual fue interrumpido. |
| `Thread.yield()` | Indica que el thread puede ceder el procesador por el momento. |
| `Thread.holdsLock(obj)` | Dice si el thread actual tiene el lock de `obj`. |

De instancia: [PC-T01, p. 25]

| Método | Qué hace |
|---|---|
| `getName()` | Nombre del thread. |
| `interrupt()` | Interrumpe al thread: si está suspendido en un `wait` o `join` recibe una `InterruptedException`; si no, se le marca el *flag* "interrupted". |
| `isAlive()` | Verdadero si ya se inició y todavía no terminó. |
| `join()` | **Suspende al thread que llama** hasta que termine el thread sobre el que se llamó. |

Ejemplo de la cátedra: se lanzan dos threads que duermen diez siestas de un segundo; se interrumpe al segundo (que imprime "Interrupted" y termina) y el `main` hace `join()` sobre el primero, así que espera a que complete sus siestas. [PC-T01, p. 24] [PC-T01, p. 26]

### Ciclo de vida

La figura de la cátedra muestra estos estados: [PC-T01, p. 29] (verificado sobre la figura)

```
construct → New --start()--> Ready-to-Run <--scheduler--> Running --run() termina--> Dead
                                  ^                          |
            interrupt / vence el tiempo ── Sleeping <-- sleep()
            notify / notifyAll ─────────── Waiting  <-- wait()
            lock adquirido / E/S lista ─── Blocking <-- bloqueo de E/S o monitor ocupado
```

Los tres estados de espera vuelven a **Ready-to-Run**, no directamente a Running: es el scheduler quien decide cuándo corre.

> **Conocimiento general:** el enum `Thread.State` que devuelve `getState()` usa otros nombres: `NEW`, `RUNNABLE` (que junta Ready-to-Run y Running), `BLOCKED` (esperando un monitor), `WAITING` (`wait()`/`join()` sin plazo), `TIMED_WAITING` (`sleep`, o `wait`/`join` con plazo) y `TERMINATED`. La cátedra no explicita esta correspondencia; está registrada en [Dudas y conflictos](../dudas-y-conflictos.md).

## 5. Java 5: tareas con resultado

Antes de Java 5 un thread era *fire and forget*: se lanzaba y no importaba ni el resultado ni cuándo terminaba. Si importaba, había que comunicarlo con variables compartidas o colas, que es incómodo. [PC-T01, p. 31] Java 5 agrega tres piezas: [PC-T01, p. 32]

### `Callable<V>`: una tarea que devuelve algo

```java
@FunctionalInterface
public interface Callable<V> {
    V call() throws Exception;
}
```

Igual que `Runnable`, pero **devuelve un valor** y **puede lanzar excepciones chequeadas**. Un `Callable<Void>` equivale a un `Runnable`. [PC-T01, p. 33]

### `Future<V>`: el resultado que todavía no llegó

Representa el estado de una tarea asincrónica ya enviada a ejecutar: [PC-T01, p. 34]

| Método | Para qué |
|---|---|
| `get()` | Obtener el resultado; **bloquea** hasta que esté. |
| `get(timeout, unidad)` | Igual, pero con plazo; si vence lanza `TimeoutException`. |
| `isDone()` | Preguntar si terminó, sin bloquear. |
| `cancel(mayInterrupt)` / `isCancelled()` | Cancelar la tarea y consultarlo. |

Si la tarea lanzó una excepción, `get()` la entrega envuelta en una `ExecutionException` [PC-T01, p. 34] *(el envoltorio es conocimiento general; la firma está en la lámina)*.

### `ExecutorService`: quién ejecuta las tareas

Separa **qué** se ejecuta (la tarea) de **cómo** se ejecuta (cuántos threads, cuándo, reutilizándolos o no). Ofrece: [PC-T01, p. 35] [PC-T01, p. 36] [PC-T01, p. 37]

- **Enviar tareas:** `submit(Callable<T>)` devuelve `Future<T>`; `submit(Runnable)` devuelve `Future<?>`.
- **Enviar colecciones:** `invokeAll(tareas)` devuelve una lista de `Future` (uno por tarea); `invokeAny(tareas)` devuelve el resultado de **la primera** que termine bien.
- **Ciclo de vida:** `shutdown()`, `shutdownNow()`, `isShutdown()`, `isTerminated()`, `awaitTermination(timeout, unidad)`.

### Thread pools

Crear un thread es más barato que crear un proceso, pero igual cuesta. Un **thread pool** mantiene threads ya creados y, a medida que terminan una tarea, les asigna la siguiente. [PC-T01, p. 39] La clase `Executors` tiene fábricas: [PC-T01, p. 40]

| Fábrica | Comportamiento *(detalle: conocimiento general)* |
|---|---|
| `newFixedThreadPool(n)` | Siempre `n` threads; las tareas de más esperan en una cola. |
| `newCachedThreadPool()` | Crea threads a demanda y reutiliza los libres. |
| `newSingleThreadExecutor()` | Un único thread: las tareas corren de a una, en orden. |
| `newScheduledThreadPool(n)` | Tareas con *delay* o periódicas (ver [apunte 3](03-alternativas-a-la-sincronizacion.md#6-tareas-programadas)). |

### Cerrar un ejecutor

La forma recomendada por la cátedra combina las dos operaciones: [PC-T01, p. 38]

```java
executor.shutdown();
try {
    if (!executor.awaitTermination(800, TimeUnit.MILLISECONDS)) {
        executor.shutdownNow();
    }
} catch (InterruptedException e) {
    executor.shutdownNow();
}
```

Leelo así: primero pido un cierre ordenado; espero un tiempo razonable; si no terminó (o me interrumpen mientras espero), fuerzo el cierre.

> **Conocimiento general:** `shutdown()` deja de aceptar tareas nuevas pero deja terminar las que ya están (no interrumpe); `shutdownNow()` además interrumpe las que están corriendo y devuelve la lista de las que no empezaron. La lámina dice que ambas "envían señales de interrupción" [PC-T01, p. 37]; la diferencia está registrada en [Dudas y conflictos](../dudas-y-conflictos.md).

### Ejemplo completo: descargar sin bloquear

```java
private final ExecutorService pool = Executors.newFixedThreadPool(10);

public Future<String> startDownloading(URL url) {
    return pool.submit(() -> {
        try (InputStream in = url.openStream()) {
            return IOUtils.toString(in, StandardCharsets.UTF_8);
        }
    });
}

Future<String> contenido = startDownloading(new URL("http://www.example.com"));
while (!contenido.isDone()) {
    hacerOtraCosaMientras();
}
String rta = contenido.get();
```

La descarga corre en un thread del pool mientras el thread principal hace otra cosa. [PC-T01, p. 41] [PC-T01, p. 42] [PC-T01, p. 43] El `while (!isDone())` es espera activa; en el [apunte 3](03-alternativas-a-la-sincronizacion.md#7-completablefuture) se ve cómo `CompletableFuture` permite encadenar la reacción en lugar de preguntar.

## 6. Resumen de una línea por concepto

- **Proceso:** programa en ejecución con recursos propios.
- **Thread:** subunidad de ejecución que comparte memoria con su proceso; barato y peligroso.
- **Concurrente ≠ paralelo:** intercalar frente a ejecutar a la vez en núcleos distintos.
- **`Runnable`:** tarea sin resultado. **`Callable`:** tarea con resultado y excepciones.
- **`Future`:** resultado eventual; `get()` bloquea.
- **`ExecutorService`:** separa la tarea de su ejecución; con pools reutiliza threads.
- Takeaway de la cátedra: la concurrencia aprovecha mejor los recursos y acelera la respuesta, más aún con varios núcleos, pero trae problemas nuevos. [PC-T01, p. 45]

## 7. Cómo aparece en el final

- **"Modelo secuencial, intercalado y concurrente"**: explicar las diferencias y por qué un proceso solo no gana con el intercalado. [FN-X01]
- **"¿Para qué sirve un `ExecutorService`?"** [FN-X03]: recibe `Runnable`/`Callable`, devuelve `Future`, ejecuta colecciones de tareas, administra el ciclo de vida y reutiliza threads con pools. [PC-T01, p. 35] [PC-T01, p. 39]
- Diferencias proceso/thread y por qué los threads son más eficientes. [PC-T01, p. 19] [PC-T01, p. 20]

Ver también [Examen final](../temas/examen-final.md#concurrencia).

## 8. Autoevaluación

<details><summary>1. ¿Por qué intercalar procesos en un núcleo no acelera a un proceso aislado?</summary>

Porque el trabajo total del proceso sigue siendo el mismo y el núcleo sigue siendo uno solo; además se agrega el costo del cambio de contexto. Los beneficios (empezar antes, resultados parciales, aprovechar tiempos cedidos) son para el conjunto de procesos. [PC-T01, p. 16]
</details>

<details><summary>2. ¿Puede haber concurrencia sin paralelismo? ¿Y al revés?</summary>

Concurrencia sin paralelismo, sí: varios threads intercalados en un solo núcleo. Paralelismo implica concurrencia, porque las tareas avanzan a la vez. [PC-T01, p. 18]
</details>

<details><summary>3. ¿Por qué se prefiere `Runnable` a extender `Thread`?</summary>

Java no tiene herencia múltiple: extender `Thread` consume la única superclase posible. Con `Runnable` la tarea es independiente de quién la ejecuta, y se puede pasar a un `Thread` o a un `ExecutorService`. [PC-T01, p. 21] [PC-T01, p. 22]
</details>

<details><summary>4. ¿Qué pasa si llamo a <code>interrupt()</code> sobre un thread que está en <code>sleep</code>?</summary>

El `sleep` lanza `InterruptedException` en ese thread; el código decide qué hacer en el `catch` (en el ejemplo, imprimir y terminar). Si el thread no estaba suspendido, sólo se marca el flag de interrupción. [PC-T01, p. 24] [PC-T01, p. 25]
</details>

<details><summary>5. ¿Qué diferencia hay entre <code>invokeAll</code> e <code>invokeAny</code>?</summary>

`invokeAll` ejecuta todas y devuelve un `Future` por cada una; `invokeAny` devuelve directamente el resultado de la primera que termina. [PC-T01, p. 36]
</details>

<details><summary>6. ¿Qué devuelve <code>submit(Runnable)</code> y para qué sirve si un <code>Runnable</code> no tiene resultado?</summary>

Un `Future<?>`. Sirve para saber si terminó (`isDone`), esperarla (`get` devuelve `null` al terminar) o cancelarla. [PC-T01, p. 35]
</details>

## Para practicar

- TP de threads: intercalados posibles de dos tareas, estados de un thread, comparación de pools y una simulación de atención con `Callable`. [PC-P01, p. 1] [PC-P01, p. 2] [PC-P01, p. 3] [PC-P01, p. 4]
- Resoluciones propias: [`practica/01-threads/`](../../practica/01-threads/).
- Página de la wiki con el resumen compacto: [Concurrencia y threads](../temas/concurrencia-y-threads.md).
