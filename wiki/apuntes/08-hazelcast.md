# Apunte 8: Hazelcast

> **Para qué sirve este apunte.** Hazelcast es la implementación concreta de los conceptos del [apunte 7](07-almacenamiento-distribuido.md) que usa la materia (y sobre la que corre MapReduce y el TPE2). Las preguntas de final que más se repiten salen de acá: **split brain** (en cinco fuentes distintas) y **cómo se elige el dueño de una partición**. Al terminarlo tenés que poder explicar la arquitectura del cluster, el particionado en 271 particiones, las réplicas, la configuración, la serialización y las estructuras distribuidas.
>
> Fuentes: segunda parte de [HZ-T01] y la guía de configuración Java [HZ-G01]. La materia usa **Hazelcast 3.8.6**. [HZ-T01, p. 29] [HZ-G01, p. 4]

## 1. Qué es

Hazelcast es un **grid de datos en memoria, distribuido y open source**, escrito en Java con dependencias mínimas, que puede correr **embebido** en la aplicación o en una arquitectura **cliente/servidor**. [HZ-T01, p. 26]

"Grid de datos en memoria" quiere decir: los datos viven en la RAM de los nodos del cluster, repartidos entre ellos, y se acceden como si fueran colecciones locales.

### Las colecciones distribuidas

Hazelcast redefine estructuras de datos **respetando la interfaz de Java**: `IMap`, `IList`, `IQueue`, `ITopic`, entre otras. Si querés que los datos se distribuyan, **tenés que usar estas**: una colección común de Java sólo existe en el nodo que la declara. [HZ-T01, p. 27]

```java
public interface IMap<K, V> extends ConcurrentMap<K, V>, LegacyAsyncMap<K, V> { ... }
```

Como `IMap` extiende `ConcurrentMap`, se puede usar "como si no fuera distribuido". [HZ-T01, p. 74] Esto es la **transparencia de acceso** de RM-ODP ([apunte 6](06-sistemas-distribuidos-y-big-data.md#transparencias-lo-más-preguntable-de-la-unidad)) en la práctica *(inferencia que conecta ambas unidades)*.

Tipos que ofrece: Map, MultiMap, Cache, Queue, Ringbuffer, Set, List, Replicated Map, Cardinality Estimator, Topic, Lock, Semaphore, AtomicLong, AtomicReference, IdGenerator y CountDownLatch. [HZ-T01, p. 73] Casi todos son versiones distribuidas de lo visto en concurrencia.

**Casos de uso:** data grid en memoria, caching, microservicios, sesiones web en cluster, mensajería, NoSQL en memoria, escalar aplicaciones y procesamiento distribuido. [HZ-T01, p. 28]

## 2. El cluster

### Tipos de nodo

| Tipo | ¿Guarda datos? | Para qué |
|---|---|---|
| **Member** (*node member*) | Sí | El tipo por defecto: guarda datos distribuidos **y** ejecuta tareas distribuidas. |
| **Lite member** | No | Lanza tareas y otras acciones, como registrar *listeners*. |
| **Native client** | No es nodo del cluster | Se conecta en modo **cliente/servidor** para poner datos o pedir ejecuciones. |

[HZ-T01, p. 32] En el TPE2, el servidor levanta members y el programa de consultas es un native client.

### Coordinación: *peer-to-peer* con coordinador

El cluster es ***peer-to-peer***: **no hay master** fijo, cualquier nodo puede asumir el control. Entre otros beneficios, **elimina el *single point of failure*** (a diferencia del Name Node de HDFS). [HZ-T01, p. 33]

Para coordinar y asignar trabajo y particiones se elige como **coordinador al nodo más antiguo** del cluster. [HZ-T01, p. 33] El coordinador: [HZ-T01, p. 34]

- tiene la **tabla de particiones**: qué nodo es *owner* (dueño) y cuál *backup* de cada partición;
- la **distribuye a todos** los nodos;
- cuando llega o se va un nodo, la **actualiza y la vuelve a distribuir**;
- si **se cae**, el **siguiente nodo más viejo** pasa a ser coordinador y recalcula la tabla.

> **Pregunta de final: "¿cómo se selecciona por defecto el dueño de una partición?"** [FN-X01] [FN-X02, p. 10] [FN-X04]
>
> Respuesta completa: el nodo más antiguo es el **coordinador**; él arma la tabla de particiones repartiendo las 271 particiones (primarias y backups) entre los miembros, y la distribuye. Cada clave cae en la partición `hash(clave) % 271`, y su dueño es el que la tabla asigna a esa partición. [HZ-T01, p. 33] [HZ-T01, p. 34] [HZ-T01, p. 36]
>
> Errores típicos: responder "el nodo más antiguo": el más antiguo **no es el dueño** de todo, es quien **asigna** los dueños. [FN-X01] O atribuir la elección al *consistent hashing*: el hash sólo decide **a qué partición** va cada clave; **quién es dueño** de cada partición lo decide el coordinador en la tabla. [FN-X06] [HZ-T01, p. 33] [HZ-T01, p. 36] En diciembre de 2018 esa respuesta valió 0: "Responde como se elige el dueño del dato, no de la partición". [FN-X07, p. 27] [FN-X07, p. 28]

## 3. Particiones y réplicas

### 271 particiones

Cada estructura se divide en **271 particiones** repartidas entre los nodos, con posibles réplicas. Aunque los datos estén distribuidos, **cualquier nodo accede a la totalidad**: lo que no tiene se lo pide a otro nodo. [HZ-T01, p. 35]

La partición de un objeto se calcula así: [HZ-T01, p. 36]

```
nro_partición(objeto) = hash(objeto) % 271
```

Ejemplo de la cátedra: [HZ-T01, p. 37]

```java
Map<String, String> materias = hz.getMap("materias");
materias.put("72.02", "Embedded Systems");   // hash % 271 = 142
materias.put("72.23", "Compiladores");       // hash % 271 = 23
materias.put("72.14", "POD");                // hash % 271 = 142  ← misma partición que 72.02
```

Dos claves distintas pueden caer en la misma partición; la partición es la **unidad** que se asigna a un nodo y que se mueve.

> La lámina llama a esto *consistent hashing*. **Conocimiento general:** `hash % 271` es hashing modular sobre una cantidad **fija** de particiones; lo que evita rehashear claves cuando cambia el cluster es que se mueven particiones enteras, nunca se recalcula a qué partición va una clave. Además, las láminas de migración intercambian las particiones del ejemplo. Ambas cosas están en [Dudas y conflictos](../dudas-y-conflictos.md).

### Cuántas particiones tiene cada nodo

Preguntas de la propia cátedra: [HZ-T01, p. 38]

- **Un solo nodo:** no hay backup (no tiene sentido replicar en el mismo nodo).
- **Dos nodos con backup:** cada uno tiene ≈ 271/2 primarias y ≈ 271/2 backups (del otro).
- **Tres nodos:** cada uno ≈ 271/3 primarias y ≈ 271/3 backups (de los otros).

### Réplicas sincrónicas y asincrónicas

- Por defecto las réplicas se actualizan **sincrónicamente** con la partición principal: la escritura no termina hasta que la réplica la confirma. [HZ-T01, p. 39]
- Por eso **por defecto hay una sola réplica**: el sincronismo cuesta performance. La cantidad es configurable. [HZ-T01, p. 39]
- Para que las escrituras respondan más rápido se pueden configurar **réplicas asincrónicas**. Garantizan sólo **consistencia eventual**: más performance, pero se puede leer un dato ***stale*** (desactualizado). [HZ-T01, p. 43]

### Qué pasa cuando cae o entra un nodo

- **Cae el *owner* de una partición:** el nodo que tenía la réplica pasa a ser el nuevo owner (su réplica es ahora la principal), y otro nodo recibe una réplica nueva. [HZ-T01, p. 40]
- **Entra o sale un nodo:** empieza la **migración** de particiones, de modo que **nunca principal y réplica queden en el mismo nodo**. [HZ-T01, p. 40] [HZ-T01, p. 41] [HZ-T01, p. 42]

Esto es la elasticidad y la tolerancia a fallos del [apunte 7](07-almacenamiento-distribuido.md#6-elasticidad-y-tolerancia-a-fallos), resueltas sin master fijo.

## 4. Configuración

Hay cuatro formas: XML declarativo (`hazelcast.xml`), programática desde Java, propiedades del sistema o contexto de Spring. [HZ-T01, p. 45]

### Declarativa (`hazelcast.xml`)

**Member discovery** (cómo se encuentran los nodos): [HZ-T01, p. 46]

- **multicast**: no recomendado en producción, porque la comunicación por UDP es problemática y suele estar bloqueada;
- **TCP/IP**: se listan los miembros posibles;
- frameworks como Zookeeper o Consul;
- clouds como AWS o Azure.

**Grupo:** con el mismo discovery pueden convivir **clusters independientes** si cada uno define un `<group>` con nombre y password. Eso da además cierta "seguridad" para unirse. [HZ-T01, p. 47]

```xml
<group>
  <name>dev</name>
  <password>dev-pass</password>
</group>
```

**Por colección**, configurada por nombre: [HZ-T01, p. 48]

```xml
<map name="materias">
  <backup-count>2</backup-count>              <!-- réplicas sincrónicas -->
  <async-backup-count>1</async-backup-count>  <!-- réplicas asincrónicas -->
  <read-backup-data>true</read-backup-data>   <!-- se puede leer de las réplicas -->
</map>
```

`read-backup-data` es la decisión "¿se puede leer de las réplicas?" del [apunte 7](07-almacenamiento-distribuido.md#4-consistencia-cuándo-está-escrito-un-dato): leer de una réplica es más rápido, pero puede devolver datos viejos *(inferencia)*. El `hazelcast.xml` que da la cátedra usa por defecto `backup-count` 1 y `async-backup-count` 0. [HZ-C01]

### Programática (Java)

Servidor y cliente reciben un objeto de configuración que se completa con setters. [HZ-T01, p. 58]

```java
// Servidor (member)
Config config = new Config();
config.setGroupConfig(new GroupConfig().setName("g0").setPassword("g0-pass"));
NetworkConfig network = new NetworkConfig();
network.getJoin().getTcpIpConfig().addMember("10.45.67.32").setEnabled(true);
network.setInterfaces(new InterfacesConfig().setInterfaces(List.of("192.168.1.*")).setEnabled(true));
config.setNetworkConfig(network);
HazelcastInstance hz = Hazelcast.newHazelcastInstance(config);
// ...
hz.shutdown();

// Cliente
ClientConfig clientConfig = new ClientConfig();
clientConfig.setGroupConfig(new GroupConfig().setName("g0").setPassword("g0-pass"));
clientConfig.getNetworkConfig().addAddress("192.168.1.51:5701");
HazelcastInstance client = HazelcastClient.newHazelcastClient(clientConfig);
// ...
HazelcastClient.shutdownAll();
```

| Clase | Lado | Qué configura |
|---|---|---|
| `Config` / `ClientConfig` | servidor / cliente | La configuración completa. [HZ-T01, p. 59] [HZ-T01, p. 60] |
| `GroupConfig` | ambos | Nombre y password del grupo: sólo los del mismo grupo forman cluster. [HZ-T01, p. 61] |
| `NetworkConfig` | servidor | Cómo se conforma el cluster. [HZ-T01, p. 62] |
| `JoinConfig` | servidor | Multicast o TCP/IP (listar miembros es más seguro). [HZ-T01, p. 63] |
| `InterfacesConfig` | servidor | Qué interfaz de red usar. [HZ-T01, p. 64] |
| `ClientNetworkConfig` | cliente | Al menos una dirección de un nodo del cluster. [HZ-T01, p. 66] |
| `ManagementCenterConfig` | servidor | La webapp de monitoreo (versión coincidente con Hazelcast). [HZ-T01, p. 67] [HZ-G01, p. 4] |

Para tests, `TestHazelcastFactory` crea un member y un cliente en el mismo proceso. [HZ-G01, p. 3]

### Consola

`java -jar hazelcast-all-3.8.6.jar` levanta un nodo con consola; al sumarse miembros aparecen listados. Comandos: `help`, `ns <nombre>` para cambiar de colección (el *namespace*, que se ve entre corchetes), `m.put clave valor`, `m.get clave`, `m.size`, `m.iterator`. [HZ-T01, p. 29] [HZ-T01, p. 30] [HZ-T01, p. 31] [HZ-T01, p. 55]

## 5. Split brain

**La pregunta más repetida de todos los finales:** está en siete de los ocho exámenes completos que se conocen, incluidos los cuatro de 2023 en adelante. [FN-X01] [FN-X02, p. 10] [FN-X03] [FN-X04] [FN-X05] [FN-X06] [FN-X07, p. 3] [FN-X07, p. 10] [FN-X07, p. 27]

### Qué es

Un cluster sufre un ***split brain*** cuando, **por problemas de comunicación**, se divide en **dos partes autónomas**. Es grave porque: [HZ-T01, p. 49]

- **los dos "clusters" siguen funcionando**;
- pueden recibir **actualizaciones en conflicto** (por ejemplo, dos valores distintos para la misma clave);
- cuando se reconectan, hay que decidir **cómo combinar (*merge*) los datos**.

Ojo: no es que se caigan nodos. Los nodos funcionan; lo que falla es la red entre ellos (la falla de red del [apunte 6](06-sistemas-distribuidos-y-big-data.md#fallas-propias-de-la-distribución)). Cada mitad cree que la otra se cayó, reasigna sus particiones a partir de las réplicas y sigue operando *(inferencia)*.

Tampoco lo produce **la caída del coordinador**: si cae, el siguiente nodo más antiguo toma su lugar y el cluster sigue siendo uno solo. [HZ-T01, p. 34] Una respuesta de alumno muy prolija dice que el split brain puede pasar "cuando se cae el nodo maestro" y no explica cómo se resuelve. [FN-X06] Las dos cosas están mal: la causa es la red, y la pregunta "¿cómo lo resuelve?" pide los pasos de abajo.

### Cómo lo resuelve Hazelcast

Al reconectarse: [HZ-T01, p. 50]

1. **Elige un líder** entre los líderes de los dos clusters: **el más viejo**.
2. **Decide qué cluster se integra al otro**: el **más chico**, o según una función.
3. **Por cada miembro del cluster que se integra:**
   1. **pausa su operación** (no acepta lecturas ni escrituras);
   2. **cierra la conexión** con su cluster;
   3. **se une al otro cluster**;
   4. **pide hacer merge** de los valores de **los mapas de los que es dueño**, según la **política** configurada. Las **otras colecciones** (listas, colas, etc.) **no se combinan**: se elige una de las dos versiones;
   5. **reanuda su operación**.

Para memorizar: **líder → quién se integra → pausar, desconectar, unirse, mergear mapas, reanudar.** Una respuesta de alumno invierte el orden (integra primero y elige al más viejo después): el orden importa. [FN-X05]

### La política de merge

Se configura por mapa con `<merge-policy>`. Políticas incorporadas: [HZ-T01, p. 51] [HZ-C01]

| Política | Qué valor gana ante un conflicto *(según el XML provisto)* |
|---|---|
| `PutIfAbsentMapMergePolicy` | El que ya estaba: la entrada se agrega sólo si no existe. |
| `PassThroughMergePolicy` | El que llega: sobrescribe. |
| `HigherHitsMapMergePolicy` | El que tuvo más accesos (*hits*). |
| `LatestUpdateMapMergePolicy` | El actualizado más recientemente. |

> La lámina y el `hazelcast.xml` provisto no coinciden en cuál es la política por defecto ni en qué hace `PassThroughMergePolicy`. Ver [Dudas y conflictos](../dudas-y-conflictos.md). Para el final, lo importante es saber que **la política decide qué valor queda cuando la misma clave tiene valores distintos en las dos mitades**, y que sólo se aplica a los mapas.

`FN-X02` menciona una cantidad mínima de nodos para operar y una `SplitBrainException`; eso no está en las láminas. [FN-X02, p. 10]

## 6. Serialización

Todo lo que se guarda en una colección distribuida **viaja por la red** entre nodos, así que tiene que poder **serializarse**. [HZ-T01, p. 69] Opciones: [HZ-T01, p. 70]

- `Serializable` (o `Externalizable`) de Java;
- `DataSerializable` o `IdentifiedDataSerializable` de Hazelcast (**las recomendadas**: usan Java NIO y son más eficientes);
- `Portable` de Hazelcast;
- serializadores propios.

```java
public class Employee implements DataSerializable {
    private String firstName;
    private int age;
    private Address address;            // también DataSerializable

    public Employee() {}                // obligatorio: Hazelcast lo instancia vacío

    @Override public void writeData(ObjectDataOutput out) throws IOException {
        out.writeUTF(firstName);
        out.writeInt(age);
        address.writeData(out);
    }
    @Override public void readData(ObjectDataInput in) throws IOException {
        firstName = in.readUTF();       // mismo orden que en writeData
        age = in.readInt();
        address = new Address();
        address.readData(in);
    }
}
```

Reglas: constructor sin parámetros, y **leer en el mismo orden en que se escribe**. [HZ-T01, p. 71]

## 7. Usar las estructuras

| Estructura | Uso | Fuente |
|---|---|---|
| `IMap` | `put`, `get` y los de `ConcurrentMap`: `putIfAbsent`, `replace(k, viejo, nuevo)`. | [HZ-T01, p. 75] |
| *Entry processor* | `map.executeOnKey(key, processor)`: procesa una entrada **atómicamente**, en el nodo dueño (por ejemplo, incrementar). | [HZ-T01, p. 76] |
| Queries | `map.values(new SqlPredicate("active AND age BETWEEN 18 AND 21"))` o con `Predicates.and(Predicates.equal(...), Predicates.between(...))`. | [HZ-T01, p. 77] |
| `IQueue` | Como `BlockingQueue`: `offer`/`poll` (con o sin timeout), `put`/`take` bloqueantes. | [HZ-T01, p. 78] |
| `ITopic` | Pub/sub: `addMessageListener` y `publish`. | [HZ-T01, p. 79] |
| `ILock` | `hz.getLock(nombre)`: `lock` + `unlock` en `finally`, o `tryLock` con timeout. | [HZ-T01, p. 80] |
| Lock por clave | `map.lock(key)` / `map.unlock(key)`. | [HZ-T01, p. 81] |

Fijate el paralelo con concurrencia: `ITopic` es el pub/sub del [apunte 3](03-alternativas-a-la-sincronizacion.md#3-pubsub-con-colas), los locks siguen la disciplina del `finally` del [apunte 2](02-thread-safety.md), y `executeOnKey` resuelve el "leer-modificar-escribir" que con `get` + `put` sería una carrera, ahora entre nodos *(inferencia)*.

## 8. Autoevaluación

<details><summary>1. ¿Por qué Hazelcast no tiene un SPOF y HDFS sí?</summary>

Hazelcast es peer-to-peer: el coordinador es el nodo más antiguo y, si cae, lo reemplaza el siguiente más viejo. HDFS depende de un Name Node especial (hasta la alta disponibilidad de 3.x). [HZ-T01, p. 33] [HZ-T01, p. 34] [HZ-T01, p. 23]
</details>

<details><summary>2. Con 4 nodos y <code>backup-count</code> 1, ¿cuántas particiones tiene cada nodo?</summary>

Aproximadamente 271/4 ≈ 68 primarias y otras tantas réplicas de particiones de otros nodos. [HZ-T01, p. 38] *(extensión del ejemplo de la lámina)*
</details>

<details><summary>3. ¿Qué cambia si paso de <code>backup-count</code> 1 a <code>async-backup-count</code> 1?</summary>

La escritura responde sin esperar a la réplica: más rápida, pero sólo con consistencia eventual; una lectura de la réplica puede devolver un dato viejo, y si el owner cae antes de replicar se pierde la escritura. [HZ-T01, p. 39] [HZ-T01, p. 43]
</details>

<details><summary>4. Explicá split brain y su resolución en Hazelcast.</summary>

Una falla de comunicación divide el cluster en dos partes que siguen operando y pueden recibir escrituras en conflicto. Al reconectarse: se elige como líder al más viejo de los dos líderes; se decide qué cluster se integra (el más chico); cada miembro de ese cluster pausa, cierra su conexión, se une al otro, pide el merge de los mapas de los que es dueño según la merge policy y reanuda; las demás colecciones no se combinan. [HZ-T01, p. 49] [HZ-T01, p. 50]
</details>

<details><summary>5. Si se cae el coordinador, ¿se produce un split brain?</summary>

No por sí solo: el siguiente nodo más antiguo pasa a ser coordinador y el cluster sigue siendo uno. El split brain lo causa un problema de comunicación que parte el cluster en dos partes autónomas. [HZ-T01, p. 34] [HZ-T01, p. 49]
</details>

<details><summary>6. ¿Por qué un <code>HashMap</code> común dentro de un member no se distribuye?</summary>

Porque sólo las estructuras de Hazelcast (`IMap`, `IList`, etc.) se particionan; una colección tradicional sólo existe en el nodo que la declara. [HZ-T01, p. 27]
</details>

<details><summary>7. ¿Qué dos reglas hay que cumplir al implementar <code>DataSerializable</code>?</summary>

Constructor sin parámetros, y leer los campos en el mismo orden en que se escribieron. [HZ-T01, p. 71]
</details>

## Para practicar

- Ejercicios 1 a 4 de la presentación: cluster con el jar, consola, `hazelcast.xml` con discovery TCP local y grupo propio, y el repositorio `hz-store`. [HZ-T01, p. 29] [HZ-T01, p. 31] [HZ-T01, p. 52] [HZ-T01, p. 56] Resoluciones propias: [`practica/06-hazelcast/`](../../practica/06-hazelcast/).
- Resumen compacto: [Hazelcast: cluster, configuración y estructuras](../temas/hazelcast-cluster-y-estructuras.md).
