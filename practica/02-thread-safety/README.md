# Unidad 2: thread safety

Resoluciones propias de los ejercicios de la presentación de thread safety, sobre el proyecto `thread-safety`. [PC-T02] [PC-C02] Origen: `POD-ITBA/Ejs/T2_thread-safety`, commit `8158637`.

| Ejercicio | Consigna | Resolución |
|---|---|---|
| 1 | Incorporar el proyecto, copiar el `GenericService` de la clase anterior y correr `GenericServiceConcurrencyTest`. [PC-T02, p. 3] | `src/main/java/.../service/GenericServiceImpl.java` |
| 2 | Corregir las aserciones del test y subir a 100 threads con 10 000 visitas cada uno. [PC-T02, p. 10] | `src/test/java/.../threadSafety/e1/GenericServiceConcurrencyTest.java`: espera con `join()` a los threads y con `Future#get()` a las tareas del pool antes de verificar |
| 3 | Volver thread safe el servicio. [PC-T02, p. 20] | Todos los métodos de `GenericServiceImpl` son `synchronized` |

Otros cambios sobre el proyecto de la cátedra:

- `ReentrantReadWriteLockExample`: completa el ejemplo de atómicos (`compareAndSet` sobre el valor leído e `incrementAndGet`) y reemplaza `Thread#getId` por `threadId`.
- `CyclicBarrierDemo`: agrega el chequeo de límites antes de procesar una fila.
- `CompletableFutureTest`: el nombre nulo sale de un método auxiliar, para que el compilador no lo detecte como constante.

```shell
cd practica/02-thread-safety/thread-safety && mvn test
```
