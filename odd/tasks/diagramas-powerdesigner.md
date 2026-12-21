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
- [ ] T3 Scripts de actividad
- [ ] T4 Scripts de secuencia
- [ ] T5 Scripts de clases (servidor y clientes) y de arquitectura; README de uso
- [ ] T6 Revisión y prueba del usuario en PowerDesigner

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
