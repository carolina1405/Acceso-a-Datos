# Contexto de la aplicación — Gasolinera

## Qué es

Aplicación de consola en Java 21 para gestionar clientes, repostajes, personal, tarjetas de fidelización, tienda, campañas, ventas, devoluciones e incidencias de una estación de servicio. Trabaja con persistencia JSON en el menú, conserva la lectura y escritura CSV para la migración y tiene preparada la conexión MySQL mediante JDBC para incorporar el CRUD en la fase siguiente. El modelo incorpora el personal, su adscripción a estaciones y el historial de funciones por periodos.

## Dominio actual

- **`Cliente`**: código, nombre, teléfono, correo y matrícula; al menos un medio de contacto, matrícula opcional, tarjeta opcional e inscripciones en campañas. Constructor anterior conservado para CSV/JSON. Orden natural por nombre y después por código; `equals`/`hashCode` propios.
- **`TarjetaFidelizacion`**: número único, fecha de emisión y, si se entrega, cliente y fecha de asignación; se registra sin titular y solo puede asignarse a un cliente sin tarjeta, manteniendo la relación 1:1 en ambos sentidos. Igualdad por número.
- **`PagoRepostaje`**: id, idCliente, fecha, importe, litros y combustible (`Combustible`); hereda de `Pago`, base común que conserva el importe de los registros antiguos sin fecha/hora ni medio de pago. Orden por fecha descendente y luego id.
- **`Producto` / `ModalidadProducto` / `EstadoComercializacion`**: catálogo con referencia única, descripción, precio vigente mayor que cero y estado (`ACTIVO`, `RETIRADO`); orden e igualdad por referencia. Redondeo monetario común (2 decimales, `HALF_UP`) y cálculo de importe que valida la cantidad según la modalidad: `ProductoEnvasado` exige unidades enteras positivas y guarda el formato del envase, mientras `ProductoGranel` admite kilogramos decimales dentro de la precisión de pesada.
- **`Proveedor` / `AcuerdoSuministro`**: proveedor con código interno, identificación fiscal, razón social y al menos un medio de contacto; constructor privado y alta conjunta mediante `crearConPrimerAcuerdo(...)`. Los acuerdos guardan referencia del proveedor, precio de compra y plazo de entrega, se registran en ambos extremos y no pueden duplicarse ni eliminarse si dejan aislado al proveedor o al producto.
- **`CampaniaPromocional` / `InscripcionCampania`**: campaña con código único, nombre, descripción y fechas de inicio y fin (fin no anterior al inicio); puede existir sin inscritos. `inscribirCliente(...)` guarda la fecha de inscripción una sola vez por cliente y mantiene la relación en ambos extremos, sin exigir tarjeta. Igualdad por código.
- **`Pago` / `VentaTienda` / `LineaVentaTienda` / `CobroTienda` / `MedioPago` / `EstadoCobroVenta`**: `VentaTienda` exige referencia de ticket única, estación, empleado adscrito, cliente opcional, fecha/hora y al menos una línea; `LineaVentaTienda` conserva el precio unitario realmente aplicado y su importe sin recalcularlo, y registra sus devoluciones. Los cobros (`CobroTienda`, con `MedioPago` y fecha/hora) pueden ser parciales y `EstadoCobroVenta` (`PENDIENTE`, `PARCIAL`, `PAGADA`) se actualiza por la suma, sin superar el total. `Pago` es la base común de repostajes antiguos y cobros nuevos.
- **`Devolucion`**: reintegro parcial o total de una línea de una venta pagada, con motivo, fecha/hora, empleado adscrito a la estación e importe entre cero y el de la línea. Se registra desde la línea, calculado con el precio original y de forma sucesiva sin superar la cantidad comprada ni el importe; conserva si la mercancía es apta para reventa.
- **`Incidencia` / `EstadoIncidencia`**: referencia única, descripción, fecha/hora de apertura y estación; se abre sin responsable con estado `ABIERTA`, `EN_CURSO` o `RESUELTA`. El responsable debe pertenecer a la estación, se mantiene en ambos extremos y puede reasignarse o retirarse sin afectar a funciones ni a la supervisión. Igualdad por referencia.
- **`Gasolinera` / `Ficha`**: composición fuerte 1:1. Se crean de forma atómica con `Gasolinera.darDeAlta(...)`; constructores privados, sin setter de ficha y dueño `final` en la ficha. No puede existir estación sin ficha ni ficha independiente. Cada estación conserva además sus incidencias por referencia, accesibles mediante vista de solo lectura.
- **`Surtidor` / `EstadoServicio`**: surtidor con estación asignada, código de equipo único, número visible, combustible y estado (`OPERATIVO`, `AVERIADO`, `EN_MANTENIMIENTO`).
- **`Empleado` / `TipoFuncion` / `AsignacionFuncion`**: empleado con número interno, documento, nombre, contacto, fecha de incorporación, estación asignada, supervisor opcional sin ciclos e incidencias de las que es responsable; no puede cambiar de estación sin desasignarlas antes. Orden natural e igualdad por número interno. Las funciones (`CAJERO`, `EXPENDEDOR`, `RESPONSABLE_TIENDA`, `JEFE_ESTACION`) se guardan como periodos con condiciones propias (límite de devoluciones, acreditación y caducidad, presupuesto de compras o nivel de autorización), sin solapes de una misma función pero compatibles entre distintas, y al finalizarse conservan el historial.

## Operaciones y comportamiento

Menú de consola: alta de cliente (guarda en disco de inmediato), listado alineado con `printf`, búsqueda funcional por nombre/teléfono/matrícula sin distinción de mayúsculas, pago de repostaje vinculado a un cliente validado con Streams, consulta de pagos con unidades `€` y `L`, y salida.

`MigraCSVToJson` realiza la migración en el primer arranque con regla "todo o nada": valida los CSV en memoria y, si alguna línea está corrupta, no escribe nada. Los CSV originales no se modifican. En arranques posteriores se localiza la carpeta de trabajo dinámicamente y se carga el menú sin volver a preguntar.

El JSON se genera de forma artesanal: importes y litros con `Locale.US` (punto decimal, sin comillas) y fechas en `dd/MM/yyyy`.

## Arquitectura de persistencia

La interfaz `Almacenamiento` abstrae lectura y escritura. La implementan `AlmacenamientoCSV` y `AlmacenamientoJSON`, que conservan las alternativas CSV y JSON; el menú usa JSON y ofrece migración desde CSV. También la implementa `AlmacenamientoSQL`, que en la Fase 1 solo valida la configuración de MySQL (variables de entorno `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`) y comprueba la conexión JDBC; sus métodos de lectura y escritura lanzan `UnsupportedOperationException` hasta la fase siguiente. Los conversores `CSVConverter`, `JSONConverter`, `ClienteConverter` y `PagoConverter` son manuales y usan `Function<T, U>` para encadenarse en streams.

## Fase 1 de MySQL

La Fase 1 incluye el modelo relacional, los scripts SQL, los datos de ejemplo, las comprobaciones, el modelo Java ampliado y la preparación de la conexión JDBC. La ejecución de consultas y las operaciones de persistencia desde Java quedan para la fase siguiente.

- **Estaciones y surtidores**: cada estación con una única ficha de facturación y al menos un surtidor; alta conjunta atómica, sin estaciones sin ficha ni retirada del último surtidor.
- **Personal**: empleados adscritos a una estación, con funciones por periodos (cajero, expendedor, responsable de tienda, jefe) que pueden simultanearse pero no solaparse para una misma función, y un supervisor como máximo, sin ciclos. Implementado en el modelo Java (`Empleado`, `TipoFuncion`, `AsignacionFuncion` y sus cuatro subclases).
- **Clientes y tarjetas**: tarjetas de fidelización con número único, que pueden estar sin asignar; relación 1:1 opcional con el cliente. Implementado en Java (`Cliente` y `TarjetaFidelizacion`).
- **Tienda**: productos envasados (unidades enteras) y a granel (kilogramos con precisión de pesada), con validación de cantidad y cálculo de importe según modalidad y precio vigente informado. Implementado en Java (`Producto` y sus dos subclases) y demostrado en `DemoProductos`.
- **Proveedores y campañas**: acuerdos de suministro por producto y campañas con inscripción de clientes. Implementado en Java (`Proveedor`, `AcuerdoSuministro`, `CampaniaPromocional`, `InscripcionCampania`).
- **Ventas y pagos**: tickets con líneas que conservan el precio realmente cobrado, cliente opcional y cobro fraccionado en varios pagos. Implementado en Java (`VentaTienda`, `LineaVentaTienda`, `CobroTienda` y la base `Pago`).
- **Devoluciones**: parciales y sucesivas por línea pagada, calculadas al precio original, sin superar cantidad ni importe, y con indicación de aptitud para reventa. Implementado en Java (`Devolucion` y su registro en `LineaVentaTienda`).
- **Incidencias**: registradas por estación con responsable actual opcional. Implementado en Java (`Incidencia`, `EstadoIncidencia` y su registro en `Gasolinera` y `Empleado`).
- **Histórico de precios**: trigger en MySQL que registra el producto, precio anterior, nuevo y fecha/hora cuando cambia realmente el precio; no registra creación, mismo precio ni cambios de descripción, y se revierte con la transacción.

## Estructura de carpetas de interés

```text
RA2 - GasolineraSQL/
├── README.md                              Descripción, compilación, configuración y uso
├── Caso_practico_Gasolinera_MySQL_Fase_1.md  Requisitos de la ampliación
├── CONTEXT.md                             Este resumen
├── AGENTS.md                              Normas de trabajo para los agentes
├── STYLE.md                               Pautas de estilo del código
├── AUDITORIA_IA.odt                       Registro de intervenciones de la IA
├── docs/
│   ├── MODELO_RELACIONAL.md               Modelo y diccionario de datos
│   ├── JUSTIFICACION_JAVA_MYSQL.md        Correspondencia Java ↔ MySQL
│   ├── REGLAS_NEGOCIO.md                  Reglas garantizadas y pendientes
│   └── OPERACIONES_JDBC_FUTURAS.md        Tres operaciones previstas
├── sql/
│   ├── 01_esquema.sql                     Base de datos, tablas y restricciones
│   ├── 02_triggers.sql                    Trigger de historial de precios
│   ├── 03_datos.sql                       Datos de ejemplo
│   ├── 04_comprobaciones.sql              Comprobaciones y errores deliberados
│   └── README_SQL.md                      Orden de ejecución de los scripts
└── Gasolinera/
    ├── Gasolinera.iml                     Configuración del módulo de IntelliJ
    ├── src/
    │   ├── GasolineraMain.java            Punto de entrada
    │   ├── Menu.java                      Menú, detección de JSON y arranque de migración
    │   ├── OperacionesMenu.java           Lógica de las opciones y validaciones
    │   ├── MigraCSVToJson.java            Migración CSV → JSON atómica
    │   ├── Almacenamiento.java            Contrato de persistencia
    │   ├── AlmacenamientoCSV.java         Implementación CSV
    │   ├── AlmacenamientoJSON.java        Implementación JSON
    │   ├── AlmacenamientoSQL.java         Preparación de la conexión MySQL/JDBC
    │   ├── DemoProductos.java             Demostración de las dos modalidades
    │   ├── CSVConverter.java              Contrato de conversión CSV
    │   ├── JSONConverter.java             Contrato de conversión JSON
    │   ├── ClienteConverter.java          Conversión de clientes
    │   ├── PagoConverter.java             Conversión de pagos
    │   ├── Cliente.java                   Modelo de cliente con contacto y tarjeta opcional
    │   ├── TarjetaFidelizacion.java       Tarjeta 1:1 con cliente, emisión y fecha de asignación
    │   ├── Producto.java                  Catálogo con precio, estado y cálculo de importe
    │   ├── ProductoEnvasado.java          Unidades enteras y formato de envase
    │   ├── ProductoGranel.java            Kilogramos con precisión de pesada
    │   ├── ModalidadProducto.java         Modalidades ENVASADO y GRANEL
    │   ├── EstadoComercializacion.java    Estados ACTIVO y RETIRADO
    │   ├── Proveedor.java                 Proveedor con alta conjunta del primer acuerdo
    │   ├── AcuerdoSuministro.java         Referencia, precio de compra y plazo de entrega
    │   ├── CampaniaPromocional.java       Campaña con fechas e inscritos
    │   ├── InscripcionCampania.java       Inscripción con fecha, en ambos extremos
    │   ├── PagoRepostaje.java             Pago histórico de repostaje
    │   ├── Pago.java                      Base común de pagos y cobros
    │   ├── MedioPago.java                 Medios de cobro de tienda
    │   ├── EstadoCobroVenta.java          Estados PENDIENTE, PARCIAL y PAGADA
    │   ├── CobroTienda.java               Cobro parcial o total de una venta
    │   ├── LineaVentaTienda.java          Línea con precio aplicado, importe y devoluciones
    │   ├── VentaTienda.java               Ticket con líneas y cobros fraccionados
    │   ├── Devolucion.java                Reintegro de línea con motivo y aptitud para reventa
    │   ├── Incidencia.java                Incidencia por estación con responsable opcional
    │   ├── EstadoIncidencia.java          Estados ABIERTA, EN_CURSO y RESUELTA
    │   ├── Combustible.java               Tipos de combustible
    │   ├── Gasolinera.java                Estación de servicio
    │   ├── Ficha.java                     Configuración de facturación
    │   ├── Surtidor.java                  Surtidor de la estación
    │   ├── EstadoServicio.java            Estados del surtidor
    │   ├── Empleado.java                  Empleado con adscripción, supervisor e historial de funciones
    │   ├── TipoFuncion.java               Enumeración de las cuatro funciones
    │   ├── AsignacionFuncion.java         Periodo abstracto común de las funciones
    │   ├── AsignacionCajero.java          Cajero con límite de devoluciones
    │   ├── AsignacionExpendedor.java      Expendedor con acreditación y caducidad
    │   ├── AsignacionResponsableTienda.java  Responsable con presupuesto de compras
    │   └── AsignacionJefeEstacion.java    Jefe con nivel de autorización
    └── out/production/Gasolinera/         Clases compiladas del proyecto
```
