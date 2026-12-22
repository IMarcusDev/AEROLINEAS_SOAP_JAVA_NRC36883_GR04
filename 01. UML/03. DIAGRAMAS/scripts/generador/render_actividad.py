# revisado y aprobado por Marcos Escobar
"""Renderizador de los diagramas de actividad (uno por caso de uso).

Cada diagrama tiene un carril (OrganizationUnit) por participante, un inicio, las actividades, las
decisiones con la condición de cada salida en ConditionAlias y uno o más finales, como el modelo de
referencia DA_Iniciar_Sesion.oom. Solo usa colecciones y miembros de la nota L3.
"""

import datos_actividad as datos
import datos_casos_uso
from vbs_comun import apertura, cadena, cierre, codigo, script

CARPETA = "02_actividad"

# Todo lo que usa este renderizador está en la nota L3 (test_generar.API_L3).
API_EXTRA = set()
CONSTANTES_EXTRA = set()

CREADORES = {
    "inicio": "NuevoInicio",
    "actividad": "NuevaActividad",
    "decision": "NuevaDecision",
    "fin": "NuevoFin",
}

AYUDANTES = r'''
' ---------------------------------------------------------------
' Ayudantes de actividad
' ---------------------------------------------------------------
' Carril (unidad organizativa) de un participante del caso de uso.
Sub NuevoCarril(nombre)
   Dim col, o
   Paso "Carril «" & nombre & "»"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.OrganizationUnits
   Revisar "leer la colección OrganizationUnits"
   Set o = Crear(col, nombre)
   Registrar "carril:" & nombre, o, Mostrar(diagrama, o)
End Sub

' Pone el objeto en su carril con OrganizationUnit (verificado para Activity en L3). Si el
' objeto no tiene esa propiedad, se avisa solo en las actividades; los inicios, decisiones y
' finales quedan en el carril donde se ubique su símbolo.
Sub AsignarCarril(o, carril, avisar)
   Dim ou, falta, hay
   On Error Resume Next
   Set ou = Nothing
   Set ou = Obj("carril:" & carril)
   falta = True
   falta = (o Is Nothing Or ou Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   hay = False
   hay = o.HasAttribute("OrganizationUnit")
   If Err.Number <> 0 Then
      hay = False
      Err.Clear
   End If
   If hay = True Then
      Set o.OrganizationUnit = ou
      Revisar "poner «" & NombreDe(o) & "» en el carril «" & carril & "»"
   ElseIf avisar = True Then
      Aviso "«" & NombreDe(o) & "» no tiene OrganizationUnit; muévalo a mano al carril «" & carril & "»."
   End If
End Sub

' Asigna el carril, dibuja el nodo y lo registra con su clave para unirlo después.
Sub UbicarNodo(clave, o, carril, avisar)
   On Error Resume Next
   AsignarCarril o, carril, avisar
   Registrar clave, o, Mostrar(diagrama, o)
End Sub

Sub NuevoInicio(clave, nombre, carril)
   Dim col, o
   Paso "Inicio «" & nombre & "» (" & carril & ")"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.Starts
   Revisar "leer la colección Starts"
   Set o = Crear(col, nombre)
   UbicarNodo clave, o, carril, False
End Sub

Sub NuevaActividad(clave, nombre, carril)
   Dim col, o
   Paso "Actividad «" & nombre & "» (" & carril & ")"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.Activities
   Revisar "leer la colección Activities"
   Set o = Crear(col, nombre)
   UbicarNodo clave, o, carril, True
End Sub

Sub NuevaDecision(clave, nombre, carril)
   Dim col, o
   Paso "Decisión «" & nombre & "» (" & carril & ")"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.Decisions
   Revisar "leer la colección Decisions"
   Set o = Crear(col, nombre)
   UbicarNodo clave, o, carril, False
End Sub

Sub NuevoFin(clave, nombre, carril)
   Dim col, o
   Paso "Final «" & nombre & "» (" & carril & ")"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.Ends
   Revisar "leer la colección Ends"
   Set o = Crear(col, nombre)
   UbicarNodo clave, o, carril, False
End Sub

' Flujo entre dos nodos (ActivityFlow); la condición de una salida de decisión va en ConditionAlias.
Sub Fluir(origen, destino, condicion)
   Dim col, f, hay
   Paso "Flujo «" & NombreDe(Obj(origen)) & "» -> «" & NombreDe(Obj(destino)) & "»"
   On Error Resume Next
   Set col = Nothing
   Set f = Nothing
   Set col = modelo.Flows
   Revisar "leer la colección Flows"
   Set f = Crear(col, "")
   hay = False
   hay = Not (f Is Nothing)
   If hay = True And condicion <> "" Then
      f.ConditionAlias = condicion
      Revisar "poner la condición «" & condicion & "»"
   End If
   Enlazar diagrama, f, Obj(origen), Obj(destino), Sim(origen), Sim(destino)
End Sub
'''


def nombre_archivo(nombre_caso):
    return "DA_" + codigo(nombre_caso)


def _cuerpo(d, nombre):
    cuerpo = apertura("PdOOM.cls_Model", "|Language=Java|Diagram=ActivityDiagram", "|Language=Java",
                      "ActivityDiagrams")
    cuerpo += ["NuevoCarril " + cadena(c) for c in d.carriles]
    cuerpo += ["{} {}, {}, {}".format(CREADORES[n.tipo], cadena(n.id), cadena(n.texto), cadena(n.carril))
               for n in d.nodos]
    cuerpo += ["Fluir {}, {}, {}".format(cadena(f.origen), cadena(f.destino), cadena(f.condicion))
               for f in d.flujos]
    cuerpo += cierre(nombre + ".oom")
    return cuerpo


def script_caso(nombre_caso):
    c = datos_casos_uso.caso(nombre_caso)
    d = datos.diagrama(nombre_caso)
    nombre = nombre_archivo(nombre_caso)
    if c.identificador:
        origen = "{} ({}), flujo básico y flujos alternativos del ECUD".format(c.identificador, c.rqf)
    else:
        origen = "carrito, tomado de CarritoController, CarritoWebService, CompraWebService y CLAUDE.md"
    return script(
        "Diagrama de actividad «{}»".format(nombre_caso),
        ["Origen: " + origen + ".", "Carriles: " + ", ".join(d.carriles) + "."],
        CARPETA + "\\", nombre, AYUDANTES, _cuerpo(d, nombre))


def generar():
    """Devuelve {ruta relativa a scripts/: texto VBScript} de los 24 diagramas de actividad."""
    return {CARPETA + "/" + nombre_archivo(c.nombre) + ".vbs": script_caso(c.nombre)
            for c in datos_casos_uso.casos_principales()}
