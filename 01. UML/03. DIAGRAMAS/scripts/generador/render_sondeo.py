# revisado y aprobado por Marcos Escobar
"""Renderizador de 00_sondeo.vbs: prueba en PowerDesigner cada API que usarán los scripts.

Crea modelos desechables (casos de uso, actividad, secuencia, clases y arquitectura), prueba
cada colección de la nota L3, crea un enlace de cada tipo y escribe en Output «OK» o
«FALLA: <error>» por cada comprobación, además del sentido de cada flecha.
"""

from vbs_comun import cadena, script

NOMBRE = "00_sondeo"

AYUDANTES = r'''
' ---------------------------------------------------------------
' Ayudantes del sondeo
' ---------------------------------------------------------------
Dim gOk
gOk = 0

Sub Bien(texto)
   gOk = gOk + 1
   Output "   OK: " & texto
End Sub

Sub Mal(texto, detalle)
   gFallas = gFallas + 1
   Output "   FALLA: " & texto & ": " & detalle
End Sub

' Informa OK o FALLA según el error pendiente, y lo limpia.
Sub Comprobar(texto)
   If Err.Number <> 0 Then
      Mal texto, Err.Description & " (código " & Err.Number & ")"
      Err.Clear
   Else
      Bien texto
   End If
End Sub

Sub ComprobarValor(texto, valor)
   If Err.Number <> 0 Then
      Mal texto, Err.Description & " (código " & Err.Number & ")"
      Err.Clear
   ElseIf valor = True Then
      Bien texto
   Else
      Mal texto, "PowerDesigner respondió False"
   End If
End Sub

Function SondearModelo(clase, opciones, respaldo, nombre)
   Dim m
   Set m = Nothing
   Set SondearModelo = Nothing
   On Error Resume Next
   Set m = CreateModel(clase, opciones)
   If Err.Number <> 0 Or m Is Nothing Then
      Mal "CreateModel con " & opciones, DescribirError()
      Err.Clear
      gDiagramaPorDefecto = False
      If respaldo = "" Then
         Exit Function
      End If
      Set m = Nothing
      Set m = CreateModel(clase, respaldo)
      If Err.Number <> 0 Or m Is Nothing Then
         Mal "CreateModel con " & respaldo, DescribirError()
         Err.Clear
         Exit Function
      End If
      Bien "CreateModel con " & respaldo & " (respaldo)"
   Else
      gDiagramaPorDefecto = True
      Bien "CreateModel con " & opciones
   End If
   m.Name = nombre
   m.Code = Codigo(nombre)
   Comprobar "Name y Code del modelo"
   Set SondearModelo = m
End Function

Function SondearDiagramaInicial(m)
   Dim d
   Set d = Nothing
   Set SondearDiagramaInicial = Nothing
   On Error Resume Next
   Set d = m.DefaultDiagram
   If Err.Number <> 0 Or d Is Nothing Then
      Mal "DefaultDiagram (diagrama inicial del modelo)", DescribirError()
      Err.Clear
      Exit Function
   End If
   Bien "DefaultDiagram (diagrama inicial del modelo: " & NombreDe(d) & ")"
   Set SondearDiagramaInicial = d
End Function

Function NuevoEn(col, coleccion, nombre)
   Dim o, vacio
   Set o = Nothing
   Set NuevoEn = Nothing
   On Error Resume Next
   vacio = True
   vacio = (col Is Nothing)
   If vacio = True Then
      Err.Clear
      Mal coleccion & ".CreateNew()", "la colección no está disponible"
      Exit Function
   End If
   Set o = col.CreateNew()
   If Err.Number <> 0 Or o Is Nothing Then
      Mal coleccion & ".CreateNew()", DescribirError()
      Err.Clear
      Exit Function
   End If
   Bien coleccion & ".CreateNew()"
   If nombre <> "" Then
      o.Name = nombre
      o.Code = Codigo(nombre)
      Comprobar "Name y Code de «" & nombre & "»"
   End If
   Set NuevoEn = o
End Function

Function DibujarEn(diag, o, texto)
   Dim s, falta
   Set s = Nothing
   Set DibujarEn = Nothing
   On Error Resume Next
   falta = True
   falta = (diag Is Nothing Or o Is Nothing)
   If falta = True Then
      Err.Clear
      Mal "AttachObject de " & texto, "falta el diagrama o el objeto"
      Exit Function
   End If
   Set s = diag.AttachObject(o)
   If Err.Number <> 0 Or s Is Nothing Then
      Mal "AttachObject de " & texto, DescribirError()
      Err.Clear
      Exit Function
   End If
   Bien "AttachObject de " & texto
   Set DibujarEn = s
End Function

' Crea un enlace, lo dibuja con Enlazar e informa el sentido de la flecha.
Function EnlaceEn(col, coleccion, diag, origen, destino, so, sd)
   Dim e, s, falta
   Set e = Nothing
   Set s = Nothing
   Set EnlaceEn = Nothing
   On Error Resume Next
   Set e = NuevoEn(col, coleccion, "")
   falta = True
   falta = (e Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Function
   End If
   Set s = Enlazar(diag, e, origen, destino, so, sd)
   falta = True
   falta = (s Is Nothing)
   If falta = True Then
      Err.Clear
      Mal "AttachLinkObject de " & coleccion, "no se dibujó el enlace (ver la línea anterior)"
   Else
      Bien "AttachLinkObject de " & coleccion
   End If
   Select Case gUltimaDireccion
      Case "directa"
         Bien "Dirección de " & coleccion & ": directa (Object1 = origen, como dice la documentación)"
      Case "intercambiada"
         Bien "Dirección de " & coleccion & ": intercambiada (Object1 = destino, como en los .oom guardados)"
      Case "al revés"
         Mal "Dirección de " & coleccion, "la flecha quedó al revés aun después de intercambiar los extremos"
      Case Else
         Mal "Dirección de " & coleccion, "no se pudo comprobar (" & gUltimaDireccion & ")"
   End Select
   Set EnlaceEn = e
End Function

Sub GuardarSondeo(m, archivo)
   Dim falta, listo
   On Error Resume Next
   falta = True
   falta = (m Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   listo = AsegurarCarpeta(CARPETA_SALIDA & SUBCARPETA)
   If listo = True Then
      m.Save CARPETA_SALIDA & SUBCARPETA & archivo
      Comprobar "Save " & CARPETA_SALIDA & SUBCARPETA & archivo
   Else
      Mal "Save " & archivo, "no se pudo crear la carpeta " & CARPETA_SALIDA & SUBCARPETA
   End If
End Sub
'''


class _Bloque:
    """Acumula líneas VBScript del cuerpo de Principal."""

    def __init__(self):
        self.lineas = []

    def __call__(self, *lineas):
        self.lineas.extend(lineas)

    def coleccion(self, padre, nombre):
        self("Set col = Nothing", "Set col = {}.{}".format(padre, nombre),
             "Comprobar {}".format(cadena("leer la colección " + nombre)))

    def nuevo(self, var, padre, coleccion, nombre):
        self("Set {} = Nothing".format(var))
        self.coleccion(padre, coleccion)
        self("Set {} = NuevoEn(col, {}, {})".format(var, cadena(coleccion), cadena(nombre)))

    def dibujar(self, sym, var, texto):
        self("Set {} = Nothing".format(sym), "Set {} = DibujarEn(d, {}, {})".format(sym, var, cadena(texto)))

    def enlace(self, var, padre, coleccion, origen, destino, so, sd):
        self("Set {} = Nothing".format(var))
        self.coleccion(padre, coleccion)
        self("Set {} = EnlaceEn(col, {}, d, {}, {}, {}, {})".format(
            var, cadena(coleccion), origen, destino, so, sd))

    def asignar(self, var, atributo, valor, objeto=False):
        prefijo = "Set " if objeto else ""
        self("{}{}.{} = {}".format(prefijo, var, atributo, valor),
             "Comprobar {}".format(cadena("{}.{}".format(var, atributo))))

    def tiene(self, var, atributo):
        self("hay = False", 'hay = {}.HasAttribute("{}")'.format(var, atributo),
             "ComprobarValor {}, hay".format(cadena('{}.HasAttribute("{}")'.format(var, atributo))))

    def modelo(self, titulo, clase, opciones, respaldo, nombre, coleccion_diagrama):
        self('Paso {}'.format(cadena(titulo)),
             "Set d = Nothing",
             "Set m = Nothing",
             "Set m = SondearModelo({}, {}, {}, {})".format(clase, cadena(opciones), cadena(respaldo), cadena(nombre)),
             "Set d = SondearDiagramaInicial(m)")
        self.nuevo("d2", "m", coleccion_diagrama, nombre + "_nuevo")
        self("If d Is Nothing Then", "   Set d = d2", "End If")

    def cerrar(self, archivo):
        self("Ordenar d", "GuardarSondeo m, {}".format(cadena(archivo)), "")


def _cuerpo():
    b = _Bloque()
    b("On Error Resume Next",
      'Output "Sondeo de la API de PowerDesigner para los scripts de Viajecitos SA."',
      'Output "Cada comprobación escribe OK o FALLA. Copie todo este texto si algo falla."',
      "")

    # 1. Casos de uso
    b.modelo("1. Casos de uso", "PdOOM.cls_Model", "|Language=Java|Diagram=UseCaseDiagram", "|Language=Java",
             "sondeo_casos_uso", "UseCaseDiagrams")
    b.nuevo("act", "m", "Actors", "Actor de prueba")
    b.nuevo("cu1", "m", "UseCases", "Caso base")
    b.nuevo("cu2", "m", "UseCases", "Caso incluido")
    b.nuevo("act2", "m", "Actors", "Actor hijo")
    b.dibujar("sAct", "act", "un actor")
    b.dibujar("sCu1", "cu1", "un caso de uso")
    b.dibujar("sCu2", "cu2", "otro caso de uso")
    b.dibujar("sAct2", "act2", "otro actor")
    b("Set p = Nothing", "Set p = NewPoint(-6000, 3000)", 'Comprobar "NewPoint(x, y)"',
      "Set sAct.Position = p", "If Err.Number <> 0 Then", "   Err.Clear", "   sAct.Position = p", "End If",
      'Comprobar "símbolo.Position = NewPoint(...)"')
    b.enlace("asoc", "m", "UseCaseAssociations", "act", "cu1", "sAct", "sCu1")
    b.enlace("dep", "m", "Dependencies", "cu1", "cu2", "sCu1", "sCu2")
    b.tiene("dep", "Stereotype")
    b.asignar("dep", "Stereotype", '"include"')
    b("Aviso \"Generalizations no está en L3; se prueba para la herencia Cliente -> Visitante.\"")
    b.enlace("gen", "m", "Generalizations", "act2", "act", "sAct2", "sAct")
    b.cerrar("sondeo_casos_uso.oom")

    # 2. Actividad
    b.modelo("2. Actividad", "PdOOM.cls_Model", "|Language=Java|Diagram=ActivityDiagram", "|Language=Java",
             "sondeo_actividad", "ActivityDiagrams")
    b.nuevo("ini", "m", "Starts", "")
    b.nuevo("acti", "m", "Activities", "Actividad de prueba")
    b.nuevo("dec", "m", "Decisions", "")
    b.nuevo("fin", "m", "Ends", "")
    b.nuevo("ou", "m", "OrganizationUnits", "Carril de prueba")
    b.dibujar("sOu", "ou", "una unidad organizativa (carril)")
    b.dibujar("sIni", "ini", "el inicio")
    b.dibujar("sActi", "acti", "una actividad")
    b.dibujar("sDec", "dec", "una decisión")
    b.dibujar("sFin", "fin", "el final")
    b.tiene("acti", "OrganizationUnit")
    b.asignar("acti", "OrganizationUnit", "ou", objeto=True)
    b.enlace("f1", "m", "Flows", "ini", "acti", "sIni", "sActi")
    b.enlace("f2", "m", "Flows", "acti", "dec", "sActi", "sDec")
    b.enlace("f3", "m", "Flows", "dec", "fin", "sDec", "sFin")
    b.tiene("f3", "ConditionAlias")
    b.asignar("f3", "ConditionAlias", '"Datos válidos"')
    b.cerrar("sondeo_actividad.oom")

    # 3. Secuencia
    b.modelo("3. Secuencia", "PdOOM.cls_Model", "|Language=Java|Diagram=SequenceDiagram", "|Language=Java",
             "sondeo_secuencia", "SequenceDiagrams")
    b.nuevo("sa", "m", "Actors", "Cliente de prueba")
    b("Aviso \"La colección Objects de UMLObject no está verificada en L3.\"")
    b.nuevo("so", "m", "Objects", "Servidor de prueba")
    b.dibujar("sSa", "sa", "un actor en la secuencia")
    b.dibujar("sSo", "so", "un objeto (línea de vida)")
    b.enlace("msg1", "m", "Messages", "sa", "so", "sSa", "sSo")
    b.enlace("msg2", "m", "Messages", "so", "sa", "sSo", "sSa")
    b.tiene("msg2", "ControlFlow")
    b.asignar("msg2", "ControlFlow", '"R"')
    b("Set fr = Nothing")
    b.coleccion("d", "InteractionFragments")
    b('Set fr = NuevoEn(col, "InteractionFragments (del diagrama)", "")')
    b("If fr Is Nothing Then")
    b.lineas.extend("   " + linea for linea in _lineas_coleccion("m", "InteractionFragments"))
    b('   Set fr = NuevoEn(col, "InteractionFragments (del modelo)", "")', "End If")
    b.tiene("fr", "FragmentType")
    b.asignar("fr", "FragmentType", '"alt"')
    b("Set regs = Nothing", "Set regs = fr.Regions", 'Comprobar "fr.Regions"')
    b.tiene("fr", "Condition")
    b.asignar("fr", "Condition", '"Datos válidos"')
    b.dibujar("sFr", "fr", "un fragmento de interacción")
    b.cerrar("sondeo_secuencia.oom")

    # 4. Clases
    b.modelo("4. Clases", "PdOOM.cls_Model", "|Language=Java|Diagram=ClassDiagram", "|Language=Java",
             "sondeo_clases", "ClassDiagrams")
    b.nuevo("paq", "m", "Packages", "paquete_prueba")
    b.nuevo("c1", "m", "Classes", "ClasePrueba")
    b.nuevo("c2", "m", "Classes", "OtraClase")
    b.nuevo("i1", "m", "Interfaces", "InterfazPrueba")
    b.nuevo("atr", "c1", "Attributes", "nombre")
    b.asignar("atr", "DataType", '"String"')
    b.nuevo("op", "c1", "Operations", "calcular")
    b.asignar("op", "ReturnType", '"int"')
    b.nuevo("par", "op", "Parameters", "valor")
    b.asignar("par", "DataType", '"int"')
    b.dibujar("sPaq", "paq", "un paquete")
    b.dibujar("sC1", "c1", "una clase")
    b.dibujar("sC2", "c2", "otra clase")
    b.dibujar("sI1", "i1", "una interfaz")
    b.enlace("aso", "m", "Associations", "c1", "c2", "sC1", "sC2")
    b.asignar("aso", "RoleAMultiplicity", '"1"')
    b.asignar("aso", "RoleBMultiplicity", '"0..*"')
    b.enlace("rea", "m", "Realizations", "c1", "i1", "sC1", "sI1")
    b.enlace("dcl", "m", "Dependencies", "c2", "c1", "sC2", "sC1")
    b.cerrar("sondeo_clases.oom")

    # 5. Arquitectura (EAM)
    b.modelo("5. Arquitectura (EAM)", "PdEAM.cls_Model", "|Diagram=ApplicationArchitectureDiagram", "",
             "sondeo_arquitectura", "ApplicationArchitectureDiagrams")
    b.nuevo("area", "m", "ArchitectureAreas", "Área de prueba")
    b.nuevo("app1", "m", "EnterpriseApplications", "Aplicación cliente")
    b.nuevo("app2", "m", "EnterpriseApplications", "Aplicación servidor")
    b.nuevo("srv", "m", "ApplicationServices", "Servicio de prueba")
    b.nuevo("cmp", "m", "Components", "Componente de prueba")
    b.nuevo("frm", "m", "Forms", "Formulario de prueba")
    b.dibujar("sArea", "area", "un área de arquitectura")
    b.dibujar("sApp1", "app1", "una aplicación")
    b.dibujar("sApp2", "app2", "otra aplicación")
    b.dibujar("sSrv", "srv", "un servicio de aplicación")
    b.dibujar("sCmp", "cmp", "un componente")
    b.dibujar("sFrm", "frm", "un formulario")
    b.enlace("lnk", "m", "ApplicationLinks", "app1", "app2", "sApp1", "sApp2")
    b.cerrar("sondeo_arquitectura.eam")

    b('Output "------------------------------------------------------------"',
      'Output "Sondeo terminado: " & gOk & " OK y " & gFallas & " FALLA."',
      'Output "Si hay alguna FALLA, copie todo el texto de la ventana Output y envíelo."',
      'Output "Los modelos de prueba quedaron en " & CARPETA_SALIDA & SUBCARPETA & "; puede cerrarlos sin guardar."')
    return b.lineas


def _lineas_coleccion(padre, nombre):
    b = _Bloque()
    b.coleccion(padre, nombre)
    return b.lineas


def generar():
    texto = script(
        "Sondeo de la API de PowerDesigner 16.5 (ejecútelo antes que los demás scripts)",
        ["Crea modelos de prueba y comprueba cada colección y cada tipo de enlace que usan los scripts."],
        "sondeo\\", "sondeo", AYUDANTES, _cuerpo())
    return {NOMBRE + ".vbs": texto}
