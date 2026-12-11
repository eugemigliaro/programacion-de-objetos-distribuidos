# Unidad 3: alternativas a la sincronización

Resoluciones propias de los ejercicios de la tercera presentación de concurrencia, sobre el proyecto `concurrency-iii`. [PC-T03] [PC-C03] Origen: `POD-ITBA/Ejs/T3_concurrency-iii`, commit `8158637`.

| Ejercicio | Consigna | Resolución |
|---|---|---|
| 1 | Volver inmutable a `Subscriber`. [PC-T03, p. 6] | `inmutable/Subscriber.java`: campos `final`, copia defensiva de la fecha en constructor y getter, `List.copyOf` al construir y una copia al devolver |
| 2 | Que el consumer imprima la suma de los números recibidos al terminar. [PC-T03, p. 17] | `pubsub/NumbersConsumer.java` |
| 3 | Comparar `Arrays#sort` y `Arrays#parallelSort` con 10, 25 y 50 millones de enteros, promediando 4 corridas. [PC-T03, p. 23] [PC-T03, p. 24] | `src/test/java/.../e3/SortBenchmark.java` |
| 4 | Una tarea que imprima el timestamp cada 10 s y otra que la cancele a los 60 s. [PC-T03, p. 31] | `src/test/java/.../e4/ScheduledTest.java` (`scheduleAtFixedRate` y `schedule` con `cancel(false)`; el test dura unos 65 s) |

El TP de la unidad (`PC-P03`) es otra consigna y no está resuelto acá.
