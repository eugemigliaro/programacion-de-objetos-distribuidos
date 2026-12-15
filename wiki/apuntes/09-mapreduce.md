# Apunte 9: MapReduce

> **Para qué sirve este apunte.** Todos los finales traen **una o dos preguntas de MapReduce "en palabras"**: dado un dataset y una consulta, describir sin codificar el mapper, el reducer y el post-procesamiento de cada job. Este apunte enseña el modelo, la API de Hazelcast (que usaste en el TPE2) y, sobre todo, **un método para resolver esas preguntas**, con ejemplos resueltos.
>
> Requisitos: [apunte 8](08-hazelcast.md) y la idea de particionar del [apunte 3](03-alternativas-a-la-sincronizacion.md#4-particionar-la-tarea). Fuentes: [HZ-T02] y [HZ-T03].

## 1. La idea

**MapReduce** es un modelo de programación para procesar **grandes volúmenes de datos** de manera **paralela y distribuida**, a partir de **primitivas simples**. Fue piedra fundacional del movimiento big data. [HZ-T02, p. 2]

Nace de un paper de Dean y Ghemawat en Google, a partir de mejorar los tiempos del algoritmo PageRank. Se apoya en tres ideas: [HZ-T02, p. 3]

1. las primitivas funcionales **`map` y `reduce`**, que le dan el nombre;
2. **subdividir** los datos para procesarlos en forma distribuida (*divide & conquer*);
3. trabajar lo más posible con los **datos locales** de cada nodo, evitando moverlos por la red (***data locality***).

### Todo es clave/valor

Cada dato de entrada y de salida es un par: una **clave**, que clasifica o identifica, y un **valor**, con el contenido. Ambos pueden ser tan simples como un número o tan complejos como un registro. Cada etapa es una función de par en par: [HZ-T02, p. 4]

```
[k2, v2] = F(k1, v1)
```

### Las tres etapas

| Etapa | Transforma | ¿Quién la programa? |
|---|---|---|
| **Map** | `(k1, v1)` → cero, uno o más `(k2, v2)` | Vos. |
| **Sort / shuffle** | todos los `(k2, v2)` → `(k2, [v2, v2, …])` | **El framework.** |
| **Reduce** | `(k2, [v2, …])` → `(k3, v3)` | Vos. |

[HZ-T02, p. 5]

### El "hola mundo": *word count*

Entrada: líneas de un texto, con clave = número de línea.

```
Map:     (1, "the cat the")  →  ("the",1) ("cat",1) ("the",1)
         (2, "the dog")      →  ("the",1) ("dog",1)
Shuffle:                     →  ("the",[1,1,1]) ("cat",[1]) ("dog",[1])
Reduce:                      →  ("the",3) ("cat",1) ("dog",1)
```

[HZ-T02, p. 6]

## 2. Cada etapa en detalle

### Map

Transforma los datos iniciales en información útil para la operación final. Puede: [HZ-T02, p. 7]

- **filtrar**: no emitir registros que no hacen falta;
- **proyectar**: no emitir valores que no hacen falta;
- **expandir**: agregar información de fuentes externas;
- **multiplicar**: emitir más de un par por dato (un país → una emisión por provincia; una frase → una por palabra).

Por eso **recibe un par y emite 0, 1 o más pares**. [HZ-T02, p. 7]

### Sort / shuffle

Lo hace el framework: toma cada par emitido por los mappers y **junta los valores de la misma clave** para enviarlos al reducer de esa clave. Es la parte delicada del framework, porque tiene que conservar los pares hasta que el reducer los consuma y **transmitirlos por red** al nodo que procesa esa clave. [HZ-T02, p. 11]

### Reduce

Se crea (o reutiliza) **un reducer por cada clave emitida**. Recibe **todos** los valores de esa clave, de todos los mappers, y los transforma en un valor final. [HZ-T02, p. 12]

### MapReduce como alternativa a SQL

| SQL | MapReduce |
|---|---|
| `SELECT` (proyección) y `WHERE` (filtro) | Mapper |
| `GROUP BY` | Sort/shuffle |
| Agregaciones (`SUM`, `COUNT`…), proyección final y `HAVING` | Reducer |
| `ORDER BY`, `LIMIT` | **No existe dentro del modelo** |

**No hay ordenamiento global**, porque cada reducer emite por su clave sin ver las demás. Eso, y otras consultas complejas, se resuelve con un **post-procesamiento** o **encadenando un segundo MapReduce** sobre los resultados del primero. [HZ-T02, p. 24]

Esta tabla es la llave para traducir cualquier consulta: escribila mentalmente en SQL y después mapeá cada cláusula.

## 3. MapReduce en Hazelcast

Hazelcast trae una implementación con un **DSL basado en el patrón Builder**. [HZ-T02, p. 17]

### Las piezas

```java
// 1. Mapper: por cada par de entrada, emite con el context
public class TokenizerMapper implements Mapper<String, String, String, Long> {
    @Override
    public void map(String key, String value, Context<String, Long> context) {
        Pattern.compile("\\s+").splitAsStream(value.toLowerCase())
               .forEach(word -> context.emit(word, 1L));
    }
}

// 2. Reducer: hace falta una factory, porque hay un reducer por clave
public class WordCountReducerFactory implements ReducerFactory<String, Long, Long> {
    @Override
    public Reducer<Long, Long> newReducer(String key) { return new WordCountReducer(); }

    private static class WordCountReducer extends Reducer<Long, Long> {
        private long sum;
        @Override public void reduce(Long value) { sum += value; }
        @Override public Long finalizeReduce()  { return sum; }
    }
}

// 3. El job
JobTracker tracker = hz.getJobTracker("word-count");
KeyValueSource<String, String> source = KeyValueSource.fromMap(hz.getMap("words"));
Job<String, String> job = tracker.newJob(source);
ICompletableFuture<Map<String, Long>> future = job
        .mapper(new TokenizerMapper())
        .reducer(new WordCountReducerFactory())
        .submit();
Map<String, Long> result = future.get();
```

[HZ-T02, p. 8] [HZ-T02, p. 9] [HZ-T02, p. 13] [HZ-T02, p. 14] [HZ-T02, p. 17] [HZ-T02, p. 18] [HZ-T02, p. 19]

| Pieza | Qué es |
|---|---|
| `JobTracker` | Punto de entrada, desde la instancia de Hazelcast (cliente o member). [HZ-T02, p. 17] |
| `KeyValueSource` | Cómo el job itera la colección: `fromMap`, `fromList`, `fromMultiMap`… En colecciones sin clave (todo lo que no es mapa), la clave es el nombre de la colección. [HZ-T02, p. 18] |
| `Job` | Builder: `.mapper(...)`, `.reducer(...)`, `.submit()`. [HZ-T02, p. 19] |
| `ICompletableFuture` | Lo que devuelve `submit()`: se espera con `get()` o se registra un `ExecutionCallback` con `andThen` (`onResponse`, `onFailure`). [HZ-T02, p. 19] [HZ-T02, p. 20] Son los futuros del [apunte 1](01-concurrencia-y-threads.md#futurev-el-resultado-que-todavía-no-llegó). |

### Cómo corre en el cluster

- **Mappers:** a cada mapper se le asigna **una partición del nodo donde corre** (*data locality*). Un nodo con varias particiones puede tener varios mappers, y un mapper que termina puede recibir otra partición. La operación map es naturalmente *thread safe*. [HZ-T02, p. 10]
- **Ciclo de vida del reducer:** al llegar una clave nueva, la factory crea el reducer; `beginReduce` una vez; `reduce` por cada valor; `finalizeReduce` al final para obtener el valor. [HZ-T02, p. 15]
- Como los valores llegan en ***chunks***, un reducer puede quedar suspendido y reanudarse **en otro thread**. Antes de Hazelcast 3.3 no había garantías de visibilidad y había que declarar `volatile` las variables de instancia. [HZ-T02, p. 16] (Visibilidad y *happens-before*: [apunte 2](02-thread-safety.md#3-happens-before).)
- **Requisitos:** todos los nodos necesitan en el CLASSPATH el mapper, el reducer, las clases de claves y valores y las de apoyo (no hay carga dinámica de clases), y la misma configuración. [HZ-T02, p. 21]

## 4. Las etapas opcionales

En la práctica hay tres etapas más, **todas opcionales**: una **preliminar** de carga y selección, un **combiner** después del mapper y un **post-procesado** final. [HZ-T03, p. 2]

```
KeyPredicate → Mapper → Combiner → (shuffle) → Reducer → Collator
  (filtra)                (pre-suma            (agrega)   (ordena, top n;
                           en el nodo)                     corre en el cliente)
```

### `KeyPredicate`: filtrar antes de mapear

`evaluate(key)` decide si el par se procesa (si devuelve `false`, se descarta). Sirve, por ejemplo, para elegir un rango de datos. Se agrega con `.keyPredicate(...)`. [HZ-T03, p. 4] [HZ-T03, p. 6] En el word count, con clave = número de línea, `Integer.parseInt(key) < 100` procesa sólo las primeras 100 líneas. [HZ-T03, p. 5] La condición se evalúa al recorrer las particiones de cada miembro; sólo un `KeyValueSource` propio con `getAllKeys` permite filtrar de antemano. [HZ-T03, p. 4]

### Combiner: pre-reducir en el nodo del mapper

**El problema:** si un mapper emite un millón de `("the", 1)`, viajan un millón de pares por la red al reducer, y la red se congestiona. [HZ-T03, p. 8]

**La solución:** un **combiner** funciona como un reducer **en el mismo nodo del mapper**: acumula antes de enviar, y viaja `("the", 1000000)` (o unos pocos parciales). [HZ-T03, p. 9]

- Se instancia **uno por clave y por mapper**, así que también necesita una factory. [HZ-T03, p. 9]
- **Su tipo de salida debe coincidir con el tipo de entrada del reducer.** [HZ-T03, p. 9]
- Se agrega con `.combiner(...)`. [HZ-T03, p. 13]

A diferencia del reducer, **no espera todos los valores**: acumula hasta completar un **chunk** y emite ese **resultado parcial**. Ciclo de vida: [HZ-T03, p. 12]

1. la factory lo crea cuando aparece una clave nueva;
2. `beginCombine`: **una sola vez**;
3. `combine`: por cada valor;
4. `finalizeChunk`: al acabarse el chunk, devuelve el parcial que se envía al reducer;
5. **`reset`: después de cada `finalizeChunk`**, para preparar el chunk siguiente;
6. `finalizeCombine`: **una sola vez**, al final.

```java
private static class WordCountCombiner extends Combiner<Long, Long> {
    private long sum;
    @Override public void combine(Long value) { sum += value; }
    @Override public Long finalizeChunk()     { return sum; }
    @Override public void reset()             { sum = 0L; }
}
```

[HZ-T03, p. 11]

> **Pregunta de final: ¿para qué sirve el combiner y por qué hace falta `reset`?** [FN-X02, p. 10] [FN-X05]
>
> Sirve para reducir el tráfico de red agregando en el nodo del mapper. `reset` hace falta porque **la misma instancia** procesa varios chunks de su clave: si no vuelve el acumulador a cero, el segundo chunk arrastra la suma del primero, y como el reducer **suma los parciales**, cuenta valores dos veces *(inferencia a partir del ciclo de vida)*. Ejemplo: chunks de 1000 unos; sin `reset` se envían 1000 y 2000, el reducer da 3000 en lugar de 2000. Una respuesta de Campus de 2019 lo justifica con la reutilización "para diferentes claves"; no coincide con la lámina actual. Ver [Dudas y conflictos](../dudas-y-conflictos.md). [FN-X07, p. 12]

**¿Cuándo se puede usar combiner?** Cuando la operación del reducer se puede aplicar por partes y combinar después: suma, conteo, máximo, mínimo. [HZ-T03, p. 8] **No** se puede, tal cual, para:

- **promedios**: el promedio de promedios es incorrecto; el combiner tiene que emitir (suma, cantidad) y el reducer dividir al final *(inferencia)*;
- **contar distintos**: el combiner no puede emitir "cuántos distintos vio", porque el mismo elemento puede aparecer en otro nodo; a lo sumo puede emitir el **conjunto** parcial *(inferencia)*.

### Collator: post-procesar en el cliente

Recibe un `Iterable` con **todas las salidas** del job (en MapReduce, `Map.Entry<K, V>`) y devuelve lo que quieras: un mapa, una lista ordenada o un único objeto. **Se ejecuta en el nodo cliente.** [HZ-T03, p. 15] [HZ-T03, p. 16] Se pasa en `submit(collator)`. [HZ-T03, p. 18]

```java
public class WordCountCollator
        implements Collator<Map.Entry<String, Long>, List<Map.Entry<String, Long>>> {
    @Override
    public List<Map.Entry<String, Long>> collate(Iterable<Map.Entry<String, Long>> values) {
        return StreamSupport.stream(values.spliterator(), false)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toList());
    }
}
```

Ordena por cantidad descendente y desempata alfabéticamente: justo lo que el modelo no puede hacer. [HZ-T03, p. 17]

### `HazelcastInstanceAware`

Si un mapper o una factory de reducer o combiner necesita consultar **otra** estructura distribuida (por ejemplo, traducir un id a un nombre), implementa `HazelcastInstanceAware`; la instancia se guarda `transient` (no se serializa) y la factory se la pasa al reducer o combiner que crea. [HZ-T02, p. 8] [HZ-T03, p. 33] [HZ-T03, p. 35] Es un *trade-off*: emitir ids chicos ahorra red, pero cada búsqueda puede ir a una partición remota; hay que medir. [HZ-T03, p. 31] El collator, como corre en el cliente, puede recibir esos datos por constructor. [HZ-T03, p. 34]

### Clases propias como claves o valores

Todo lo que se emite **viaja por la red**: tiene que ser serializable (`DataSerializable` con constructor vacío, [apunte 8](08-hazelcast.md#6-serialización)). Si no, falla con `HazelcastSerializationException`. [HZ-T03, p. 23] [HZ-T03, p. 24] Si además se usa como **clave**, necesita `equals` y `hashCode`, porque el shuffle compara claves. [HZ-T03, p. 27] [HZ-T03, p. 28]

## 5. Cómo resolver un MapReduce "en palabras"

La consigna del final pide, **para cada job de la cadena**: [FN-X03]

1. comportamiento del **mapper**;
2. **clave y valor** que emite el mapper;
3. comportamiento del **reducer**;
4. **clave y valor** que emite el reducer;
5. si hace falta **post-procesamiento**.

### Método en seis pasos

1. **Leé la consulta entera y subrayá qué devuelve**: ¿un valor por qué cosa? ¿ordenado cómo? ¿top *n*? ¿"uno por grupo"?
2. **Escribila en SQL** (aunque sea mentalmente). `WHERE` → filtro del mapper; `GROUP BY` → **clave** que emite el mapper; la función de agregación → reducer; `ORDER BY`/`LIMIT` → post-proceso.
3. **Diseñá el mapper:** qué filtra, qué clave emite (la del `GROUP BY`; si agrupa por dos cosas, una **clave compuesta**) y qué valor (lo mínimo que necesita el reducer). Si un registro aporta a varios grupos (una película con varios directores), emite **varios pares**.
4. **Diseñá el reducer:** qué agrega (suma, cuenta, máximo, conjunto de distintos) y qué emite.
5. **¿La respuesta es "el máximo por grupo" o hay que reagrupar?** Entonces hace falta un **segundo job** (o un post-proceso) cuya clave sea el grupo de afuera.
6. **Post-proceso:** ordenar, filtrar por umbral (`HAVING` sobre el total, si no lo hizo el reducer), top *n*. En Hazelcast, un collator; si la consigna habla de MapReduce genérico, escribí "procesamiento posterior", porque el collator es de Hazelcast. [FN-X07, p. 24]

Y cerrá **verificando que la salida responda toda la consulta**. Un comentario de corrección de julio de 2024 es justamente sobre eso: una respuesta que sumaba pasajeros por estación y línea pero **no elegía la estación con más pasajeros de cada línea** recibió "no está sacando cuál es la estación más concurrida de cada línea". [FN-X05]

### Trampas frecuentes

- **Ordenar o top *n* dentro del reducer:** imposible, cada reducer ve una sola clave. Va al post-proceso. [HZ-T02, p. 24]
- **Contar distintos sumando 1:** cuenta repetidos. El reducer tiene que juntar un **conjunto** y emitir su tamaño.
- **Sumar cuando corresponde el máximo:** si cada registro es una "foto" de un acumulado (likes de un tweet en cada retweet), sumar cuenta de más.
- **Promedios con combiner:** ver arriba.
- **Olvidar el filtro** (el año pedido, el tipo de evento).

### Ejemplos resueltos

**1. Top 10 de barrios con más especies distintas de árboles, descendente.** [FN-X03] [FN-X06] Registros: `id → (barrio, calle, especie)`.

| | |
|---|---|
| Mapper | Por cada árbol emite `(barrio, especie)`. |
| Reducer | Por barrio, junta las especies en un **conjunto** (sin repetidos) y emite `(barrio, cantidadDeEspeciesDistintas)`. |
| Post-proceso | Ordenar descendente por cantidad y quedarse con 10. |

No sirve emitir `(barrio, 1)`: contaría árboles, no especies distintas.

**2. Estación con más pasajeros de cada línea en 2021, ordenado por línea.** [FN-X04] [FN-X05] Registros: `id → (estación, línea, fechaHora, pasajeros)`, hasta 24 por día por molinete.

| | |
|---|---|
| Job 1, mapper | Filtra `fechaHora` en 2021; emite `((línea, estación), pasajeros)`. |
| Job 1, reducer | Suma; emite `((línea, estación), total)`. |
| Job 2, mapper | Reagrupa: emite `(línea, (estación, total))`. |
| Job 2, reducer | Se queda con la estación de mayor total; emite `(línea, (estación, total))`. |
| Post-proceso | Ordenar alfabéticamente por línea. |

El job 2 puede reemplazarse por un post-proceso que agrupe por línea. Lo que **no** puede faltar es elegir el máximo por línea: es lo que le corrigieron al alumno. [FN-X05] Un combiner es válido en el job 1 (es una suma).

También se puede hacer en **un solo job**: el mapper emite `(línea, (estación, pasajeros))` y el reducer de cada línea suma por estación en un mapa y devuelve la de mayor total. [FN-X06] Es válido, pero todo el trabajo de una línea queda en un solo reducer y no admite un combiner que sume *(inferencia)*.

**3. Director más taquillero por década.** [FN-X03] [FN-X06] Registros: `id → (título, [directores], …, fechaEstreno, taquilla, …)`.

| | |
|---|---|
| Job 1, mapper | Calcula la década de la fecha de estreno; **por cada director** de la película emite `((década, director), taquilla)`. |
| Job 1, reducer | Suma; emite `((década, director), total)`. |
| Job 2 | Emite `(década, (director, total))`; el reducer se queda con el máximo. |
| Post-proceso | Ordenar por década si se pide. |

La clave de entrada es el `id`, así que los títulos repetidos (remakes) no molestan. Conviene **aclarar el supuesto** para películas con varios directores: acá cada uno suma la taquilla completa. Una respuesta de alumno emite "el director" de cada película, como si fuera un solo valor: el campo es una lista. [FN-X06]

**4. Top 10 de destinos de despegues desde EZE.** [FN-X04] Mapper: filtra tipo "Despegue" y origen EZE, emite `(destino, 1)`. Reducer: suma. Post-proceso: ordenar descendente y tomar 10. Combiner válido. Ojo con olvidar el filtro de tipo, como una de las respuestas de alumnos: si el dataset registra también el aterrizaje con origen EZE, el vuelo se cuenta dos veces. [FN-X06] *(el doble conteo es inferencia)*

**5. Ranking de tweets por likes**, donde cada retweet trae los likes del original en ese momento. [FN-X02, p. 14] Mapper: emite `(idTweetOriginal, likes)`. Reducer: **máximo** (los likes no bajan; cada valor es una foto). Post-proceso: ordenar descendente.

**6. Venta diaria promedio por ciudad y año (365 días).** [FN-X02, p. 15] Mapper: `((ciudad, año), monto)`. Reducer: suma y divide por 365. Un combiner puede sumar, pero la división va **sólo** en el reducer.

**7. Departamentos que aparecen en al menos *n* provincias, descendente.** [FN-X02, p. 11] Mapper: `(departamento, provincia)`. Reducer: tamaño del **conjunto** de provincias. Post-proceso: filtrar ≥ *n* y ordenar. (El filtro también podría ir en el reducer, como un `HAVING`, emitiendo sólo si llega a *n*.)

Más ejemplos con sus fuentes: [Examen final](../temas/examen-final.md#plantilla-para-las-preguntas-de-mapreduce).

## 6. Autoevaluación

<details><summary>1. ¿Qué etapa no se programa y qué hace?</summary>

Sort/shuffle: agrupa por clave todos los pares emitidos por los mappers y los envía al reducer de cada clave, transmitiéndolos por red. [HZ-T02, p. 5] [HZ-T02, p. 11]
</details>

<details><summary>2. ¿Por qué el reducer necesita una factory?</summary>

Porque se crea un reducer por cada clave única emitida, y la clave llega como parámetro de `newReducer`. [HZ-T02, p. 15]
</details>

<details><summary>3. ¿Por qué no se puede ordenar el resultado dentro del modelo?</summary>

Porque cada reducer emite por su clave sin ver las demás. Se ordena en un post-procesamiento (collator) o en un segundo job. [HZ-T02, p. 24]
</details>

<details><summary>4. ¿Dónde corre el collator y dónde el combiner?</summary>

El collator en el cliente, sobre el resultado final. El combiner en el nodo del mapper, antes de enviar por red. [HZ-T03, p. 9] [HZ-T03, p. 16]
</details>

<details><summary>5. ¿Qué pasa si el combiner no implementa <code>reset</code>?</summary>

Cada chunk arrastra el acumulado del anterior; el reducer suma esos parciales y cuenta valores más de una vez. [HZ-T03, p. 11] [HZ-T03, p. 12]
</details>

<details><summary>6. "Para cada género, la película con mejor rating promedio." ¿Cuántos jobs?</summary>

Job 1: mapper `(idPelícula, rating)` por cada review (con el género en la clave o en el valor); reducer promedio por película. Job 2: `(género, (película, promedio))` y máximo por género. O un post-proceso que agrupe por género. *(Ejercicio propio, inferencia.)*
</details>

<details><summary>7. ¿Qué tiene que cumplir una clase propia usada como clave de emisión?</summary>

Ser serializable (`DataSerializable` con constructor vacío), porque viaja por la red, y tener `equals` y `hashCode`, porque el shuffle agrupa por clave. [HZ-T03, p. 27] [HZ-T03, p. 28]
</details>

## Para practicar

- Word count y "palabra más larga por letra" (MapReduce I); predicado, combiner y collator sobre el word count (MapReduce II). [HZ-T02, p. 22] [HZ-T02, p. 23] [HZ-T03, p. 19]
- Alquiler de bicicletas: serialización y viajes entre pares de estaciones. [HZ-T03, p. 23] [HZ-T03, p. 25]
- Resoluciones propias: [`practica/07-mapreduce/`](../../practica/07-mapreduce/). El TPE2 aplica todo esto: [TPE2: servicios de trenes](../temas/tpe2-servicios-de-trenes.md).
- Resumen compacto: [MapReduce con Hazelcast](../temas/mapreduce-con-hazelcast.md).
