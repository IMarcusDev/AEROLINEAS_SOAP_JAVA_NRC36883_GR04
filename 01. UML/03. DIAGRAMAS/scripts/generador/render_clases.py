# revisado y aprobado por Marcos Escobar
"""Renderizador de los diagramas de clases del servidor y de los cuatro clientes.

DC_Servidor: un paquete con su diagrama de clases por cada paquete Java del servidor, y el
diagrama principal con los paquetes y sus dependencias. DC_Clientes: un paquete por cliente
(móvil, consola, escritorio y web), con un subpaquete y su diagrama por cada capa. Las clases
se leen del código en cada generación (datos_clases.py).
"""

import datos_clases as datos
from vbs_comun import apertura, cadena, cierre, codigo, script

CARPETA = "04_clases"
NOMBRE_SERVIDOR = "DC_Servidor"
NOMBRE_CLIENTES = "DC_Clientes"

# Miembros fuera de L3 que se usan con On Error Resume Next y aviso en Output.
API_EXTRA = {"Comment", "Visibility"}
CONSTANTES_EXTRA = set()

# Ayudantes que también usa render_arquitectura.py.
AYUDANTES_BASE = r'''
' ---------------------------------------------------------------
' Nombres, códigos y comentarios
' ---------------------------------------------------------------
Dim gAvisoComentario
gAvisoComentario = False

' Crea un objeto con el nombre y el código indicados (el código no se deduce del nombre).
Function CrearConCodigo(coleccion, nombre, cod)
   Dim o, hay
   Set o = Nothing
   Set CrearConCodigo = Nothing
   On Error Resume Next
   Set o = Crear(coleccion, "")
   hay = False
   hay = Not (o Is Nothing)
   If hay = True Then
      o.Name = nombre
      o.Code = cod
      Revisar "nombrar «" & nombre & "»"
      Set CrearConCodigo = o
   End If
End Function

' Comment no está en L3: si falla se avisa una vez y los comentarios se omiten.
Sub PonerComentario(o, texto)
   Dim hay
   On Error Resume Next
   hay = False
   hay = Not (o Is Nothing)
   If hay = False Or texto = "" Then
      Err.Clear
      Exit Sub
   End If
   o.Comment = texto
   If Err.Number <> 0 Then
      If gAvisoComentario = False Then
         Aviso "No se pudo escribir el comentario (" & Err.Description & "); los comentarios se omiten."
         gAvisoComentario = True
      End If
      Err.Clear
   End If
End Sub
'''

AYUDANTES = AYUDANTES_BASE + r'''
' ---------------------------------------------------------------
' Ayudantes de clases
' ---------------------------------------------------------------
Dim gClase, gOperacion, gAvisoVisibilidad, gAvisoGeneralizacion
Set gClase = Nothing
Set gOperacion = Nothing
gAvisoVisibilidad = False
gAvisoGeneralizacion = False

' Visibility no está en L3 (en el .oom es Attribute.Visibility: + público, - privado, # protegido, * paquete).
Sub PonerVisibilidad(o, visibilidad)
   Dim hay
   On Error Resume Next
   hay = False
   hay = Not (o Is Nothing)
   If hay = False Then
      Err.Clear
      Exit Sub
   End If
   o.Visibility = visibilidad
   If Err.Number <> 0 Then
      If gAvisoVisibilidad = False Then
         Aviso "No se pudo poner la visibilidad (" & Err.Description & "); los miembros quedan con la visibilidad por omisión."
         gAvisoVisibilidad = True
      End If
      Err.Clear
   End If
End Sub

' Diagrama de clases del paquete: el que PowerDesigner creó con él o uno nuevo.
Function DiagramaDePaquete(p, nombre)
   Dim d, col, hay
   Set d = Nothing
   Set DiagramaDePaquete = Nothing
   On Error Resume Next
   hay = False
   hay = Not (p Is Nothing)
   If hay = False Then
      Err.Clear
      Exit Function
   End If
   Set d = p.DefaultDiagram
   If Err.Number <> 0 Then
      Err.Clear
      Set d = Nothing
   End If
   hay = False
   hay = Not (d Is Nothing)
   If hay = False Then
      Err.Clear
      Set col = Nothing
      Set col = p.ClassDiagrams
      Revisar "leer la colección ClassDiagrams del paquete «" & nombre & "»"
      Set d = Crear(col, nombre)
   Else
      d.Name = nombre
      d.Code = Codigo(nombre)
      Revisar "nombrar el diagrama del paquete «" & nombre & "»"
   End If
   Set DiagramaDePaquete = d
End Function

' Paquete dentro de padre (el modelo u otro paquete), con su diagrama y su símbolo en el diagrama del padre.
Sub NuevoPaquete(clave, padre, nombre, cod, comentario)
   Dim contenedor, col, p, d, s
   On Error Resume Next
   Paso "Paquete «" & nombre & "»"
   Set contenedor = Nothing
   Set col = Nothing
   Set p = Nothing
   Set contenedor = Obj(padre)
   Set col = contenedor.Packages
   Revisar "leer la colección Packages"
   Set p = CrearConCodigo(col, nombre, cod)
   PonerComentario p, comentario
   Set d = DiagramaDePaquete(p, nombre)
   Set s = Mostrar(Sim(padre), p)
   Registrar clave, p, d
   Registrar "s:" & clave, p, s
End Sub

' Clase o interfaz del paquete, dibujada en el diagrama del paquete.
Sub NuevaClase(paquete, clave, nombre, interfaz, estereotipo, comentario)
   Dim p, col, o, hay
   On Error Resume Next
   Paso "Clase «" & nombre & "»"
   Set gClase = Nothing
   Set gOperacion = Nothing
   Set col = Nothing
   Set o = Nothing
   Set p = Obj(paquete)
   If interfaz = True Then
      Set col = p.Interfaces
      Revisar "leer la colección Interfaces del paquete"
   Else
      Set col = p.Classes
      Revisar "leer la colección Classes del paquete"
   End If
   Set o = Crear(col, nombre)
   hay = False
   hay = Not (o Is Nothing)
   If hay = True And estereotipo <> "" Then
      o.Stereotype = estereotipo
      Revisar "poner el estereotipo «" & estereotipo & "»"
   End If
   PonerComentario o, comentario
   Set gClase = o
   Registrar clave, o, Nothing
   Registrar "d:" & paquete & "|" & clave, o, Mostrar(Sim(paquete), o)
End Sub

Sub Atributo(nombre, tipo, visibilidad)
   Dim col, a, falta
   On Error Resume Next
   falta = True
   falta = (gClase Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set col = Nothing
   Set a = Nothing
   Set col = gClase.Attributes
   Revisar "leer los atributos de «" & NombreDe(gClase) & "»"
   Set a = Crear(col, nombre)
   falta = True
   falta = (a Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   a.DataType = tipo
   Revisar "poner el tipo " & tipo & " al atributo «" & nombre & "»"
   PonerVisibilidad a, visibilidad
End Sub

' Operación de la clase actual; cod distingue los métodos sobrecargados.
Sub Operacion(nombre, cod, retorno, visibilidad)
   Dim col, o, falta
   On Error Resume Next
   Set gOperacion = Nothing
   falta = True
   falta = (gClase Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set col = Nothing
   Set o = Nothing
   Set col = gClase.Operations
   Revisar "leer las operaciones de «" & NombreDe(gClase) & "»"
   Set o = CrearConCodigo(col, nombre, cod)
   falta = True
   falta = (o Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   o.ReturnType = retorno
   Revisar "poner el tipo de retorno " & retorno & " a «" & nombre & "»"
   PonerVisibilidad o, visibilidad
   Set gOperacion = o
End Sub

Sub Parametro(nombre, tipo)
   Dim col, p, falta
   On Error Resume Next
   falta = True
   falta = (gOperacion Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set col = Nothing
   Set p = Nothing
   Set col = gOperacion.Parameters
   Revisar "leer los parámetros de «" & NombreDe(gOperacion) & "»"
   Set p = Crear(col, nombre)
   falta = True
   falta = (p Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   p.DataType = tipo
   Revisar "poner el tipo " & tipo & " al parámetro «" & nombre & "»"
End Sub

' Símbolo de la clase en el diagrama del paquete. Si la clase es de otro paquete, se dibuja allí
' (PowerDesigner la muestra como atajo); si no se puede, el enlace queda solo en el modelo.
Function SimboloEn(paquete, clave)
   Dim k, s, d, o, falta
   Set SimboloEn = Nothing
   On Error Resume Next
   k = "d:" & paquete & "|" & clave
   Set s = Nothing
   Set s = Sim(k)
   falta = True
   falta = (s Is Nothing)
   If falta = False Then
      Set SimboloEn = s
      Exit Function
   End If
   Err.Clear
   Set d = Sim(paquete)
   Set o = Obj(clave)
   falta = True
   falta = (d Is Nothing Or o Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Function
   End If
   Set s = d.AttachObject(o)
   If Err.Number <> 0 Then
      Aviso "No se pudo mostrar «" & NombreDe(o) & "» (de otro paquete) en el diagrama «" & NombreDe(d) & "» (" & Err.Description & ")."
      Err.Clear
      Set s = Nothing
   End If
   Registrar k, o, s
   Set SimboloEn = s
End Function

' Colección de enlaces del paquete; si no se puede leer, la del modelo.
Function ColeccionDeEnlaces(paquete, nombre)
   Dim col
   Set col = Nothing
   Set ColeccionDeEnlaces = Nothing
   On Error Resume Next
   Select Case nombre
      Case "Associations"
         Set col = Obj(paquete).Associations
      Case "Realizations"
         Set col = Obj(paquete).Realizations
      Case "Generalizations"
         Set col = Obj(paquete).Generalizations
   End Select
   If Err.Number <> 0 Then
      Err.Clear
      Select Case nombre
         Case "Associations"
            Set col = modelo.Associations
         Case "Realizations"
            Set col = modelo.Realizations
         Case "Generalizations"
            Set col = modelo.Generalizations
      End Select
   End If
   If Err.Number <> 0 Then
      If nombre = "Generalizations" Then
         If gAvisoGeneralizacion = False Then
            Aviso "No se pudieron crear las generalizaciones (" & Err.Description & "). Dibújelas a mano con la herramienta Generalization."
            gAvisoGeneralizacion = True
         End If
      Else
         Falla "leer la colección " & nombre, Err.Description
      End If
      Err.Clear
      Set col = Nothing
   End If
   Set ColeccionDeEnlaces = col
End Function

' Asociación por un campo: la multiplicidad va en el extremo de la clase del campo.
Sub Asociar(paquete, origen, destino, multiplicidad)
   Dim col, a, so, sd, uno, falta
   On Error Resume Next
   Paso "Asociación «" & NombreDe(Obj(origen)) & "» -> «" & NombreDe(Obj(destino)) & "» (" & multiplicidad & ")"
   Set a = Nothing
   Set col = ColeccionDeEnlaces(paquete, "Associations")
   falta = True
   falta = (col Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set a = Crear(col, "")
   Set so = SimboloEn(paquete, origen)
   Set sd = SimboloEn(paquete, destino)
   Enlazar Sim(paquete), a, Obj(origen), Obj(destino), so, sd
   falta = True
   falta = (a Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   ' En los .oom guardados, RoleAMultiplicity se muestra en el extremo de Object1.
   uno = False
   uno = MismoObjeto(a.Object1, Obj(destino))
   Err.Clear
   If uno = True Then
      a.RoleBMultiplicity = ""
      Err.Clear
      a.RoleAMultiplicity = multiplicidad
   Else
      a.RoleAMultiplicity = ""
      Err.Clear
      a.RoleBMultiplicity = multiplicidad
   End If
   Revisar "poner la multiplicidad " & multiplicidad
End Sub

' Realización: la clase implementa la interfaz.
Sub Realizar(paquete, clase, interfaz)
   Dim col, r, falta
   On Error Resume Next
   Paso "Realización «" & NombreDe(Obj(clase)) & "» -> «" & NombreDe(Obj(interfaz)) & "»"
   Set r = Nothing
   Set col = ColeccionDeEnlaces(paquete, "Realizations")
   falta = True
   falta = (col Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set r = Crear(col, "")
   Enlazar Sim(paquete), r, Obj(clase), Obj(interfaz), SimboloEn(paquete, clase), SimboloEn(paquete, interfaz)
End Sub

' Generalización (extends). Generalizations no está en L3: si falla se avisa una vez.
Sub Heredar(paquete, hijo, padre)
   Dim col, g, falta
   On Error Resume Next
   Paso "Generalización «" & NombreDe(Obj(hijo)) & "» -> «" & NombreDe(Obj(padre)) & "»"
   Set g = Nothing
   Set col = ColeccionDeEnlaces(paquete, "Generalizations")
   falta = True
   falta = (col Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Set g = Crear(col, "")
   Enlazar Sim(paquete), g, Obj(hijo), Obj(padre), SimboloEn(paquete, hijo), SimboloEn(paquete, padre)
End Sub

' Dependencia entre dos paquetes, dibujada en el diagrama del contenedor.
Sub DependerPaquete(contenedor, origen, destino)
   Dim col, dep
   On Error Resume Next
   Paso "Dependencia «" & NombreDe(Obj(origen)) & "» -> «" & NombreDe(Obj(destino)) & "»"
   Set col = Nothing
   Set dep = Nothing
   Set col = Obj(contenedor).Dependencies
   Revisar "leer la colección Dependencies"
   Set dep = Crear(col, "")
   Enlazar Sim(contenedor), dep, Obj(origen), Obj(destino), Sim("s:" & origen), Sim("s:" & destino)
End Sub
'''


def nombre_paquete(paquete):
    return paquete if paquete else datos.PAQUETE_BASE


def clave_paquete(modulo, paquete):
    return "p:{}:{}".format(modulo.clave, paquete)


def clave_clase(modulo, clave_tipo):
    return "c:{}:{}".format(modulo.clave, clave_tipo)


def clave_contenedor(modulo, cliente):
    return "p:" + modulo.clave if cliente else "modelo"


def _sub(nombre, lineas):
    return "\n".join(["Sub " + nombre + "()", "   On Error Resume Next"] + ["   " + l for l in lineas] + ["End Sub"])


def lineas_paquete(modulo, paquete, contenedor):
    """Líneas VBScript que crean el paquete y sus clases con sus miembros."""
    kp = clave_paquete(modulo, paquete)
    tipos = modulo.tipos_de(paquete)
    nombre = nombre_paquete(paquete)
    lineas = ["NuevoPaquete {}, {}, {}, {}, {}".format(
        cadena(kp), cadena(contenedor), cadena(nombre), cadena(codigo(nombre.replace(".", "_"))),
        cadena("Paquete Java {}{} ({} clases).".format(
            datos.PAQUETE_BASE, "." + paquete if paquete else "", len(tipos))))]
    for t in tipos:
        lineas.append("NuevaClase {}, {}, {}, {}, {}, {}".format(
            cadena(kp), cadena(clave_clase(modulo, t.clave)), cadena(t.nombre),
            "True" if t.clase == "interfaz" else "False", cadena("enum" if t.clase == "enum" else ""),
            cadena(datos.comentario(t))))
        for a in t.atributos[:datos.MAXIMO_ATRIBUTOS]:
            lineas.append("Atributo {}, {}, {}".format(cadena(a.nombre), cadena(a.tipo), cadena(a.visibilidad)))
        usados = {}
        for o in t.operaciones[:datos.MAXIMO_OPERACIONES]:
            usados[o.nombre] = usados.get(o.nombre, 0) + 1
            cod = o.nombre if usados[o.nombre] == 1 else "{}_{}".format(o.nombre, usados[o.nombre])
            lineas.append("Operacion {}, {}, {}, {}".format(
                cadena(o.nombre), cadena(cod), cadena(o.retorno), cadena(o.visibilidad)))
            for n, tp in o.parametros:
                lineas.append("Parametro {}, {}".format(cadena(n), cadena(tp)))
    return lineas


def lineas_enlaces(modulo, paquete):
    """Enlaces cuyo origen está en el paquete; se crean y dibujan en el diagrama del paquete."""
    kp = clave_paquete(modulo, paquete)
    lineas = []
    for e in datos.enlaces(modulo):
        if modulo.tipos[e.origen].paquete != paquete:
            continue
        a, b = cadena(clave_clase(modulo, e.origen)), cadena(clave_clase(modulo, e.destino))
        if e.tipo == "asociacion":
            lineas.append("Asociar {}, {}, {}, {}".format(cadena(kp), a, b, cadena(e.multiplicidad)))
        elif e.tipo == "realizacion":
            lineas.append("Realizar {}, {}, {}".format(cadena(kp), a, b))
        else:
            lineas.append("Heredar {}, {}, {}".format(cadena(kp), a, b))
    return lineas


def armar(modulos, cliente):
    """(ayudantes con los Sub generados, cuerpo de Principal) para el servidor o los clientes."""
    subs = []
    llamadas = {"clases": [], "enlaces": [], "dependencias": [], "ordenar": []}
    for modulo in modulos:
        contenedor = clave_contenedor(modulo, cliente)
        if cliente:
            nombre = "Cliente " + modulo.nombre
            subs.append(_sub("Cliente_" + modulo.clave, ["NuevoPaquete {}, {}, {}, {}, {}".format(
                cadena(contenedor), cadena("modelo"), cadena(nombre), cadena(codigo(nombre)),
                cadena(modulo.comentario))]))
            llamadas["clases"].append("Cliente_" + modulo.clave)
        for i, paquete in enumerate(modulo.paquetes(), 1):
            sufijo = "{}_{:02d}".format(modulo.clave, i)
            subs.append(_sub("Clases_" + sufijo, lineas_paquete(modulo, paquete, contenedor)))
            llamadas["clases"].append("Clases_" + sufijo)
            enl = lineas_enlaces(modulo, paquete)
            if enl:
                subs.append(_sub("Enlaces_" + sufijo, enl))
                llamadas["enlaces"].append("Enlaces_" + sufijo)
            llamadas["ordenar"].append("Ordenar Sim({})".format(cadena(clave_paquete(modulo, paquete))))
        deps = ["DependerPaquete {}, {}, {}".format(
            cadena(contenedor), cadena(clave_paquete(modulo, a)), cadena(clave_paquete(modulo, b)))
            for a, b in datos.dependencias_de_paquetes(modulo)]
        if deps:
            subs.append(_sub("Dependencias_" + modulo.clave, deps))
            llamadas["dependencias"].append("Dependencias_" + modulo.clave)
        if cliente:
            llamadas["ordenar"].append("Ordenar Sim({})".format(cadena(contenedor)))
    cuerpo = apertura("PdOOM.cls_Model", "|Language=Java|Diagram=ClassDiagram", "|Language=Java", "ClassDiagrams")
    cuerpo += ['Registrar "modelo", modelo, diagrama']
    cuerpo += llamadas["clases"] + llamadas["enlaces"] + llamadas["dependencias"] + llamadas["ordenar"]
    return AYUDANTES.strip("\n") + "\n\n" + "\n\n".join(subs), cuerpo


def script_servidor():
    modulo = datos.servidor()
    ayudantes, cuerpo = armar([modulo], cliente=False)
    cuerpo += cierre(NOMBRE_SERVIDOR + ".oom")
    return script(
        "Diagrama de clases del servidor WS_CONDOR_JAVA_SOAP (Aerolíneas Cóndor)",
        ["Un paquete con su diagrama de clases por cada paquete Java de ec.edu.monster (sin pruebas),",
         "y el diagrama principal con los paquetes y sus dependencias. Clases leídas del código fuente."],
        CARPETA + "\\", NOMBRE_SERVIDOR, ayudantes, cuerpo)


def script_clientes():
    modulos = datos.clientes()
    ayudantes, cuerpo = armar(modulos, cliente=True)
    cuerpo += cierre(NOMBRE_CLIENTES + ".oom")
    return script(
        "Diagrama de clases de los clientes de Viajecitos SA",
        ["Un paquete por cliente (" + ", ".join(m.nombre for m in modulos) + "), con un subpaquete y su",
         "diagrama por cada capa MVC: controladores, servicios, repositorios, modelos clave y vistas.",
         "Clases leídas del código fuente; no incluye el código de wsimport ni los paquetes de pruebas."],
        CARPETA + "\\", NOMBRE_CLIENTES, ayudantes, cuerpo)


def generar():
    """Devuelve {ruta relativa a scripts/: texto VBScript} de los dos diagramas de clases."""
    return {
        CARPETA + "/" + NOMBRE_SERVIDOR + ".vbs": script_servidor(),
        CARPETA + "/" + NOMBRE_CLIENTES + ".vbs": script_clientes(),
    }
