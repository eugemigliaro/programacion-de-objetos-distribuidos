# MapReduce: word count y alquiler de bicicletas

Resoluciones propias sobre los templates `word-count` y `bike-rentals`. [HZ-T02] [HZ-T03] [HZ-R02] [HZ-R03] Origen: `POD-ITBA/Ejs/{word-count-starter,bike-rentals-starter}`, commit `8158637`. En ambos, el grupo de Hazelcast usa el legajo, como pide la consigna.

## `word-count/`

| Ejercicio | Consigna | Resolución en `api/.../hz/mr/` |
|---|---|---|
| MR I, 1 | `TokenizerMapper` y `WordCountReducerFactory`. [HZ-T02, p. 22] | `TokenizerMapper.java`, `WordCountReducerFactory.java` |
| MR I, 2 | La palabra más larga por letra; en empate, la menor alfabéticamente; sólo `[a-z]+`. [HZ-T02, p. 23] | `LongestWordMapper.java`, `LongestWordReducerFactory.java` |
| MR II, 1 | `KeyPredicate` de 100 líneas, combiner y collator que ordena. [HZ-T03, p. 19] | `First100LinesKeyPredicate.java`, `WordCountCombinerFactory.java`, `WordCountCollator.java` |

## `bike-rentals/`

| Ejercicio | Consigna | Resolución |
|---|---|---|
| MR II, 2 | Correr el cliente y explicar la salida. [HZ-T03, p. 22] | `BikeRentalRow` implementa `DataSerializable` (ver [HZ-T03, p. 23]). |
| MR II, 3 | Viajes entre estaciones hechos por miembros, ordenados por total descendente y luego por estación de inicio. [HZ-T03, p. 25] | `api/.../mr/`: `RentalsBetweenStationsMapper`, `RentalsBetweenStationsReducerFactory`, `RentalsBetweenStationsCollator` y la clave `StationPair`. |

## Datos de entrada no versionados

`run-client.sh` espera el archivo de datos en el directorio del cliente desempaquetado. Los templates los traen en `client/src/main/assembly/overlay/`, pero no se copiaron por tamaño. Se obtienen de los repositorios de la cátedra o del repositorio personal:

| Archivo | Tamaño | SHA-256 |
|---|---|---|
| `word-count/client/src/main/assembly/overlay/mobydick.txt` | 1 205 404 bytes | `3e76d7db4ed86d12c8d0b9decf1bb3ce3783aa97ed1156114ad7ce1863fccff1` |
| `bike-rentals/client/src/main/assembly/overlay/bikeRentals.csv` | 9 597 380 bytes | `9019084c72111a7512aa689face21c53618e9a9337fe621dcae14ec62496df2a` |
