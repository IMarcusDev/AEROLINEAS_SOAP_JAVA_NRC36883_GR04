# Diagramas UML de Aerolíneas con scripts de PowerDesigner
Objetivo: reemplazar los diagramas de `01. UML/03. DIAGRAMAS` (copiados de otro proyecto: países y universidades) por scripts VBScript que el usuario ejecuta en PowerDesigner 16.5 para generar los de Aerolíneas. Rama `feature/diagramas-powerdesigner`, creada desde `feature/cliente-escritorio`.

## Specs
- S1 «si existe un apartado para cargar cofigo en poweb dedigner. Puede hacer ese código para yo solamente abrir Power Designer y cargar cada script para que se me generen automáticamente los diagramas que necesito en base a los que ya están.»
- S2 Hay que cubrir el mismo conjunto de tipos que hoy: casos de uso (general y uno por caso), actividad, secuencia, clases (servidor y clientes) y arquitectura.
- S3 Respuesta a la pregunta de alcance: «Los 17 del ECUD + los del carrito». Los 17 se toman de `01. UML/02. ECUD/ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx`. Los del carrito son Gestionar Carrito, Registrar Pasajeros, Sugerir Asientos, Retener Asientos, Pagar Carrito, Consultar Compra por PNR y Mis viajes, y se toman del código y de CLAUDE.md.
- S4 Los nombres y textos van en español, igual que el ECUD. Los scripts no se pueden ejecutar aquí porque no hay PowerDesigner: solo se usan APIs confirmadas en la documentación y el usuario hace la prueba final.

## Tasks
- [x] T1 Investigar la API VBScript de PowerDesigner 16.5 (explorador) y escribir la biblioteca común de los scripts
- [x] T2 Scripts de casos de uso (general y uno por caso)
- [x] T3 Scripts de actividad (S2, S3) — delegado, en paralelo con T4 y T5
- [x] T4 Scripts de secuencia (S2, S3) — delegado, en paralelo con T3 y T5
- [x] T5 Scripts de clases (servidor y clientes) y de arquitectura (S2) — delegado, en paralelo; el README lo actualiza el padre al final
- [x] T6 Ejecución en PowerDesigner, ajuste al ERS y carga en el workspace

## Log
- L1 (20/12/2026) «revisa los diargramas los puedes equitar desde aqui ?» Hallazgo: los 28 modelos son de otro proyecto (países y universidades) y están así desde el commit inicial 0589517.
- L2 (20/12/2026) Pedido S1. Pregunta de alcance; respuesta: «Los 17 del ECUD + los del carrito».
- L3 (20/12/2026) Investigación de la API (explorador y los `.oom` existentes, guardados por PowerDesigner 16.5.0.3982 en este repositorio).
  Verificado en la documentación:
  - `CreateModel(PdOOM.cls_Model, "|Language=Java|Diagram=ClassDiagram")` (también `SequenceDiagram`), `model.Save ruta`, `.Close`, `InteractiveMode = im_Batch` y `ValidationMode = True`.
  - Colecciones con `CreateNew()` o `CreateObject(cls)`; `diag.AttachObject(obj)` y `diag.AttachLinkObject(link, symA, symB)`, que devuelven el símbolo.
  - `AutoLayoutWithOptions(2)`, `NewPoint(x, y)`, `sym.Position` y `obj.HasAttribute("X")`.
  - Las clases tienen `Attributes`, `Operations` y `Parameters` (`DataType` y `ReturnType`); las asociaciones y realizaciones, `Object1` y `Object2`; el EAM, `ArchitectureAreas`.
  Verificado en el XML de los `.oom` del repositorio (nombres públicos de las colecciones y metaclases):
  - Casos de uso: `UseCaseDiagrams`, `Actors`, `UseCases`, `UseCaseAssociations` y `Dependencies` (el estereotipo «include» se escribe `Stereotype` = `include`).
  - Actividad: `ActivityDiagrams`, `Activities`, `Starts`, `Ends`, `Decisions`, `Flows` (metaclase ActivityFlow, condición en `ConditionAlias`) y `OrganizationUnits` (`Activity.OrganizationUnit`, con carriles SwimlaneSymbol).
  - Secuencia: `SequenceDiagrams`, `Actors`, `UMLObject` (colección probable `Objects`), `Messages` (el mensaje de retorno lleva `ControlFlow` = `R`) e `InteractionFragments` (`FragmentType` alt u opt, `Regions` y `InteractionFragment.Condition`).
  - Clases: `Classes`, `Interfaces`, `Packages`, `Associations` (`RoleAMultiplicity` y `RoleBMultiplicity`), `Realizations` y `Dependencies`.
  - EAM: `ApplicationArchitectureDiagrams`, `EnterpriseApplications`, `ApplicationServices`, `ApplicationLinks`, `Components`, `Forms` y `ArchitectureAreas`.
  - Los símbolos de enlace tienen `SourceSymbol` y `DestinationSymbol`.
  OJO: en el XML los enlaces orientados guardan `Object1` = destino y `Object2` = origen (ActivityFlow: Object1=Activity, Object2=Start; mensaje: Object1=objeto, Object2=actor emisor). La documentación de scripting dice lo contrario. Por eso la biblioteca enlaza y luego revisa `sym.SourceSymbol.Object`; si quedó al revés, intercambia los extremos.
  Sin verificar: los nombres de diagrama `UseCaseDiagram` y `ActivityDiagram` en `Diagram=`, la colección `Objects` de UMLObject, el orden vertical de los mensajes y la creación de fragmentos por script. Mitigación: un script de sondeo (`00_sondeo.vbs`) que el usuario ejecuta primero, y código defensivo con mensajes claros en la ventana Output.
  Diseño: un generador en Python (datos de cada caso, tomados del ECUD y del código) produce los `.vbs`. Cada script se ejecuta solo, se pega en Edit/Run Script y guarda su `.oom` en una carpeta que el usuario elige.
- L4 (20/12/2026) T1 y T2 terminados:
  - Generador con 26 `.vbs` en UTF-16 LE con BOM y 17 pruebas unittest.
  - `generar.py` descubre solo los módulos `render_*.py` y les lee `API_EXTRA` y `CONSTANTES_EXTRA`, así T3 a T5 se trabajan en paralelo sin tocar archivos compartidos.
  - Hay relaciones del carrito deducidas del código (por ejemplo, Pagar Carrito incluye Retener Asientos y Validar Token) que el usuario debe aprobar.
  - Los casos «extendidos» del ECUD que no están entre los 24 (Cerrar Sesión, Leer QR, Ordenar por cercanía y las acciones de oficina) quedaron como casos secundarios.
- L5 (20/12/2026) «sigue con los que faltan». T3, T4 y T5 son unidades independientes con superficies disjuntas (cada una con su datos_*.py, render_*.py, test_*.py y su carpeta de .vbs), así que se lanzan tres escritores en paralelo. El padre actualiza el README, regenera todo y ejecuta la suite completa al final.
- L5 (21/12/2026) Los tres workers de T3, T4 y T5 se cortaron por la cuota. Solo quedó `generador/datos_actividad.py` a medias (1154 líneas). «Continua con los digramas que faltan»: se relanzan los tres.
- L6 (21/12/2026) «pausalos ya mismo me tengo que ir y me desconecto de internet». Se cancelaron los tres workers de T3, T4 y T5. Los archivos parciales quedan sin commit (ver `git status`). Al retomar, relanzarlos con los mismos pedidos e indicar los archivos parciales.
- L7 (21/12/2026) «Continua». Se retoman las sesiones de los tres workers (T3, T4 y T5) con subagent_continue, así cada uno conserva su contexto y sus archivos parciales.
- L8 (21/12/2026) T3 terminado: 24 DA y 14 pruebas, sin API fuera de L3. No hay carril de base de datos, porque queda dentro de «Servidor Cóndor». Falta comprobar en PowerDesigner si `AutoLayout` saca los símbolos de sus carriles. El párrafo para el README está en el informe del worker; se agrega al cerrar T5.
  Párrafo para el README (T3): `02_actividad/DA_<Caso>.vbs` (24 archivos) crea un diagrama de actividad por caso de uso. Tiene un carril por participante: el actor, «Aplicación cliente», «Servidor Cóndor» y, si el caso los usa, «Servicio de tipos de cambio» o «Servicio de mapas y rutas». Cada diagrama tiene un inicio, las actividades del flujo básico y una decisión por cada flujo alternativo, con la condición en `ConditionAlias` y el mensaje de error entre «» igual que en el ECUD o el servidor. Los modelos se guardan en `C:\Viajecitos\diagramas\02_actividad\DA_<Caso>.oom`. Si una actividad no queda en su carril, arrástrala al carril que indica la línea `Aviso` de la ventana Output.
- L9 (21/12/2026) T4 (commit d290887) y T5 (commit d8ac498) terminados, con el README completo. El generador produce 78 scripts y pasan 69 pruebas.
  - T4: 24 DS con las clases y los métodos reales del servidor, comprobados con pruebas. Usa `Size` (declarado en API_EXTRA).
  - T5: DC_Servidor tiene 79 clases y DC_Clientes 257, leídas del Java al generar. ARQ en EAM con respaldo en OOM. Usa `Comment`, `Visibility`, `SubAreas`, `AttachedObjects` y `ComponentDiagrams`, todos de forma defensiva.
  Queda T6: el usuario ejecuta `00_sondeo.vbs` y después los scripts en PowerDesigner, y envía el texto de Output.
- L10 (22/12/2026) «puede ejecutarlo tu y actualizarlo?», «en este proyecto» (`JAVA_MYSQL_AEROLINEAS_GR04.sws`), «mira que cada diagrama esté en el ERS según lo pida» y «cuando acabes haz el PR».
  - PowerDesigner 16.5 se controló por COM con `cscript` de 32 bits. Cada script se envolvió para correr fuera de Edit/Run Script: `Output` escribe en un log, `CreateModel` y `NewPoint` pasan por `PowerDesigner.Application`, `im_Batch` vale 0 (leído de la biblioteca de tipos PdCommon) y `PdOOM.cls_Model` y `PdEAM.cls_Model` valen 403775584 y 1377159070 (leídos con `ClassKind`).
  - El sondeo dio 196 OK. Sus dos FALLA solo indican que `InteractionFragments` se crea desde el modelo, y esa vía funcionó. Los 77 scripts terminaron «sin fallas».
  - El ERS pide tres ilustraciones de casos de uso. La general coincide; el modelo además tiene los casos del carrito (S3). Las explosiones de nivel 1 no coincidían, así que `EXPLOSIONES_ERS` las dibuja igual que el ERS: Comprar Boleto con Reservar Vuelo, que incluye Elegir Forma de Pago, Validar Token, Factura, Tipo de Cambio y Seleccionar Asiento, y Amortización extiende Elegir Forma de Pago; Gestionar Oficinas con el Empleado en Listar Oficinas, que incluye Validar Token y lo extienden Registrar, Actualizar y Cambiar Estado. Los dos `.vbs` se corrigieron a mano igual que los escribiría el generador, porque en este equipo no hay Python; las pruebas del generador no se ejecutaron.
  - Los 77 modelos reemplazan a los de países y universidades en `01_CASOS_USO` a `05_ARQUITECTURA`, y los cinco `.prj` se reescribieron con ellos. PowerDesigner abre los cinco proyectos con 25, 24, 24, 2 y 2 documentos. El `.sws` no cambia porque apunta a los `.prj`.
  - Queda: el MER `02. MER/02_MER_COUNTRYAPI` sigue siendo del otro proyecto, y el diagrama general puede ordenarse a mano en PowerDesigner.
- L11 (22/12/2026) «genera los diagramas que faltan para power designer». Lo único que faltaba era el MER, que seguía siendo el de CountryAPI.
  - `02. MER/scripts/generar_mer.pl` lee `03. BDD/Condor_MySQL.sql` y escribe `MER_Condor.vbs`. El script crea el PDM (MySQL 5.0) con 18 tablas, sus columnas, llaves primarias y alternativas, índices y 26 referencias, y con `GenerateModel` genera de él el LDM y el CDM. El PDM es `ClassKind` -840675807 (leído del metamodelo).
  - Dos detalles de la API: al fijar `ParentKey`, PowerDesigner agrega a la hija una columna migrada, así que el script apunta cada unión a la columna del DDL y borra la agregada; y `AttachLinkObject` de una referencia recibe primero la hija y luego la padre, si no intercambia las tablas.
  - Comprobado en PowerDesigner: las columnas de las 18 tablas coinciden con el DDL y las 26 referencias unen las columnas correctas. El CDM tiene 18 entidades y 26 relaciones.
  - `02_MER_CONDOR.cdm`, `.ldm` y `.pdm` reemplazan a `02_MER_COUNTRYAPI` en `02. MER/` y en el `.sws`.
