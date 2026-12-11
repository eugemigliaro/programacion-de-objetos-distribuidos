# Hazelcast: configuración y `hz-store`

Resoluciones propias de los ejercicios 3 y 4 de la presentación de store distribuido. [HZ-T01] Origen: `POD-ITBA/Ejs/{hazelcast-config,hz-store-main}`, commit `8158637`.

## `ejercicio-3/hazelcast.xml`

Consigna: modificar el `hazelcast.xml` provisto para hacer *discovery* por TCP sólo en la máquina local y usar un grupo propio basado en el legajo. [HZ-T01, p. 52] [HZ-C01]

Diferencias con el archivo de la cátedra: el grupo pasa de `dev`/`dev-pass` al legajo, `<tcp-ip enabled="true">` y la interfaz `10.10.1.*` pasa a `127.0.0.1`. El jar `hazelcast-all-3.8.6.jar` que acompañaba al archivo no se copió: es idéntico a `HZ-C02`.

## `hz-store/`

Ejercicio 4: clonar el repositorio del ejercicio, ajustar la configuración del servidor y comprobar que el cluster se forma sin interferencia de otros. [HZ-T01, p. 56] [HZ-R01]

La resolución configura el servidor **por código** en `server/.../Server.java` (`GroupConfig` con el legajo, `TcpIpConfig` con `127.0.0.1` e `InterfacesConfig` con `127.0.0.1`). El `hazelcast.xml` del módulo server quedó igual al de la cátedra.
