# Preguntas para estudiar (Final)

> Copia textual de la página pública de Notion
> <https://sequoia-dodo-e3c.notion.site/Preguntas-para-estudiar-Final-0913596429ff42409efb9f2947423c67>,
> extraída el 11/12/2026 con todos los desplegables abiertos. La página es de un
> alumno: las respuestas no son de la cátedra. Se conserva la estructura y el texto
> original; los desplegables se representan como encabezados de nivel 4 y su
> contenido debajo. La única imagen de la página se transcribió entre corchetes.

[Tabla de contenidos]

---

## Naranja

Hay algunas diapositivas que están toda naranja y según el fmeola y el mturrin son muy importantes:

#### Definir Stub.

Funciona de proxy a un objeto remoto en el cliente. Implementa los mismos métodos que la interfaz remota.

(es el proxy del lado del cliente)

#### ¿Qué hace el Stub?

Recibir las invocaciones del cliente y pasarlas por la red (método invocado y parámetros) y esperar los resultados para leerlos y transmitirlos al cliente.

#### Definir Skeleton

Es el proxy del lado del servidor.

#### ¿Qué hace el Skeleton?

Recibe el pedido del cliente, lo interpreta, obtiene los parámetros y llama al objeto remoto con los mismos. Una vez que recibe la respuesta, la transmite al cliente; aislando de esta manera al objeto remoto de la forma de comunicación.

#### Definir Serializar.

Significa convertir el estado de un objeto en un stream de bytes que pueda luego ser utilizado para obtener una copia de la información del objeto.

#### Definir De-Serializar.

Significa tomar un stream de bytes (que corresponden a un objeto serializado previamente) y obtener a partir de él un objeto con la información que tenía el objeto original.

#### Definir Marshalizar.

Codifica no solo la información que contiene el objeto, sino que también la información de la definición del objeto (ie. cómo construirlo, o al menos cómo encontrar la referencia de la definición).

#### Definir Un-Marshalizar.

Similar a De-Serializar, pero además permite obtener la definición del objeto.

#### ¿Qué es el Modelo de Consistencia Estricto?

Modelo ideal, por el cual toda escritura estará inmediatamente disponible y actualizada para lectura de todos. Además, se respetará el orden de cada operación de manera global.

#### ¿Qué es el Modelo de Consistencia Eventual?

Indica que luego de realizar una escritura, y de no mediar nuevas escrituras, pasado cierto tiempo todas las lecturas reflejarán el valor escrito.

#### Definir Hazelcast.

Es un grid de datos en memoria, distribuido y open-source. Realizado en Java con mínimas dependencias y la posibilidad de correr embebido o mediante una arquitectura client-server.

#### ¿Cuáles son los tipos de nodo de Hazelcast? Enumerarlos.

- Node member
- Lite member
- Native client

#### Definir los distintos tipos de nodos de Hazelcast. (abrir)

- **Node member**: Tipo de nodo por default. Estos tienen datos distribuidos y además realizan tareas distribuidas.
- **Lite member**: Nodos que no guardan información, sirven para lanzar tareas y otro tipo de acciones (como agregar listeners).
- **Native client**: No es un nodo del cluster, sino una manera en la que me puedo conectar a un cluster de manera cliente-servidor. Este cliente se utiliza para poner datos distribuidos dentro del cluster, o para pedir ejecutar cosas en el cluster.

#### ¿Qué es split brain?

Dado un cluster, se da un split brain cuando por problemas de comunicación el mismo se subdivide en 2 partes autónomas.

Esto puede causar graves fallas porque:

- Ambos cluster siguen funcionando.
- Pueden recibir actualizaciones que conflictúan (ej. 2 valores para la misma key).
- Si los “cluster” se vuelven a reconectar, cómo se realiza el merge de los datos.

Otras que no son naranjas pero vi que repite bastante son…

#### ¿Cuáles son las 3 características de REST?

- Arquitecura cliente-servidor
- Stateless
- Cacheable

Y otras que vi…

#### ¿Las bases de datos columnares, por su manera de guardar, son muy eficientes para que tipo de operación?

Las db columnares son muy eficientes para las consultas de agregación puesto que se guardan de manera tal que los datos de una misma columna están uno al lado del otro, por lo que hacer operaciones sobre una misma columna resulta muy eficiente.

Pongamos el ejemplo de que tenemos la tabla:

```
A  | B  | C
a1 | b1 | c1
a2 | b2 | c2
a3 | b3 | c3
```

En una db columnar los datos se guardan de la siguiente manera:

```
a1 | a2 | a3 | b1 | b2 | b3 | c1 | c2 | c3
```

Mientras que en una base de datos relacional se guardaría así:

```
a1 | b1 | c1 | a2 | b2 | c2 | a3 | b3 | c3
```

#### ¿Qué es el Batch Loader en GraphQL?

Es un concepto que se utiliza para mitigar el riesgo de caer en el problema de las n+1 queries en GraphQL. Esto sucede cuando realizamos una consulta y es necesario que para resolverla tengamos que hacer otra consulta (denominada subconsulta) porque necesitamos información de un campo externo pero asociado al elemento que estamos consultando. El Batch Loader simplifica la búsqueda de dicho atributo y hace eficiente la consulta del mismo.

#### En Hazelcast por defecto, ¿cómo se selecciona al dueño de la partición?

Se selecciona al nodo más antiguo como coordinador.

Y otras que por ahí toma…

#### ¿Cómo soluciona Hazelcast el problema del Split Brain?

[Imagen, transcripta: captura de una lámina.]

> Para resolver un *split brain* en Hazelcast se realizan los siguientes pasos:
>
> 1. Elige un líder entre los dos líderes de los cluster (elige al más viejo).
> 2. Se decide cuál de los dos clusters es el que debe mergearse (el más chico o por una función).
> 3. Por cada miembro del cluster a mergear:
>    a. Pausar su operación (no acepta escrituras ni lecturas).
>    b. Cierra la conexión al cluster que pertenece.
>    c. Se une a otro cluster.
>    d. Envía un request para "mergear" los valores de los mapas de los cuales es dueño, según la política indicada. Para otras colecciones (listas, colas, etc) no mergea, elige una de las dos y se queda con esa.
>    e. Reinicia su operación.

## Programación concurrente

### Threads

#### ¿Cómo funciona el modelo de programación secuencial?

Se corre cada proceso “completo”. Es el modelo natural de un procesador que va ejecutando las instrucciones del proceso en el orden que él mismo determina.

#### ¿Cuáles son los beneficios del intercalamiento de procesos? En unicore.

Cada proceso…

- Comienza antes
- Puede obtener resultados parciales en tiempos razonables
- Puede beneficiarse de tiempos cedidos por otros procesos
- La mayoría de los procesos puede terminar antes

#### VoF. Los beneficios del intercalamiento de procesos se dan tanto cuando hay varios procesos como cuando hay uno solo corriendo.

Falso.

Un sólo proceso no puede beneficiarse del intercalamiento por sí solo.

#### ¿Cuál es la diferencia entre “paralelo” y “concurrente”?

La concurrencia es sobre gestionar múltiples tareas para que parezcan simultáneas, mientras que el paralelismo es sobre ejecutar múltiples tareas al mismo tiempo aprovechando múltiples recursos de hardware.

#### VoF. Concurrente ⇒ Paralelo.

Falso.

#### VoF. Paralelo ⇒ Concurrente.

Verdadero.

#### ¿Es más eficiente usar Threads o Procesos? Justificar.

Es mas eficiente usar Threads para ejecutar tareas ya que tienen menos overhead.

#### VoF. Un `Callable<Void>` es equivalente a un `Runnable`.

Verdadero.
