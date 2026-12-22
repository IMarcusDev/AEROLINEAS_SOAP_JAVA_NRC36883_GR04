# Manual de configuración de Aerolíneas Cóndor y Viajecitos SA
Objetivo: adaptar el manual de EurekaBank (`../../PARCIAL_1/CONBDD/TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36883_GR04/05. DOCUMENTACION/MANUAL_SOAP_JAVA_CONBDD_GR4.docx`) a este proyecto y guardarlo en `05. DOCUMENTACION/`. Rama `feature/manual-configuracion`, creada desde `origin/main`.

## Specs
- S1 «Puede ver asi mismo el Manual de usuario que esta en otro poryecto con la misma estructara de este poryecto, pero ayudame adaptarlo al ontexto de mi poryecto y ponlo en su respectiva carpata, porfavopr respeta el formato del documento ¿, como margene, imagenes, tipo de letra etc.»
- S2 Respuesta a la pregunta sobre el código: «Todo el código, igual que la referencia». Entran el servidor, la base de datos y los 4 clientes completos; quedan fuera las pruebas y los archivos generados (target, build, wsimport, .gradle y WSDL/XSD).
- S3 Formato idéntico al de la referencia. Se reutiliza su paquete docx (styles.xml, numbering.xml, header, footer, theme, settings, fontTable y sectPr con A4 y márgenes de 1440). Cada tipo de párrafo (portada, título de nivel 1 a 3, texto, viñeta, paso numerado, título de archivo, línea de código e imagen) se clona del XML del párrafo equivalente de la referencia. Los árboles de carpetas se generan como imágenes con el mismo estilo que `man_9xx.png` (fondo negro, letra monoespaciada clara, salida de `tree`).
- S4 Contenido adaptado a Aerolíneas: el texto de cada sección se reescribe con los datos reales de este proyecto (CLAUDE.md, los README de los módulos y el código). La estructura de secciones es la de la referencia, adaptada a las carpetas reales de cada módulo.

## Formato intermedio (`05. DOCUMENTACION/manual/contenido.md`)
- `# `, `## ` y `### `: títulos de nivel 1, 2 y 3.
- Una línea de texto: un párrafo normal. `- `: viñeta. `1. `: paso numerado.
- `@portada titulo=…|fecha=…`: portada con los autores y el tutor de la referencia.
- `@indice`: tabla de contenido (campo TOC que Word actualiza al abrir).
- `@codigo <ruta relativa a la raíz>`: título del archivo más su código completo, línea por línea.
- `@codigos <carpeta> [patrones glob separados por coma]`: `@codigo` de cada archivo de la carpeta, recursivo, en orden de ruta, sin pruebas ni archivos generados.
- `@arbol <carpeta> [etiqueta de la raíz]`: imagen con el árbol de la carpeta. `@lista <carpeta>`: imagen con la lista de archivos sin subcarpetas, con «No existe ninguna subcarpeta» si no las hay (como man_904 y man_905).
- `@imagen ref:<nombre en media de la referencia>` o `@imagen <ruta>`: imagen.
- `@mer`: imagen del modelo entidad-relación generada desde `03. BDD/Condor_MySQL.sql`.

## Tasks
- [x] T1 Motor: `05. DOCUMENTACION/manual/generar_manual.py`, que lee el docx de referencia y `contenido.md` y produce `05. DOCUMENTACION/MANUAL_SOAP_JAVA_AEROLINEAS_GR4.docx`, más las imágenes de árbol y del MER (worker)
- [x] T2 Contenido: `05. DOCUMENTACION/manual/contenido.md`, con el texto adaptado y las directivas (worker)
- [x] T3 Integración, validación (estructura, XML, conteo de páginas aproximado y revisión visual de las imágenes) y commit

## Log
- L1 (22/12/2026) Pedido S1. Referencia analizada:
  - Portada en Arial (tema 32, autores 22). Índice estático. Títulos Heading1 a Heading3.
  - 15.750 párrafos; el código va en Calibri 22, una línea por párrafo.
  - 36 imágenes:
    - man_901: el MER.
    - image3, image10 e image19: el asistente de NetBeans, reutilizables.
    - man_902 a man_931: árboles de `tree` con fondo negro.
    - image31: el monstruo.
- L2 (22/12/2026) Pregunta sobre el código; respuesta: «Todo el código, igual que la referencia» (unas 1.000 páginas).
- L3 (22/12/2026) Hallazgo: `02. MER` también tiene el modelo del proyecto de países (02_MER_COUNTRYAPI). El MER del manual se genera desde el DDL real.
- [x] T2 marcado; L4 (22/12/2026) T2 terminado: `contenido.md` (503 líneas, 611 archivos transcritos) y `verificar_contenido.py` pasan. image31 (el monstruo) está anclado en la portada, no al final. Se le avisó al motor que las rutas tienen espacios (toda la línea es la ruta), que use las mismas exclusiones y que clone la portada con sus dos imágenes.
- L5 (22/12/2026) T1 y T3 terminados (commit aa8bde0).
  - El motor tiene 18 pruebas; el docx tiene 54.521 párrafos, 52.835 líneas de código, 56 imágenes y unas 1.316 páginas (4,7 MB).
  - Los árboles se compararon a ojo con man_903 y son casi idénticos. El MER se ve legible.
  - Pendiente: abrirlo en Word para actualizar el índice y revisar la portada, la numeración de los pasos y el tamaño del MER. Aquí no hay Word ni LibreOffice.
