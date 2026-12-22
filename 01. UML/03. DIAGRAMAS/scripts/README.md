<!-- revisado y aprobado por Marcos Escobar -->
# Scripts de PowerDesigner para los diagramas de Viajecitos SA – Aerolíneas Cóndor

Estos scripts VBScript generan en PowerDesigner 16.5 los diagramas UML de Aerolíneas Cóndor. Cada `.vbs` es autónomo: se abre en PowerDesigner, se ejecuta y guarda su modelo `.oom` en una carpeta de su equipo. Los `.oom` que hoy están en `01. UML/03. DIAGRAMAS/01_CASOS_USO` y en las demás carpetas son de otro proyecto (países y universidades) y los scripts no los modifican.

## Qué genera cada carpeta

| Archivo o carpeta | Qué genera | Se guarda en |
|---|---|---|
| `00_sondeo.vbs` | Cinco modelos de prueba (casos de uso, actividad, secuencia, clases y arquitectura) que comprueban cada API que usan los scripts | `C:\Viajecitos\diagramas\sondeo\` |
| `01_casos_uso/CU_Sistema_General.vbs` | Diagrama general: los 5 actores, los 17 casos del ECUD y los 7 del carrito, con sus asociaciones, «include», «extend» y la herencia Cliente → Visitante | `C:\Viajecitos\diagramas\01_casos_uso\CU_Sistema_General.oom` |
| `01_casos_uso/CU_<Caso>.vbs` (24 archivos) | Un diagrama por caso de uso, con sus actores, los casos que incluye, los que lo incluyen, los que lo extienden, los que él extiende y los actores externos de esos casos | `C:\Viajecitos\diagramas\01_casos_uso\CU_<Caso>.oom` |
| `02_actividad/DA_<Caso>.vbs` (24 archivos) | Un diagrama de actividad por caso, con carriles (actor, «Aplicación cliente», «Servidor Cóndor» y los servicios externos que use), el flujo básico y una decisión por cada flujo alternativo | `C:\Viajecitos\diagramas\02_actividad\DA_<Caso>.oom` |
| `03_secuencia/DS_<Caso>.vbs` (24 archivos) | Un diagrama de secuencia por caso, con las clases reales del servidor, mensajes con parámetros, retornos y fragmentos alt u opt | `C:\Viajecitos\diagramas\03_secuencia\DS_<Caso>.oom` |
| `04_clases/DC_Servidor.vbs` y `DC_Clientes.vbs` | Clases del servidor (un diagrama por paquete Java) y de los cuatro clientes (un diagrama por capa), leídas del código | `C:\Viajecitos\diagramas\04_clases\` |
| `05_arquitectura/ARQ_Aerolineas.vbs` y `ARQ_Aerolineas_OOM.vbs` | Arquitectura de aplicaciones en EAM y, como respaldo, el mismo contenido como diagrama de componentes de OOM | `C:\Viajecitos\diagramas\05_arquitectura\` |
| `generador/` | Programa en Python que escribe todos los `.vbs` a partir de los datos | — |


## Cómo ejecutar un script

1. Abra PowerDesigner 16.5.
2. Abra **Tools > Execute Commands > Edit/Run Script** (o presione **Ctrl+Shift+X**).
3. Presione **Open** (el icono de la carpeta), elija el `.vbs` y presione **Run** (o **F5**).
4. Lea la ventana **Output** (**View > Output** si no aparece). Cada paso queda numerado, y al final se indica si el modelo se generó sin fallas y dónde se guardó.

También puede abrir el `.vbs` con el Bloc de notas, copiar todo su contenido y pegarlo en la ventana Edit/Run Script.

Para guardar los modelos en otra carpeta, cambie la línea `Const CARPETA_SALIDA = "C:\Viajecitos\diagramas\"` al inicio del script (debe terminar en `\`). Si la carpeta no existe, el script la crea.

## Primero, el sondeo

Ejecute `00_sondeo.vbs` antes que los demás. Escribe en Output una línea por comprobación:

- `OK: <comprobación>`: la API funciona en su PowerDesigner.
- `FALLA: <comprobación>: <error>`: la API no funciona como se esperaba.
- `Dirección de <colección>: directa` o `intercambiada`: el sentido de las flechas es correcto. `intercambiada` significa que PowerDesigner guarda el origen en `Object2`, como en los `.oom` del repositorio, y los scripts lo corrigen solos.

Si aparece alguna FALLA, o una dirección «al revés», copie todo el texto de la ventana Output y envíelo para corregir los scripts. Los modelos del sondeo se pueden cerrar sin guardar.

Los scripts de diagramas no se detienen ante un error: escriben `FALLA al <paso>: <error>` y continúan. Si al final aparece «Terminado con N falla(s)», revise esas líneas.

## Cómo volver a generar los `.vbs`

Con Python 3 (sin librerías externas), desde esta carpeta `scripts/`:

```
python3 generador/generar.py
```

Para escribirlos en ANSI de Windows (Windows-1252) en lugar de UTF-16, use `python3 generador/generar.py --codificacion cp1252`. Las pruebas del generador se ejecutan desde la raíz del repositorio:

```
python3 -B -m unittest discover -s "01. UML/03. DIAGRAMAS/scripts/generador" -v
```

Las pruebas comprueban que se generen los 24 casos y el general, que cada script guarde su `.oom` con su nombre, que los destinos de cada «include» y «extend» existan, que los nombres sean iguales a los del ECUD (leído del `.docx`) y de `CLAUDE.md`, que solo se usen las APIs de la lista permitida, que cada llamada a PowerDesigner esté dentro de un procedimiento con `On Error Resume Next`, que los bloques de VBScript estén balanceados y que los `.vbs` del repositorio estén al día.

## Codificación

Los `.vbs` se guardan en UTF-16 LE con BOM y fin de línea CRLF. El motor VBScript de Windows reconoce el BOM y lee el archivo como Unicode, y PowerDesigner 16.5 es una aplicación Unicode (sus modelos declaran `AppLocale="UTF16"`), así que las tildes y la ñ de los nombres llegan bien al modelo. La función `Codigo` del script no depende de la codificación porque escribe las letras con tilde con `ChrW`. Si en su equipo los nombres aparecen con caracteres extraños, genere los scripts con `--codificacion cp1252` y avise. `.gitattributes` evita que Git cambie los fines de línea de estos archivos.

## Cómo se armaron los casos de uso

- Los 17 casos, su identificador (ECUD1 a ECUD17), su RQF y sus «include» y «extend» se tomaron de las líneas «Casos de uso incluidos» y «Casos de uso extendidos» del ECUD.
- Los actores y la relación de cada actor con cada caso se tomaron del ERS (tabla 21 y apartado 8.2.3). Los actores externos (Servicio de mapas y rutas y Servicio de tipos de cambio) solo se unen a Calcular Ruta por Carretera y Consultar Tipo de Cambio, como dice la introducción del ECUD.
- Los 7 casos del carrito y sus relaciones se tomaron de `CLAUDE.md` y del código del servidor: cada operación valida el token de cliente y responde con una estructura uniforme; Pagar Carrito incluye Registrar Pasajeros, Retener Asientos, Consultar Tipo de Cambio y Generar y Consultar Factura; Sugerir Asientos extiende Retener Asientos; Generar Tabla de Amortización extiende Pagar Carrito en el pago a crédito; Consultar Compra por PNR y Mis viajes extienden Generar y Consultar Factura.
- Los casos que el ECUD nombra en «extendidos» y que no son uno de los 24 (Cerrar Sesión, Leer QR con la cámara, Ordenar por cercanía, y Listar, Registrar, Actualizar y Cambiar Estado de Oficina) solo aparecen en el diagrama individual de su caso. «Listar Mis Compras» del ECUD8 es el caso Mis viajes.

## Diagramas de actividad

Cada `DA_<Caso>.vbs` tiene un carril por participante: el actor, «Aplicación cliente», «Servidor Cóndor» y, si el caso los usa, «Servicio de tipos de cambio» o «Servicio de mapas y rutas». Arranca en un inicio y sigue las actividades del flujo básico. Cada flujo alternativo es una decisión, con la condición en `ConditionAlias` y una actividad de error con el mensaje entre «» igual que en el ECUD o en el servidor. Los 17 casos del ECUD salen de su «Flujo básico» y de sus «Flujo Alternativo», y los 7 del carrito de `CarritoController`, `CarritoWebService`, `CompraWebService` y `CLAUDE.md`. Si una actividad no queda en su carril, arrástrela al que indica la línea `Aviso` de la ventana Output.

## Diagramas de secuencia

Cada `DS_<Caso>.vbs` usa las líneas de vida reales:
- el actor y «Aplicación cliente»;
- el `*WebService` y su operación;
- el controlador, y los servicios y repositorios que llama el código;
- «BD CONDOR»;
- cuando hace falta, Frankfurter (lo consulta el servidor) u OSRM (lo consulta el cliente).

Los mensajes llevan el método y sus parámetros, y los retornos (`ControlFlow = R`) el DTO de la respuesta. Los flujos alternativos van en fragmentos alt u opt, con sus mensajes exactos.

El orden vertical y la creación de fragmentos por script no están verificados en PowerDesigner 16.5. Por eso el script crea los mensajes en orden, los numera en Output y les asigna una altura decreciente:
- Si no puede fijar la altura, avisa y deja los mensajes en el orden en que los creó.
- Si no puede crear un fragmento, escribe «Agregue el fragmento alt a mano: <condición> (mensajes N a M)» para que lo dibuje con la herramienta Interaction Fragment.

## Diagramas de clases y arquitectura

`DC_Servidor.vbs` crea un paquete con su diagrama de clases por cada paquete Java del servidor, sin `pruebas`, más el diagrama principal con los paquetes y sus dependencias. `DC_Clientes.vbs` crea un paquete por cliente (Móvil Android, Consola, Escritorio Swing y Web JSP) y, dentro, un subpaquete con su diagrama por cada capa: controladores, servicios, repositorios, modelos clave y vistas o servlets.

Las clases no se escriben a mano: `generador/datos_clases.py` lee los `.java` de `src/main/java` cada vez que se genera, así que basta con volver a generar para que los diagramas sigan al código. Detalles:
- No se incluyen el código de wsimport ni los paquetes de pruebas.
- Cada clase muestra hasta 12 atributos y 15 operaciones; si tiene más, su comentario lo indica con «…».
- Las asociaciones salen de los campos (0..* para las listas), las realizaciones de `implements` y las generalizaciones de `extends`.

`ARQ_Aerolineas.vbs` crea un modelo EAM con el diagrama de arquitectura de aplicaciones, con tres áreas:
- Viajecitos SA, con los cuatro clientes;
- Aerolíneas Cóndor, con los 7 servicios SOAP, Payara con sus capas y la base CONDOR (MariaDB local o MySQL en RDS);
- servicios externos, con Frankfurter y OSRM.

Las une con enlaces SOAP, HTTP, HTTPS y JDBC. Si PowerDesigner no puede generar el EAM, ejecute `ARQ_Aerolineas_OOM.vbs`, que guarda la misma arquitectura como diagrama de componentes de OOM. `DC_Clientes.vbs` tiene 257 clases y puede tardar unos minutos.

## Generador y punto de extensión

| Módulo | Contenido |
|---|---|
| `generador/generar.py` | Línea de comandos y la lista `RENDERIZADORES` |
| `generador/vbs_comun.py` | Biblioteca VBScript común (`BIBLIOTECA`) y las funciones `script`, `apertura`, `cierre`, `cadena`, `codigo` y `escribir_vbs` |
| `generador/datos_casos_uso.py` | Actores, casos, relaciones y asociaciones |
| `generador/render_casos_uso.py` | Ayudantes VBScript de casos de uso y la función `generar()` |
| `generador/render_sondeo.py` | `00_sondeo.vbs` |
| `generador/test_generar.py` | Pruebas (unittest) |

Para agregar un tipo de diagrama (por ejemplo, actividad):

1. Escriba `generador/datos_actividad.py` con los datos.
2. Escriba `generador/render_actividad.py` con una función `generar()` que devuelva `{"02_actividad/DA_<Caso>.vbs": texto}`. Cada texto se arma con `vbs_comun.script(titulo, descripcion, "02_actividad\\", nombre_modelo, AYUDANTES, cuerpo)`, donde `cuerpo` empieza con `vbs_comun.apertura("PdOOM.cls_Model", "|Language=Java|Diagram=ActivityDiagram", "|Language=Java", "ActivityDiagrams")` y termina con `vbs_comun.cierre("DA_<Caso>.oom")`. Los ayudantes propios del tipo (por ejemplo `NuevaActividad`) se escriben en VBScript usando `Crear`, `Mostrar`, `Enlazar`, `Registrar`, `Obj`, `Sim`, `Paso`, `Revisar` y `Aviso` de la biblioteca común, siempre con `On Error Resume Next`.
3. Agregue `render_actividad.generar` a `RENDERIZADORES` en `generar.py`.
4. Agregue a `test_generar.py` las pruebas del nuevo tipo y, si usa otra API, a la lista permitida (solo APIs de la nota L3 o llamadas protegidas).

## Limitación

Estos scripts no se pudieron ejecutar aquí, porque no hay PowerDesigner ni Windows en el equipo donde se escribieron. Solo usan las APIs confirmadas en la documentación de PowerDesigner y en los `.oom` del repositorio. Cuatro llamadas fuera de esa lista se usan siempre con manejo de errores: `DefaultDiagram` (si falla se crea un diagrama nuevo), `Generalizations` (si falla, la herencia Cliente → Visitante se dibuja a mano) y, solo en el sondeo, `ClassDiagrams` y `PdEAM.cls_Model`. La prueba final se hace en PowerDesigner, empezando por `00_sondeo.vbs`.
