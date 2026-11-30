# Preparación de MySQL o MariaDB

Los scripts son compatibles con MySQL 8 o superior y MariaDB 10.4 o superior. Deben ejecutarse sobre una base de datos de prácticas en este orden:

1. `01_esquema.sql`: crea la base de datos, tablas, claves, restricciones y triggers; configura el borrado de clientes con tarjeta como restringido para preservar la coherencia de la asignación.
2. `02_triggers.sql`: crea el trigger obligatorio del historial de cambios de precio.
3. `03_datos.sql`: carga datos coherentes de ejemplo dentro de una transacción.
4. `04_comprobaciones.sql`: consulta el modelo y muestra comprobaciones normales, el trigger de precios, el rollback y casos deliberadamente fallidos que están comentados. Las modificaciones de precio y descripción de la sección 8 se revierten al terminar esa sección.

Ejemplo de ejecución:

```bash
mysql --default-character-set=utf8mb4 -u usuario -p < sql/01_esquema.sql
mysql --default-character-set=utf8mb4 -u usuario -p < sql/02_triggers.sql
mysql --default-character-set=utf8mb4 -u usuario -p < sql/03_datos.sql
mysql --default-character-set=utf8mb4 -u usuario -p < sql/04_comprobaciones.sql
```

Los errores deliberados del final de `04_comprobaciones.sql` están comentados para que la preparación inicial no se interrumpa. Para comprobarlos, descomentar un bloque cada vez y ejecutarlo por separado: cada uno debe fallar con el mensaje indicado. Los bloques que prueban el traslado del último surtidor o acuerdo abren una transacción de prueba; ejecuta `ROLLBACK` después del error esperado si el cliente SQL no continúa automáticamente con esa última instrucción.

La sección 8 de `04_comprobaciones.sql` abre una transacción y la revierte después de consultar sus resultados; las secciones 10 y 11 también revierten sus cambios. Si la ejecución se interrumpe antes del `ROLLBACK`, revierte manualmente la transacción. Una versión anterior del script no revertía las modificaciones de la sección 8, por lo que la base usada entonces puede conservar el precio o la descripción de prueba; la versión actual toma el estado existente como punto de partida y no lo restaura a un valor supuesto.

Los `CREATE TABLE IF NOT EXISTS` no reemplazan tablas que ya existan. El esquema y los triggers se pueden volver a ejecutar tras una ejecución parcial; `01_esquema.sql` también amplía a seis decimales las cantidades de líneas y devoluciones en instalaciones anteriores y migra la FK de tarjetas a `ON DELETE RESTRICT` si la definición anterior todavía permitía `SET NULL`. La migración elimina y crea la FK en sentencias separadas para evitar el error de MariaDB al sustituirla dentro de un único `ALTER TABLE`. La migración se ejecutó correctamente en Workbench el 30/11/2026, después de recrear la base. La prueba de borrado de un cliente con tarjeta asignada sigue pendiente: debe rechazarse por la FK. Los datos de ejemplo no deben cargarse más de una vez; en la última preparación se recreó la base, se cargaron correctamente y se confirmó la transacción con `COMMIT`. No borre una base que contenga información que quiera conservar; para empezar desde cero, utilice una base de pruebas nueva.

Si una ejecución de `01_esquema.sql` se interrumpió al crear una tabla, vuelva a ejecutar el script completo después de guardar los cambios. Las tablas creadas correctamente se conservarán y las que falten se crearán. Si una tabla existente tiene una estructura distinta, no se corregirá automáticamente: compare su definición con `01_esquema.sql` y use una base de pruebas limpia antes de cargar los datos.

Las credenciales no deben escribirse en los scripts ni en Java. Para `AlmacenamientoSQL` configure:

- `GASOLINERA_MYSQL_URL`: URL JDBC, por ejemplo `jdbc:mysql://localhost:3306/gasolinera?useSSL=false&serverTimezone=Europe/Madrid`
- `GASOLINERA_MYSQL_USER`: usuario MySQL/MariaDB.
- `GASOLINERA_MYSQL_PASSWORD`: contraseña MySQL/MariaDB.

La comprobación del modelo y de las reglas se documenta en `docs/REGLAS_NEGOCIO.md`. El registro de intervenciones de la IA es `AUDITORIA_IA.odt`.
