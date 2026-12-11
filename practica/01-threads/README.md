# Unidad 1: threads

Resoluciones propias (Andy) de los ejercicios de la presentación de threads, sobre el proyecto de apoyo `concurrency`. [PC-T01] [PC-C01] Vienen del repositorio personal `POD-ITBA`, carpeta `Ejs/T1_concurrency`, commit `8158637`.

| Ejercicio | Consigna | Dónde está |
|---|---|---|
| 1 | Implementar `GenericService` de forma secuencial. [PC-T01, p. 5] | `concurrency/src/main/java/.../e1/GenericServiceImpl.java` (cola con `LinkedList`, contador de visitas, `NullPointerException` para nombres nulos e `IllegalStateException` con la cola vacía) |
| 2 | Probar `SleeperRunnable` y `SleepyThreads` con breakpoints, y cambiar la interrupción por un ciclo que imprima los nombres. [PC-T01, p. 27] | `.../e2/SleeperRunnable.java` y `.../e2/SleepyThreads.java` (corre las dos versiones: `runWithInterrupt` y `runPrintingNames`, que imprime `isAlive` y el estado) |
| 3 | Un thread que devuelva un número aleatorio. [PC-T01, p. 28] | `.../e2/RandomResultRunnable.java`: el resultado vive en el `Runnable` y se lee después de `join()` |
| 4 | `ExecutorTest` con un `CachedThreadPool` que registre 5 visitas en un `Future`. [PC-T01, p. 44] | `concurrency/src/test/java/.../e3/ExecutorTest.java`, con `shutdown` y `awaitTermination` antes de `shutdownNow` |

`ThreadTest` (`.../test/.../e2/`) agrega pruebas de `start`/`join`, de interrupción (el thread termina en `TERMINATED`) y del valor aleatorio entre 1 y 100.

El TP de la unidad (`PC-P01`) es otra consigna y no está resuelto acá.

```shell
cd practica/01-threads/concurrency && mvn test
```
