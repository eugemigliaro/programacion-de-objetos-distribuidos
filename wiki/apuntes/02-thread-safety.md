# Apunte 2: thread safety

> **Para qué sirve este apunte.** Es el tema de concurrencia que más se evalúa: casi todos los finales traen un fragmento de código y preguntan si es apto para un ambiente concurrente. Al terminarlo tenés que poder detectar interferencias y problemas de visibilidad, explicar *happens-before*, usar `synchronized` y las herramientas de `java.util.concurrent`, y distinguir deadlock, livelock y starvation.
>
> Requisito: [apunte 1](01-concurrencia-y-threads.md). Fuente principal: la presentación de thread safety [PC-T02].

## 1. El precio de compartir memoria

Los threads de un proceso se comunican, sobre todo, mediante **variables compartidas** (de instancia o estáticas). Es natural y eficiente porque viven en el mismo espacio de memoria. [PC-T02, p. 5] Pero eso trae tres frentes de problemas: [PC-T02, p. 4]

1. **Coordinación:** que un thread espere a que otro termine algo.
2. **Consistencia / sincronización:** que lo que se lee y escribe en la memoria compartida sea correcto.
3. **Disponibilidad (*liveness*):** que los threads efectivamente terminen.

### Coordinación con `join` y con memoria compartida

La forma nativa de esperar es `Thread#join`: el thread que lo llama se bloquea hasta que el otro termina. [PC-T02, p. 6] Como `join` bloquea, es tentador usar la memoria compartida para avisar que algo terminó o para pasar resultados: [PC-T02, p. 7] [PC-T02, p. 8]

```java
public class ComunicatingThreads {
    private boolean done = false;          // ¡sin volatile ni sincronización!
    public boolean isDone() { return done; }
    public void setDone()   { done = true; }
}
// un thread hace:  while (!ct.isDone()) { ... }
// el main hace:    Thread.sleep(2000); ct.setDone();

public class VisitCounter {
    private int c = 0;
    public void addVisit()  { c++; }       // ¡no es atómico!
    public int getVisits()  { return c; }
}
```

Los dos ejemplos parecen inofensivos y los dos están mal. Ver por qué es el núcleo del tema.

## 2. Los dos errores de consistencia de memoria

Cuando lectura o escritura de una zona compartida da valores incorrectos se habla de **problemas de consistencia de memoria**. [PC-T02, p. 9] Hay dos tipos:

### Interferencia

Dos threads se pisan: uno escribe una variable sin enterarse de que el otro ya la modificó. [PC-T02, p. 11]

`c++` **no es una operación**, son tres: leer `c`, sumarle 1, escribir `c`. Con dos threads:

| Paso | Thread A | Thread B | `c` en memoria |
|---|---|---|---|
| 1 | lee 0 | | 0 |
| 2 | | lee 0 | 0 |
| 3 | escribe 1 | | 1 |
| 4 | | escribe 1 | 1 |

Hubo dos visitas y el contador dice 1: se **perdió una actualización**. Es lo que muestra el ejercicio de la cátedra al subir a 100 threads con 10.000 visitas cada uno. [PC-T02, p. 10]

### Visibilidad

No hay garantía de que una lectura en un thread vea lo que otro thread escribió "aparentemente antes". [PC-T02, p. 12] En el ejemplo de `done`, el thread que hace `while (!isDone())` podría no ver nunca el `true` *(por qué pasa, en concreto, es conocimiento general: cachés de cada núcleo y reordenamientos del compilador y la JVM)*.

## 3. *Happens-before*

Estos errores aparecen porque hay muy pocos casos donde Java **garantiza** que una acción ocurre antes que otra (y que sus efectos son visibles). Esa relación se llama ***happens-before***, y muchas veces la tiene que establecer el programador. [PC-T02, p. 13]

Las garantías de Java que lista la cátedra: [PC-T02, p. 14]

1. **Orden del programa:** cada acción de un thread *happens-before* las acciones posteriores del mismo thread.
2. **Monitores:** liberar un monitor (salir de un bloque o método `synchronized`) *happens-before* cualquier adquisición posterior **del mismo monitor**.
3. **`volatile`:** una escritura en una variable `volatile` *happens-before* cualquier lectura posterior **del mismo campo**.
4. **`start`:** llamar a `start()` sobre un thread *happens-before* cualquier acción de ese thread.
5. **`join`:** todas las acciones de un thread *happens-before* las acciones de otro thread que hizo `join()` sobre él.

> **Cómo usarlo en un examen.** Para que el thread B vea lo que escribió el thread A, tiene que haber una cadena de *happens-before* entre la escritura de A y la lectura de B. Si A escribe dentro de `synchronized (x)` y B lee sin sincronizar, o sincronizando sobre otro objeto, **no hay cadena** y no hay garantía.

## 4. Atomicidad

Una acción **atómica** no puede detenerse a la mitad: no tiene estado intermedio visible ni interrupciones posibles. Java garantiza que son atómicas: [PC-T02, p. 15]

- las lecturas y escrituras de referencias y de la mayoría de los primitivos (**excepto `long` y `double`**);
- las lecturas y escrituras de variables `volatile`.

`volatile` resuelve la **visibilidad** (por la regla 3), pero **no** vuelve atómicas las operaciones compuestas: `volatile int c; c++;` sigue perdiendo actualizaciones. Por eso puede hacer falta sincronizar. [PC-T02, p. 15]

> La lámina p. 15 dice que con `volatile` "todas las escrituras tienen una relación de happens-before con las escrituras"; la formulación correcta es la de la p. 14 (escritura → lectura). Ver [Dudas y conflictos](../dudas-y-conflictos.md).

Resumen: el flag `done` se arregla con `volatile` (es una sola escritura y una sola lectura); el contador **no**, porque `c++` es compuesto.

## 5. `synchronized`: exclusión mutua y visibilidad

```java
public class SynchronizedObjectVisitCounter {
    private final Object lock = new Object();
    private int c = 0;

    public void addVisit()  { synchronized (lock) { c++; } }
    public int getVisits()  { synchronized (lock) { return c; } }
    public int peekVisits() { return c; }   // sin sincronizar: puede ver un valor viejo
}
```

Un bloque `synchronized (lock)` garantiza dos cosas: [PC-T02, p. 16]

- **Exclusión mutua:** si un thread está dentro de un bloque sincronizado sobre `lock`, cualquier otro que intente entrar a **cualquier** bloque sincronizado **con esa misma instancia** queda bloqueado.
- **Visibilidad:** al salir del bloque se libera a uno de los bloqueados y se crea *happens-before* entre lo que hizo el que sale y lo que hará el que entra.

### Cómo funciona por dentro

- Cada objeto de Java tiene asociado **un único lock interno** (*monitor* o *mutex*). [PC-T02, p. 17]
- Entrar a un bloque sincronizado sobre una instancia es **adquirir su monitor**; los demás que lo pidan esperan a que se libere. [PC-T02, p. 17]
- Los monitores son **reentrantes**: el thread que ya tiene el lock puede volver a entrar sin bloquearse a sí mismo. [PC-T02, p. 17]

### Método `synchronized`

Poner `synchronized` en la firma de un método de instancia **equivale** a envolver todo el cuerpo en `synchronized (this)`. [PC-T02, p. 19] Para un método `static synchronized`, el monitor es el del objeto `Class` (por ejemplo `A.class`): una clase también es una instancia, de `Class`, y si sus variables estáticas se comparten hay que sincronizarlas. [PC-T02, p. 18] [PC-P02, p. 1]

### Reglas prácticas

- **Sección crítica lo más chica posible:** no retener un lock más de lo necesario. [PC-T02, p. 18] Por eso sincronizar el método entero no se recomienda: serializa trabajo que no lo necesita.
- `synchronized` **no tiene timeout**: si el lock no se libera, se espera para siempre. [PC-T02, p. 18]
- **Todos los accesos al mismo estado, con el mismo monitor.** Esta es la regla que más se evalúa.
- **El lock, `private final`.** *(Conocimiento general)* Si la referencia puede reasignarse, dos threads pueden terminar sincronizando sobre objetos distintos; si es pública, otro código puede tomarlo. Evitar también literales `String` como lock (la lámina usa `"lock"` [PC-T02, p. 16]): los literales iguales son el mismo objeto en toda la JVM.

## 6. Herramientas de alto nivel (`java.util.concurrent`)

### Locks explícitos

En `java.util.concurrent.locks`: [PC-T02, p. 21]

| Tipo | Para qué |
|---|---|
| `Lock` | Interfaz básica: `lock()`, `unlock()`, `tryLock()`. |
| `ReentrantLock` | Como `synchronized`, pero extensible (por ejemplo, `tryLock` con plazo). |
| `ReadWriteLock` / `ReentrantReadWriteLock` | Dos locks asociados: muchos lectores a la vez **o** un escritor. |
| `StampedLock` | Más complejo, con tres modos de operación. |

El `unlock()` debe ir normalmente en un `finally`, para liberar aunque haya excepción: [PC-T02, p. 21]

```java
lock.lock();
try {
    // sección crítica
} finally {
    lock.unlock();
}
```

### Clases atómicas

En `java.util.concurrent.atomic`, reemplazos de primitivos con operaciones atómicas **sin locks**: `AtomicBoolean`, `AtomicInteger`, `AtomicLong`, `AtomicLongArray`, `AtomicReference<V>`, `LongAdder`, `LongAccumulator`, `DoubleAdder`, `DoubleAccumulator`. [PC-T02, p. 22] El contador correcto más simple:

```java
private final AtomicInteger c = new AtomicInteger();
public void addVisit()  { c.incrementAndGet(); }
public int getVisits()  { return c.get(); }
```

### Colecciones concurrentes

Colas: `ConcurrentLinkedQueue`/`ConcurrentLinkedDeque` (sin límite, no bloqueantes) y la interfaz `BlockingQueue` con `put`/`take` bloqueantes, implementada por `LinkedBlockingQueue`, `ArrayBlockingQueue`, `SynchronousQueue`, `PriorityBlockingQueue` y `DelayQueue`. [PC-T02, p. 23] Otras colecciones: `ConcurrentHashMap`, `ConcurrentSkipListMap`, `ConcurrentSkipListSet`, `CopyOnWriteArrayList`, `CopyOnWriteArraySet`. [PC-T02, p. 24]

> **La trampa clásica.** Una colección concurrente hace seguras **sus operaciones de a una**, no las **secuencias** de operaciones. "Si no está, lo agrego" (`containsKey` + `put`) sigue siendo una carrera aunque el mapa sea un `ConcurrentHashMap`. Para eso hay operaciones compuestas atómicas como `putIfAbsent` o `computeIfAbsent` *(conocimiento general)*.

### Coordinadores

| Clase | Idea | Ejemplo |
|---|---|---|
| `Semaphore` | Hay *n* "tickets"; cada uno que entra pide uno; cuando se acaban, los demás esperan o fallan. | Limitar los logins simultáneos: `tryAcquire()` al entrar, `release()` al salir. [PC-T02, p. 30] [PC-T02, p. 31] |
| `Condition` | Un thread espera a que otro le avise que se cumplió una condición. | Asociada a un `Lock`. [PC-T02, p. 30] |
| `CountDownLatch` | Un thread espera (`await`) hasta que el contador llegue a cero; los demás lo bajan con `countDown()`. No se reinicia. | [PC-T02, p. 30] [PC-T02, p. 32] |
| `CyclicBarrier` | *N* threads se esperan entre sí hasta que llegan todos al mismo punto. | [PC-T02, p. 30] |

## 7. *Liveness*: cuando los threads no terminan

La sincronización puede hacer que los threads no terminen. [PC-T02, p. 25] Tres problemas que hay que poder definir y reconocer en código:

### Deadlock

Dos threads necesitan dos locks; cada uno toma uno y espera el otro. Ninguno libera el suyo, así que esperan para siempre. [PC-T02, p. 26]

```java
void transfer(BankAccount from, BankAccount to, double amount) {
    synchronized (from) {
        from.withdraw(amount);
        synchronized (to) { to.deposit(amount); }
    }
}
// Thread 1: transfer(a, b, 10)   toma a, espera b
// Thread 2: transfer(b, a, 10)   toma b, espera a   → deadlock
```

**Soluciones** *(conocimiento general; la cátedra muestra el problema)*: adquirir los locks **siempre en el mismo orden** (por ejemplo, por id de cuenta), usar `tryLock` con timeout, o un único lock global (funciona, pero serializa todo).

### Livelock

Para evitar el deadlock, cada thread que no consigue el segundo lock **libera el primero, espera un poco y reintenta**. Si los dos se siguen cediendo el paso al mismo ritmo, el ciclo de probar y reintentar se vuelve infinito: **hay actividad, pero nadie progresa**. [PC-T02, p. 27] [PC-T02, p. 28]

```java
while (!origen.tryTransfer(destino, monto)) { /* reintento */ }
// tryTransfer: si puedo sacar de origen pero destino está ocupado, devuelvo la plata y falso
```

La analogía clásica: dos personas en un pasillo que se corren hacia el mismo lado una y otra vez.

### Starvation (inanición)

Un thread **nunca** consigue el lock o recurso que espera porque siempre lo tienen otros threads, que tardan mucho en liberarlo o tienen mejor prioridad. El ejemplo de la cátedra da `MAX_PRIORITY` a un monitor de saldo y `MIN_PRIORITY` a dos transacciones. [PC-T02, p. 29]

| | Los threads… | ¿Hay actividad? |
|---|---|---|
| Deadlock | esperan, bloqueados, un lock que tiene otro. | No. |
| Livelock | liberan, reintentan y vuelven a chocar. | Sí, pero sin progreso. |
| Starvation | algunos avanzan y uno queda postergado indefinidamente. | Sí, para los demás. |

### Timeouts

Casi todos los métodos bloqueantes de `java.util.concurrent` tienen una versión con `long` y `TimeUnit`. Conviene usarlas y manejar el vencimiento, por ejemplo con *n* reintentos y después una excepción: [PC-T02, p. 33]

```java
for (int i = 0; i < 5; i++) {
    if (lock.tryLock(50L, TimeUnit.SECONDS)) {
        try { return process(); } finally { lock.unlock(); }
    }
}
throw new IllegalStateException("No se pudo obtener el lock");
```

Para cerrar, la cátedra resume las estrategias contra estos problemas: sincronización, coordinación, objetos inmutables y subdivisión de tareas. [PC-T02, p. 34] Las dos últimas son el [apunte 3](03-alternativas-a-la-sincronizacion.md).

## 8. Método para analizar código en el examen

Cuando te den una clase y pregunten si es apta para un ambiente concurrente, recorré esta lista:

1. **¿Qué estado es compartido y mutable?** Campos que algún método modifica. Si no hay ninguno (clase inmutable), es apta.
2. **¿Todos los accesos (lecturas *y* escrituras) a ese estado usan el mismo mecanismo?** Mismo monitor, mismo `Lock`, o una clase atómica.
3. **¿Hay operaciones compuestas** (comprobar y actuar, leer-modificar-escribir) **que no sean atómicas en conjunto?**
4. **¿El lock puede cambiar de identidad o escapar?** (`final`, privado, no `null`).
5. **¿Se toman varios locks?** Si sí, ¿siempre en el mismo orden? Si no, riesgo de deadlock.
6. **¿Alguna espera puede no terminar nunca?**

Respondé siempre en tres partes: **veredicto** (apto / no apto), **escenario concreto** de falla (dos threads, qué hace cada uno) y **solución**.

### Casos tomados en finales

**`Servlet` con `counter`.** [FN-X02, p. 5] [FN-X04] [FN-X05] `responseRequest` hace `counter++` dentro de `synchronized (lockCounterLock)`, pero `getCount()` es `synchronized` en la firma, o sea sobre `this`. Son **dos monitores distintos**: la lectura no tiene *happens-before* con la escritura. **No está protegido.** Solución: usar el mismo monitor en los dos, declarado `private final Object lock = new Object()`. Además, `lockCounterLock` nunca se inicializa y sincronizar sobre `null` lanza `NullPointerException` *(conocimiento general)*. [PC-T02, p. 16] [PC-T02, p. 19]

Variante de verdadero o falso: "`synchronized (lockCounterLock)` indica que ningún otro código puede modificar `lockCounterLock`". **Falso:** el bloque adquiere el monitor del objeto, no protege el campo. [FN-X04] [PC-T02, p. 16]

**`Locker` con `ConcurrentHashMap`.** [FN-X02, p. 6] `lock(path)` hace `if (!containsKey) put; return true`. Dos threads pueden ver la clave ausente y ambos devolver `true`: los dos creen tener el lock. El mapa es seguro operación por operación, la secuencia no. Solución: `return locks.putIfAbsent(path, "locked") == null;` y `unlock` con `remove(path)`, o sincronizar ambos métodos sobre el mismo monitor.

**Pila con `push`/`pop` sincronizados y `peek`/`isEmpty` no.** [FN-X02, p. 6] No es apta: las lecturas sin el monitor pueden ver estados intermedios o viejos. Es el ejercicio de la pila insegura del TP. [PC-P02, p. 1]

**`Friend` con `bow` y `bowBack` sincronizados.** [FN-X02, p. 16] [FN-X02, p. 17] [FN-X06] Thread 1: `f1.bow(f2)` toma el monitor de `f1` y llama a `f2.bowBack`, que necesita el de `f2`. Thread 2: `f2.bow(f1)` toma `f2` y necesita `f1`. **Deadlock.** Solución: adquirir los dos monitores en un orden fijo, o un lock común (serializa todas las reverencias). [PC-T02, p. 26] Las respuestas de alumnos detectan el deadlock pero no proponen la corrección, y la consigna la pide. [FN-X06]

**¿Por qué no conviene `synchronized` en la firma?** [FN-X02, p. 7] Porque sincroniza todo el cuerpo sobre `this` y bloquea a cualquier otro thread que use esa instancia, aunque sólo una parte del método toque estado compartido. [PC-T02, p. 18] [PC-T02, p. 19]

Más casos en [Examen final](../temas/examen-final.md#análisis-de-código).

## 9. Autoevaluación

<details><summary>1. ¿Por qué <code>volatile int c</code> no arregla <code>c++</code>?</summary>

`volatile` garantiza visibilidad y atomicidad de **cada** lectura o escritura, pero `c++` es leer, sumar y escribir: entre la lectura y la escritura otro thread puede escribir, y se pierde una actualización. [PC-T02, p. 15]
</details>

<details><summary>2. ¿Qué cinco relaciones <em>happens-before</em> garantiza Java según la cátedra?</summary>

Orden del programa en un mismo thread; unlock antes de lock del mismo monitor; escritura `volatile` antes de lectura del mismo campo; `start()` antes de las acciones del thread; acciones de un thread antes de las del que hizo `join()` sobre él. [PC-T02, p. 14]
</details>

<details><summary>3. Un método <code>static synchronized</code> y uno <code>synchronized</code> de instancia de la misma clase, ¿se excluyen entre sí?</summary>

No. El estático sincroniza sobre el objeto `Class` y el de instancia sobre `this`: son monitores distintos. [PC-T02, p. 18] [PC-T02, p. 19]
</details>

<details><summary>4. ¿Qué diferencia hay entre livelock y deadlock?</summary>

En el deadlock los threads están bloqueados esperando; en el livelock están activos (liberan, esperan y reintentan) pero ninguno progresa. [PC-T02, p. 26] [PC-T02, p. 27]
</details>

<details><summary>5. ¿Qué ventaja tiene <code>ReentrantLock</code> sobre <code>synchronized</code>?</summary>

Permite extender la semántica: por ejemplo `tryLock` con timeout, que `synchronized` no tiene. Contra: hay que liberarlo a mano, en un `finally`. [PC-T02, p. 18] [PC-T02, p. 21] [PC-T02, p. 33]
</details>

<details><summary>6. ¿Cuándo usar <code>CountDownLatch</code> y cuándo <code>CyclicBarrier</code>?</summary>

`CountDownLatch`: uno (o varios) espera a que otros *n* avisen que llegaron a un punto. `CyclicBarrier`: *n* threads se esperan mutuamente y la barrera se reutiliza en fases sucesivas. [PC-T02, p. 30]
</details>

<details><summary>7. Dos threads ejecutan <code>f1.bow(f2)</code> y <code>f2.bow(f1)</code> sobre una clase <code>Friend</code> cuyos <code>bow</code> y <code>bowBack</code> son <code>synchronized</code>. ¿Qué pasa y cómo se corrige?</summary>

Deadlock: cada thread tiene el monitor de su objeto y espera el del otro para llamar a `bowBack`. Se corrige adquiriendo los dos monitores siempre en el mismo orden, o con un único lock compartido que serializa todas las reverencias. [PC-T02, p. 26] *(la corrección es inferencia a partir de la espera circular)*
</details>

## Para practicar

- TP de thread safety: equivalencia de `static synchronized` con `synchronized (A.class)`, la pila insegura, diagnósticos de diseño y conteo paralelo de líneas. [PC-P02, p. 1] [PC-P02, p. 2] [PC-P02, p. 3] [PC-P02, p. 4]
- Código de apoyo con ejemplos de cada herramienta y de deadlock, livelock y starvation: [PC-C02]. Resoluciones propias: [`practica/02-thread-safety/`](../../practica/02-thread-safety/).
- Resumen compacto: [Thread safety y coordinación](../temas/thread-safety-y-coordinacion.md).
