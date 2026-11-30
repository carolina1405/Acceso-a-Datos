# Gasolinera SQL

## Descripción

Este proyecto es una aplicación de consola desarrollada en Java para la gestión de clientes, repostajes, personal, tarjetas de fidelización, productos de tienda, proveedores, campañas, ventas, devoluciones e incidencias en una estación de servicio. Implementa una arquitectura modular desacoplada mediante una interfaz `Almacenamiento` con persistencia en archivos **CSV** y **JSON**; el menú usa JSON y permite migrar datos desde CSV, optimizada mediante el uso de programación funcional (Java Streams) e interfaces funcionales (`Function<T, U>`).

La persistencia en bases de datos se prepara mediante JDBC para **MySQL** en la clase `AlmacenamientoSQL`. En esta fase, el menú de `GasolineraMain` sigue usando JSON (y permite migrar desde CSV); no selecciona `AlmacenamientoSQL`. Esta clase solo valida la configuración y la conexión: las operaciones JDBC de inserción, consulta, actualización y borrado se implementarán en la fase siguiente.

Cuenta con una clase traductora `MigraCSVToJson` que automatiza la migración de datos bajo una estricta regla transaccional de "Todo o Nada" en el primer arranque del sistema.

El modelo de dominio incorpora las clases `Gasolinera` y `Ficha`, unidas por una composición fuerte de uno a uno. Se crean de forma atómica mediante `Gasolinera.darDeAlta(...)`, de modo que no puede existir una estación sin su ficha ni una ficha independiente.

El modelo se amplía con `Empleado` y sus asignaciones de funciones por periodos, `TarjetaFidelizacion` en relación 1:1 opcional con el cliente, `Producto` con modalidades de envasado y granel, `Proveedor` con sus acuerdos de suministro, `CampaniaPromocional` con inscripciones de clientes, `VentaTienda` con líneas y cobros fraccionados, `Devolucion` para los reintegros de líneas pagadas e `Incidencia` con responsable opcional. Estas clases preparan la ampliación hacia MySQL/JDBC; las consultas y operaciones de persistencia se dejan para una fase posterior.

## Requisitos

- Java Development Kit (JDK) 21 o superior.
- Terminal o consola de comandos.
- MySQL 8 o superior, o MariaDB 10.4 o superior, para ejecutar los scripts SQL y usar `AlmacenamientoSQL`.
- Driver JDBC `mysql-connector-j` en el classpath cuando se utilice MySQL.

## Estructura del Formato JSON

Los archivos se guardan como arrays JSON válidos. Cada cliente o pago es un objeto; los valores opcionales se representan como `null`:

```json
[
  {"id": 1, "nombre": "Ana López", "telefono": "600123456", "email": null, "matricula": "1234ABC"},
  {"id": 2, "nombre": "Óscar López", "telefono": "654321098", "email": null, "matricula": "1234CBC"}
]
```

El lector también admite los archivos del formato anterior, que envolvía el array con llaves y no era JSON válido. Al volver a guardar los datos se genera el array válido. Los importes y litros se escriben como números con punto decimal (`Locale.US`); las fechas usan `dd/MM/yyyy`.

## Procedimiento de Migración

1. **Exploración Inicial:** En cada arranque, el programa escanea el directorio en busca de archivos `.json` existentes.
2. **Intercepción:** Si no se localiza ningún archivo JSON (primer arranque), se pregunta al usuario: `¿Hay ficheros .csv que migrar (S/N)?: `.
3. **Validación Atómica:** Si se responde `S`, se solicitan las rutas. Los datos se cargan y validan en la memoria RAM. Si una sola línea del CSV contiene datos corruptos, la migración se cancela con un mensaje de error y el destino permanece intacto (sin generar archivos vacíos ni parciales).
4. **Arranques Posteriores:** Si la migración se completa o ya existían datos, el programa se auto-configura localizando la carpeta de trabajo dinámicamente y carga el menú directo sin volver a preguntar.

## Compilación

Desde la carpeta `RA2 - GasolineraSQL`, ejecutar:

```powershell
javac -encoding UTF-8 -d bin (Get-ChildItem 'Gasolinera\src\*.java').FullName
```

Esto generará los archivos `.class` en el directorio `bin`. En IntelliJ IDEA basta con abrir el proyecto, seleccionar el JDK 21 y compilar el módulo `Gasolinera`.

## Ejecución

Una vez compilado, se puede ejecutar la demostración de productos y después el menú. Ambos comandos son independientes y no necesitan MySQL:

```bash
java -Dfile.encoding=UTF-8 -cp bin DemoProductos
java -Dfile.encoding=UTF-8 -cp bin GasolineraMain
```

`DemoProductos` muestra las validaciones de productos envasados y a granel, y que una línea conserva el precio aplicado. `GasolineraMain` inicia el menú, que en esta fase utiliza JSON y puede migrar datos CSV a JSON. Añadir el driver JDBC al classpath no cambia el almacenamiento seleccionado por el menú.

`GasolineraMain` no activa ni prueba el almacenamiento SQL. Para desarrollar o probar `AlmacenamientoSQL` se necesita el driver JDBC en el classpath y las variables de entorno indicadas en «Dependencias»; la clase no es un punto de entrada ejecutable y sus operaciones CRUD todavía no están implementadas.

## Guía de Operaciones del Menú

* **1. Dar de alta un cliente:** Añade un usuario y guarda los cambios en el disco inmediatamente después de la operación.
* **2. Listar clientes:** Muestra los registros alineados geométricamente por columnas mediante `printf`.
* **3. Buscar clientes:** Filtro funcional avanzado por nombre, teléfono o matrícula (Ignora mayúsculas/minúsculas).
* **4. Procesar un pago de repostaje:** Vincula un ticket de combustible a un cliente existente validado mediante Streams.
* **5. Consultar pagos:** Muestra el historial completo de repostajes formateado con sus unidades de medida (`€` y `L`).
* **0. Salir:** Finaliza la ejecución del programa de forma segura.

## Dependencias

Las alternativas CSV y JSON no requieren librerías externas: usan únicamente la biblioteca estándar de Java.

Para utilizar `AlmacenamientoSQL` se necesita además el driver JDBC oficial
`mysql-connector-j` disponible en el classpath de la aplicación.

Las credenciales se configuran mediante variables de entorno y no se incluyen
en el código fuente ni en los scripts SQL:

- `GASOLINERA_MYSQL_URL`
- `GASOLINERA_MYSQL_USER`
- `GASOLINERA_MYSQL_PASSWORD`

Ejemplo de URL:

```text
jdbc:mysql://localhost:3306/gasolinera?useSSL=false&serverTimezone=Europe/Madrid
```

Los scripts SQL para MySQL/MariaDB están en `sql/` y deben ejecutarse en el siguiente orden:

1. `01_esquema.sql`
2. `02_triggers.sql`
3. `03_datos.sql`
4. `04_comprobaciones.sql`

Las instrucciones detalladas están en `sql/README_SQL.md`.

Dependencias nativas del sistema: 

- java.base / java.nio.file: Encargado de la gestión moderna de rutas, directorios y escritura atómica en el disco duro (Path, Files)
- java.util.stream: Utilizado para el procesamiento funcional de los datos en las lecturas, búsquedas y escrituras lineales (Stream, Collectors)
- java.util.function: Responsable del acoplamiento y optimización de tus conversores mediante funciones encadenables (Function<T, U>)
- java.time: Utilizado para el manejo estructurado y formateo de los campos temporales (LocalDate, DateTimeFormatter)
- java.math: Utilizado para representar con exactitud precios, cantidades e importes (BigDecimal, RoundingMode)

## Detalles de la aplicación

### Interfaz Almacenamiento

Interfaz encargada de definir los métodos de escritura/lectura para cada objeto dependiendo del formato del archivo. La implementan las clases AlmacenamientoCSV, AlmacenamientoJSON y AlmacenamientoSQL.

### AlmacenamientoCSV

Clase encargada de gestionar la lectura/escritura de clientes y pagos en archivos CSV. Implementa la interfaz Almacenamiento. En caso de no existir archivos CSV con los nombres y el directorio pasados como parámetros de su constructor los crea automáticamente. 

En ella se realizan las conversiones de objetos a formato CSV mediante instancias de las clases convertidoras.

###  AlmacenamientoJSON

Es la equivalente de AlmacenamientoCSV pero para formato JSON.

### AlmacenamientoSQL

Clase que prepara la persistencia MySQL mediante JDBC. En la Fase 1 lee la URL, el usuario y la contraseña de las variables de entorno `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`, valida la configuración y comprueba que la conexión puede abrirse mediante try-with-resources. Los métodos heredados de `Almacenamiento` lanzan `UnsupportedOperationException` porque el CRUD JDBC corresponde a la fase siguiente. No abre conexiones desde las clases del dominio.

### DemoProductos

Clase ejecutable que muestra la validación de cantidades y el cálculo de importes con un producto envasado y otro a granel. Comprueba que se rechazan las cantidades incompatibles con cada modalidad y que un cambio posterior del precio de catálogo no altera el precio ya aplicado en una línea de venta. No lee ni escribe en MySQL.

### Interfaz CSVConverter

Interfaz funcional que define los métodos para convertir a CSV o reconvertir a un objeto. Mediante la implementación de Function<T, U> los métodos podrán concatenarse en streams.

### Interfaz JSONConverter

Equivalente de CSVConverter para formato JSON.

### ClienteConverter

Clase encargada de implementar los métodos de la interfaz CSVConverter. Los métodos están pensados para convertir de CSV a objeto de la clase Cliente y viceversa de forma manual, sin dependencias externas.

### PagoConverter

Equivalente de la clase ClienteConverter para los pagos. Implemena la interfaz JSONConverter.

### Combustible

Enumeración para definir los tipos de combustibles disponibles en la gasolinera. En caso de ofrecerse nuevos combustibles, solo hay que añadirlos aquí. Esto evita que se introduzcan valores erróneos.

### Cliente

Clase que define los objetos de tipo Cliente. Los clientes poseen un código de negocio, nombre, teléfono, correo, matrícula y, opcionalmente, una `TarjetaFidelizacion`. También conservan sus inscripciones en campañas, registradas en ambos extremos por `CampaniaPromocional.inscribirCliente(...)`. El teléfono y el correo son opcionales, pero debe facilitarse al menos uno; la matrícula se conserva por compatibilidad con los repostajes y también puede faltar. Se mantiene el constructor antiguo, sin correo, para no romper la lectura de CSV y JSON.

Implementa la interfaz Comparable con un criterio de ordenación natural basado en el nombre (ascendente, ignorando mayúsculas), y luego en el código (ascendente). También implementa los métodos equals y hashCode usando el código, y cuenta con getters/setters para sus atributos. La tarjeta se asigna desde `Cliente.asignarTarjeta(...)`, que delega la validación en la tarjeta para conservar la relación 1:1 en ambos sentidos.

### PagoRepostaje

Clase que define los objetos de tipo PagoRepostaje. Los pagos poseen un id, idCliente, fecha, importe, litros y combustible como atributos. Además implementa la interfaz Comparable, la cual establece un criterio de ordenación natural basado en la fecha (descendente), y luego en el id (descendente). 

Además, también implementa los métodos equals y hashCode para establecer los criterios que determinan la diferencia entre 2 pagos.

La clase cuenta con getters/setters para todos los atributos. Además, hereda de `Pago`, la clase base común de los cobros de la aplicación, que conserva el importe histórico sin imponer fecha/hora ni medio de pago en estos registros antiguos.

### Menu

Clase encargada de mostrar el menú y solicitar al usuario que elija una de las opciones que ofrece. Antes de mostrarlo, se lleva a cabo una exploración en el directorio actual para comprobar que no existan archivos .json ya creados. Si no los encuentra (lo normal si se trata del primer arranque) se le pregunta al usuario si desea migrar los datos existentes en archivos CSV a JSON. Si el usuario responde "S" se piden el directorio de origen y de destino y se inicia la migración. 

En caso de que el usuario responda "N" o la migración falle (se informará al usuario del error antes de pasar a mostrar el menú y no actuará como si no hubiese fallado), simplemente pasará directamente a mostrar el menú, no sin antes crear un nuevo directorio con archivos .json con nombres pasados por defecto. Para que en arranques posteriores se pueda acceder a las rutas de archivos .json ya existentes, se vuelve a realizar una exploración para buscar esos archivos. En caso de que no existan o no cumplan con los requisitos hay nombres por defectos ya creados (como he mencionado antes) para el directorio y los archivos y poder continuar con la ejecución. 

En cualquier caso se creará un objeto de tipo Almacenamiento para abstraer los métodos implementados por cada tipo de almacenamiento.

En el menú se abre y cierra el Scanner que se utilizará a lo largo del programa.

### OperacionesMenu

Clase encargada de implementar la lógica detrás de cada opción del menú. Esta clase utiliza métodos estáticos ya que no hay necesidad de crear una instancia de esta clase pues solo contiene métodos. También alberga métodos privados para controlar los datos introducidos en cada caso, evitando que el usuario rompa el programa.

### MigraCSVToJson

Clase encargada de ofrecer un único método estático encargado de realizar la migración oficialmente de formato CSV a JSON. Está diseñada para no modificar en lo absoluto los datos existentes en los archivos .csv y en caso de fallar en algún momento la migración se detendrá inmediatamente mostrando la causa del error. 

Suponiendo que se complete con éxito se informará al usuario de los clientes y pagos migrados, y en todo momento se le informará del estado del proceso.

### GasolineraMain

Es el main de la app. Su única tarea es llamar al menú.

### Gasolinera

Representa una estación de servicio del nuevo modelo de dominio. Sus atributos son el código interno (único en la empresa), nombre comercial, dirección, teléfono y fecha de apertura (`LocalDate`). También conserva las incidencias registradas en la estación, identificadas por su referencia y accesibles con una vista de solo lectura. Implementa `Comparable<Gasolinera>` con ordenación ascendente por código interno y sobrescribe `equals`/`hashCode` usando también ese código, de manera que dos objetos con el mismo código se tratan como duplicados.

Junto con `Ficha` forma una composición fuerte de uno a uno obligatoria. El constructor es privado y la única forma de obtener una estación es la fábrica `Gasolinera.darDeAlta(...)`, que recibe los datos de la estación, los de su ficha y los de un primer surtidor. Esa fábrica ejecuta los pasos intermedios antes de devolver el objeto: crea la estación, registra el surtidor inicial, crea la ficha ya enlazada a ella y se la asigna. Como los constructores de la estación y de la ficha son privados, no puede escapar una estación sin ficha ni una ficha sin estación: o se construye el conjunto completo o no se publica nada. No hay setter para la ficha; solo se accede a ella con `getFicha()`.

### Ficha

Representa la ficha propia de configuración de facturación de una estación: código de configuración único (el que usa soporte para revisar incidencias de emisión), serie de tickets, siguiente número que debe utilizarse y texto que aparece al pie de los justificantes. No debe confundirse con los datos fiscales de la empresa, que pueden ser comunes a varias estaciones.

También implementa `Comparable<Ficha>` y `equals`/`hashCode` basados únicamente en el código de configuración, con orden ascendente. Su constructor es privado y solo se crea mediante `Ficha.crearPara(Gasolinera, ...)`, invocada desde `Gasolinera.darDeAlta(...)`. La ficha guarda un dueño `final` accesible con `getEstacion()` y sin setter, por lo que no puede compartirse ni trasladarse a otra estación. Si se intenta crear una segunda ficha para una estación que ya tiene una, o con una estación nula, `crearPara` escribe el motivo en `System.err` y relanza la excepción (`IllegalStateException` o `NullPointerException`) para que el alta no quede confirmada a medias.

### Surtidor y EstadoServicio

`Surtidor` representa un equipo de dispensación con código de equipo único en toda la empresa, número visible dentro de su estación, tipo de combustible y estado de servicio. Se construye siempre enlazado a una estación mediante `Surtidor.crearPara(...)`, por lo que no se registran equipos sin destino. Una estación no puede quedarse sin ningún surtidor: `retirarSurtidor(...)` rechaza la baja del último y MySQL también impide borrar o trasladar su último surtidor. `EstadoServicio` es la enumeración con los estados posibles (`OPERATIVO`, `AVERIADO`, `EN_MANTENIMIENTO`); un equipo averiado sigue perteneciendo a su estación.

### TarjetaFidelizacion

Representa una tarjeta de fidelización identificada por un número único. Puede registrarse sin titular, con solo número y fecha de emisión, y asignarse después a un único cliente mediante `asignarA(...)`, que comprueba que ni la tarjeta ni el cliente tengan ya otra relación y que la fecha de asignación no sea anterior a la emisión. Cuando se entrega conserva la fecha de asignación. Implementa `equals`/`hashCode` por número.

### Empleado, TipoFuncion y AsignacionFuncion

`Empleado` representa al personal con número interno, documento de identidad, nombre, datos de contacto, fecha de incorporación, estación de adscripción, supervisor opcional y las incidencias de las que es responsable actualmente. El número interno y el documento identifican a la misma persona aunque cambie de estación o de responsabilidades; el orden natural y la igualdad usan el número interno. `cambiarEstacion(...)` modifica solo la adscripción actual, pero exige desasignar antes las incidencias que tenga a cargo; `cambiarSupervisor(...)` impide tanto la autosupervisión como los ciclos.

`TipoFuncion` enumera las funciones (`CAJERO`, `EXPENDEDOR`, `RESPONSABLE_TIENDA`, `JEFE_ESTACION`) y `AsignacionFuncion` es la clase abstracta que centraliza el periodo común: empleado, fecha de inicio y fecha de fin, que solo puede establecerse una vez desde `Empleado.finalizarFuncion(...)`. Cuatro subclases añaden las condiciones propias: `AsignacionCajero` (límite de devoluciones), `AsignacionExpendedor` (número y caducidad de la acreditación), `AsignacionResponsableTienda` (presupuesto de compras) y `AsignacionJefeEstacion` (nivel de autorización). `Empleado.asignarFuncion(...)` rechaza periodos solapados de una misma función, permite ejercer funciones distintas a la vez y conserva el historial al finalizar una asignación.

### Producto, ModalidadProducto y EstadoComercializacion

`Producto` es la clase abstracta del catálogo: referencia comercial única, descripción, precio de venta vigente mayor que cero y estado de comercialización. `EstadoComercializacion` (`ACTIVO`, `RETIRADO`) permite conservar los productos retirados para que sigan siendo identificables en operaciones antiguas. La clase define el redondeo monetario común (2 decimales, `HALF_UP`), el cálculo del importe y los métodos de validación de cantidad que desarrollan las subclases.

`ModalidadProducto` (`ENVASADO`, `GRANEL`) representa la forma de venta, que permanece fija durante toda la comercialización. `ProductoEnvasado` guarda el formato del envase y admite solo unidades enteras positivas; `ProductoGranel` guarda la precisión de pesada y admite kilogramos decimales dentro de esa precisión. De este modo, la preparación de una línea de ticket no necesita repetir las decisiones propias de cada modalidad.

### Proveedor y AcuerdoSuministro

`Proveedor` registra código interno, identificación fiscal, razón social y al menos un medio de contacto. Solo puede existir en el catálogo si ya suministra algún producto: su constructor es privado y la fábrica `crearConPrimerAcuerdo(...)` confirma proveedor y acuerdo de forma conjunta para evitar altas incompletas.

`AcuerdoSuministro` conserva la referencia que utiliza el proveedor, el precio de compra acordado y el plazo habitual de entrega, y mantiene la relación en ambos extremos (proveedor y producto). No se admiten acuerdos duplicados para la misma pareja ni eliminar o trasladar el último acuerdo si deja aislado al proveedor o al producto.

### CampaniaPromocional e InscripcionCampania

`CampaniaPromocional` representa una campaña con código único, nombre, descripción y fechas de inicio y fin; la fecha de fin no puede ser anterior a la de inicio. Puede registrarse sin inscritos. `inscribirCliente(...)` añade una sola inscripción por cliente, guarda la fecha en que se produjo y actualiza también el historial del cliente; para participar no se exige tener tarjeta. `InscripcionCampania` es la relación entre una campaña y un cliente registrado con su fecha de inscripción.

### VentaTienda, LineaVentaTienda, CobroTienda y Pago

`VentaTienda` registra una venta de tienda con referencia de ticket única, estación, empleado adscrito a esa estación, cliente opcional (las compras anónimas también son válidas), fecha y hora y al menos una línea. `LineaVentaTienda` valida la cantidad según la modalidad del producto y guarda el precio unitario realmente aplicado y su importe, de modo que un cambio posterior en el catálogo no altera tickets anteriores. El número de orden de las líneas no se repite dentro del ticket.

Los cobros se representan con `CobroTienda`, que hereda de `Pago` e indica importe, fecha y hora y medio de pago (`MedioPago`: `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `OTRO`). Pueden ser parciales y su suma nunca supera el importe total de la venta. `EstadoCobroVenta` (`PENDIENTE`, `PARCIAL`, `PAGADA`) se calcula a partir de lo efectivamente cobrado. `Pago` es la clase base común que permite integrar estos cobros con los repostajes históricos sin reinterpretar sus datos antiguos.

### Devolucion

`Devolucion` registra el reintegro de una línea concreta de una venta ya pagada: cantidad, motivo, fecha y hora, empleado adscrito a la estación e importe devuelto. Se crea desde `LineaVentaTienda.registrarDevolucion(...)`, que calcula el importe con el precio unitario aplicado en la venta original y acumula las devoluciones sucesivas sin superar la cantidad comprada ni el importe de la línea. No modifica la línea original ni los cobros de la venta e indica si la mercancía devuelta es apta para volver a venderse.

### Incidencia y EstadoIncidencia

`Incidencia` se abre en una estación con referencia única, descripción y fecha y hora de apertura; comienza en estado `ABIERTA` y sin responsable. `EstadoIncidencia` define también `EN_CURSO` y `RESUELTA`, y `cambiarEstado(...)` permite avanzar entre ellos. `asignarResponsable(...)` exige que el empleado pertenezca a la estación y mantiene la relación en ambos extremos; `desasignarResponsable()` deja la incidencia sin responsable. Este papel es independiente de la supervisión y de las funciones del empleado.

## Documentación de la Fase 1 MySQL

- `docs/MODELO_RELACIONAL.md`: modelo relacional y diccionario de datos.
- `docs/JUSTIFICACION_JAVA_MYSQL.md`: correspondencia entre el modelo Java y el relacional.
- `docs/REGLAS_NEGOCIO.md`: reglas garantizadas y pendientes, con evidencias.
- `docs/OPERACIONES_JDBC_FUTURAS.md`: tres operaciones JDBC previstas para la fase siguiente.
- `AUDITORIA_IA.odt`: registro de intervenciones de la IA durante la práctica.

Autora: Carolina Barrameda Domínguez














