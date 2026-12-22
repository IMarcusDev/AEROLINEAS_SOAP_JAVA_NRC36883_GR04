# revisado y aprobado por Marcos Escobar
"""Bloque VBScript común y utilidades para armar scripts de PowerDesigner 16.5.

Cada script generado es autónomo: lleva la cabecera, la biblioteca común, los ayudantes del
tipo de diagrama y el procedimiento Principal. Solo usa las APIs verificadas en la nota L3 de
`odd/tasks/diagramas-powerdesigner.md`; las que no están verificadas (DefaultDiagram,
Generalizations) se llaman siempre con manejo de errores y un mensaje claro en Output.
"""

import unicodedata
from pathlib import Path

CARPETA_SALIDA_POR_DEFECTO = "C:\\Viajecitos\\diagramas\\"
FIRMA_VBS = "' revisado y aprobado por Marcos Escobar"


def codigo(nombre):
    """Igual que la función Codigo del VBScript: ASCII, sin tildes y con _ en lugar de espacios."""
    sin_tildes = unicodedata.normalize("NFKD", nombre).encode("ascii", "ignore").decode("ascii")
    resultado = []
    for c in sin_tildes:
        if c in " -":
            resultado.append("_")
        elif c.isalnum() or c == "_":
            resultado.append(c)
    return "".join(resultado)


def cadena(texto):
    """Literal de cadena VBScript."""
    return '"' + texto.replace('"', '""') + '"'


BIBLIOTECA = r'''
' ---------------------------------------------------------------
' Biblioteca común (es la misma en todos los scripts generados)
' ---------------------------------------------------------------
Dim modelo, diagrama, gFallas, gPasos, gObjetos, gSimbolos, gDiagramaPorDefecto, gUltimaDireccion
Set modelo = Nothing
Set diagrama = Nothing
gFallas = 0
gPasos = 0
gDiagramaPorDefecto = False
gUltimaDireccion = ""
Set gObjetos = CreateObject("Scripting.Dictionary")
Set gSimbolos = CreateObject("Scripting.Dictionary")

' Escribe un paso numerado en la ventana Output.
Sub Paso(texto)
   gPasos = gPasos + 1
   Output "[" & gPasos & "] " & texto
End Sub

Sub Aviso(texto)
   Output "   Aviso: " & texto
End Sub

Sub Falla(paso, descripcion)
   gFallas = gFallas + 1
   Output "   FALLA al " & paso & ": " & descripcion
End Sub

' Informa el error pendiente (si lo hay) y lo limpia para que el script continúe.
Sub Revisar(paso)
   If Err.Number <> 0 Then
      Falla paso, Err.Description & " (código " & Err.Number & ")"
      Err.Clear
   End If
End Sub

Function DescribirError()
   If Err.Number <> 0 Then
      DescribirError = Err.Description & " (código " & Err.Number & ")"
   Else
      DescribirError = "PowerDesigner no devolvió el objeto"
   End If
End Function

' Código ASCII de un nombre: sin tildes, sin signos y con _ en lugar de espacios.
Function Codigo(nombre)
   Dim s, i, c, r
   s = nombre
   s = Replace(s, ChrW(225), "a")
   s = Replace(s, ChrW(233), "e")
   s = Replace(s, ChrW(237), "i")
   s = Replace(s, ChrW(243), "o")
   s = Replace(s, ChrW(250), "u")
   s = Replace(s, ChrW(252), "u")
   s = Replace(s, ChrW(241), "n")
   s = Replace(s, ChrW(193), "A")
   s = Replace(s, ChrW(201), "E")
   s = Replace(s, ChrW(205), "I")
   s = Replace(s, ChrW(211), "O")
   s = Replace(s, ChrW(218), "U")
   s = Replace(s, ChrW(220), "U")
   s = Replace(s, ChrW(209), "N")
   r = ""
   For i = 1 To Len(s)
      c = Mid(s, i, 1)
      If c = " " Or c = "-" Then
         r = r & "_"
      ElseIf (c >= "a" And c <= "z") Or (c >= "A" And c <= "Z") Or (c >= "0" And c <= "9") Or c = "_" Then
         r = r & c
      End If
   Next
   Codigo = r
End Function

Function NombreDe(obj)
   Dim n
   n = "(sin nombre)"
   On Error Resume Next
   n = obj.Name
   Err.Clear
   NombreDe = n
End Function

' Crea la carpeta (y sus carpetas padre) si no existe. Devuelve True si existe al final.
Function AsegurarCarpeta(ruta)
   Dim fso, carpeta, padre, existe
   AsegurarCarpeta = False
   On Error Resume Next
   Set fso = Nothing
   Set fso = CreateObject("Scripting.FileSystemObject")
   If Err.Number <> 0 Then
      Falla "abrir Scripting.FileSystemObject", Err.Description
      Err.Clear
      Exit Function
   End If
   carpeta = ruta
   If Right(carpeta, 1) = "\" Then
      carpeta = Left(carpeta, Len(carpeta) - 1)
   End If
   existe = False
   existe = fso.FolderExists(carpeta)
   If existe = True Then
      AsegurarCarpeta = True
      Exit Function
   End If
   padre = ""
   padre = fso.GetParentFolderName(carpeta)
   If padre <> "" Then
      existe = False
      existe = fso.FolderExists(padre)
      If existe = False Then
         existe = AsegurarCarpeta(padre)
         If existe = False Then
            Exit Function
         End If
      End If
   End If
   fso.CreateFolder carpeta
   If Err.Number <> 0 Then
      Falla "crear la carpeta " & carpeta, Err.Description
      Err.Clear
      Exit Function
   End If
   AsegurarCarpeta = True
End Function

' Crea el modelo. Si PowerDesigner no acepta el tipo de diagrama en las opciones, lo intenta
' con las opciones de respaldo y el diagrama se crea después con CreateNew.
Function CrearModelo(clase, opciones, respaldo, nombre)
   Dim m
   Set m = Nothing
   Set CrearModelo = Nothing
   gDiagramaPorDefecto = False
   On Error Resume Next
   Set m = CreateModel(clase, opciones)
   If Err.Number <> 0 Then
      Aviso "CreateModel no aceptó las opciones " & opciones & " (" & Err.Description & "); se intenta con " & respaldo & "."
      Err.Clear
      Set m = Nothing
   Else
      gDiagramaPorDefecto = True
   End If
   If m Is Nothing Then
      gDiagramaPorDefecto = False
      Set m = CreateModel(clase, respaldo)
      Revisar "crear el modelo con las opciones " & respaldo
   End If
   If m Is Nothing Then
      Falla "crear el modelo " & nombre, "PowerDesigner no devolvió el modelo"
      Exit Function
   End If
   m.Name = nombre
   m.Code = Codigo(nombre)
   Revisar "nombrar el modelo " & nombre
   Set CrearModelo = m
End Function

' Diagrama que CreateModel creó con el modelo. Si no se puede leer, devuelve Nothing y el
' script crea uno nuevo con CreateNew (API sin verificar en L3: DefaultDiagram).
Function DiagramaPrincipal(m, nombre)
   Dim d
   Set d = Nothing
   Set DiagramaPrincipal = Nothing
   If gDiagramaPorDefecto = False Then
      Exit Function
   End If
   On Error Resume Next
   Set d = m.DefaultDiagram
   If Err.Number <> 0 Then
      Aviso "No se pudo leer el diagrama inicial (" & Err.Description & "); se creará uno nuevo."
      Err.Clear
      Exit Function
   End If
   If d Is Nothing Then
      Exit Function
   End If
   d.Name = nombre
   d.Code = Codigo(nombre)
   Revisar "nombrar el diagrama"
   Set DiagramaPrincipal = d
End Function

' Crea un objeto en la colección y le pone el nombre y el código. Con nombre vacío deja el
' nombre que asigna PowerDesigner (por ejemplo, Dependency_1).
Function Crear(coleccion, nombre)
   Dim o, vacio
   Set o = Nothing
   Set Crear = Nothing
   On Error Resume Next
   vacio = True
   vacio = (coleccion Is Nothing)
   If vacio = True Then
      Falla "crear «" & nombre & "»", "la colección no está disponible"
      Err.Clear
      Exit Function
   End If
   Set o = coleccion.CreateNew()
   If Err.Number <> 0 Or o Is Nothing Then
      Falla "crear «" & nombre & "»", DescribirError()
      Err.Clear
      Set o = Nothing
      Exit Function
   End If
   If nombre <> "" Then
      o.Name = nombre
      o.Code = Codigo(nombre)
      Revisar "nombrar «" & nombre & "»"
   End If
   Set Crear = o
End Function

' Dibuja el objeto en el diagrama y devuelve su símbolo (Nothing si falla).
Function Mostrar(diag, obj)
   Dim s, falta
   Set s = Nothing
   Set Mostrar = Nothing
   On Error Resume Next
   falta = True
   falta = (diag Is Nothing Or obj Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Function
   End If
   Set s = diag.AttachObject(obj)
   If Err.Number <> 0 Or s Is Nothing Then
      Falla "mostrar «" & NombreDe(obj) & "» en el diagrama", DescribirError()
      Err.Clear
      Exit Function
   End If
   Set Mostrar = s
End Function

Function MismoObjeto(a, b)
   Dim igual
   MismoObjeto = False
   On Error Resume Next
   igual = False
   igual = (a Is b)
   If igual = False Then
      Err.Clear
      igual = (a.Name = b.Name And a.Code = b.Code)
   End If
   If Err.Number <> 0 Then
      igual = False
      Err.Clear
   End If
   MismoObjeto = igual
End Function

' Une el enlace con sus extremos y lo dibuja. Según la documentación Object1 es el origen,
' pero los .oom guardados por PowerDesigner tienen Object1 = destino (nota L3). Por eso, después
' de dibujar, revisa de qué símbolo sale la flecha y, si quedó al revés, intercambia los extremos.
' gUltimaDireccion queda en directa, intercambiada, al revés o sin comprobar.
Function Enlazar(diag, enlace, origen, destino, symOrigen, symDestino)
   Dim s, fuente, texto, falta, correcta
   Set s = Nothing
   Set Enlazar = Nothing
   gUltimaDireccion = "sin comprobar"
   On Error Resume Next
   falta = True
   falta = (enlace Is Nothing Or origen Is Nothing Or destino Is Nothing)
   If falta = True Then
      Err.Clear
      Falla "enlazar", "falta el enlace o uno de sus extremos"
      Exit Function
   End If
   texto = "«" & NombreDe(origen) & "» -> «" & NombreDe(destino) & "»"
   Set enlace.Object1 = origen
   Set enlace.Object2 = destino
   If Err.Number <> 0 Then
      Falla "unir los extremos de " & texto, Err.Description
      Err.Clear
      Exit Function
   End If
   falta = True
   falta = (diag Is Nothing Or symOrigen Is Nothing Or symDestino Is Nothing)
   If falta = True Then
      Err.Clear
      Aviso "El enlace " & texto & " quedó en el modelo, pero no se dibujó porque falta un símbolo."
      Exit Function
   End If
   Set s = diag.AttachLinkObject(enlace, symOrigen, symDestino)
   If Err.Number <> 0 Or s Is Nothing Then
      Falla "dibujar el enlace " & texto, DescribirError()
      Err.Clear
      Exit Function
   End If
   Set fuente = Nothing
   Set fuente = s.SourceSymbol.Object
   If Err.Number <> 0 Then
      Aviso "No se pudo comprobar la dirección de " & texto & " (" & Err.Description & ")."
      Err.Clear
      Set Enlazar = s
      Exit Function
   End If
   correcta = MismoObjeto(fuente, origen)
   If correcta = True Then
      gUltimaDireccion = "directa"
   Else
      Set enlace.Object1 = destino
      Set enlace.Object2 = origen
      Set fuente = Nothing
      Set fuente = s.SourceSymbol.Object
      If Err.Number <> 0 Then
         Falla "intercambiar los extremos de " & texto, Err.Description
         Err.Clear
         gUltimaDireccion = "al revés"
      Else
         correcta = MismoObjeto(fuente, origen)
         If correcta = True Then
            gUltimaDireccion = "intercambiada"
         Else
            gUltimaDireccion = "al revés"
            Falla "orientar " & texto, "la flecha sigue saliendo de «" & NombreDe(fuente) & "»"
         End If
      End If
   End If
   Set Enlazar = s
End Function

' Registro de objetos y símbolos por nombre, para enlazarlos después.
Sub Registrar(clave, obj, sym)
   If gObjetos.Exists(clave) Then
      gObjetos.Remove clave
      gSimbolos.Remove clave
   End If
   gObjetos.Add clave, obj
   gSimbolos.Add clave, sym
End Sub

Function Obj(clave)
   Set Obj = Nothing
   If gObjetos.Exists(clave) Then
      Set Obj = gObjetos.Item(clave)
   End If
End Function

Function Sim(clave)
   Set Sim = Nothing
   If gSimbolos.Exists(clave) Then
      Set Sim = gSimbolos.Item(clave)
   End If
End Function

Sub Ordenar(diag)
   Dim falta
   On Error Resume Next
   falta = True
   falta = (diag Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Paso "Ordenar el diagrama (AutoLayoutWithOptions 2)"
   diag.AutoLayoutWithOptions 2
   Revisar "ordenar el diagrama"
End Sub

Sub Resumen(ruta)
   Output "------------------------------------------------------------"
   If gFallas = 0 Then
      Output "Listo: " & NOMBRE_MODELO & " se generó sin fallas y se guardó en " & ruta
   Else
      Output "Terminado con " & gFallas & " falla(s). Revise las líneas FALLA de arriba. Modelo: " & ruta
   End If
End Sub
'''


def cabecera(titulo, descripcion, subcarpeta, nombre_modelo):
    lineas = [
        FIRMA_VBS,
        "' ============================================================",
        "' " + titulo,
    ]
    lineas += ["' " + d for d in descripcion]
    lineas += [
        "' Generado por generador/generar.py; no edite este archivo, cambie los datos y vuelva a generar.",
        "' Uso: PowerDesigner 16.5 > Tools > Execute Commands > Edit/Run Script (Ctrl+Shift+X),",
        "' abra este archivo y presione Run. Los mensajes aparecen en la ventana Output.",
        "' ============================================================",
        "",
        "' Cambie esta carpeta si quiere guardar los modelos en otro lugar (debe terminar en \\).",
        "Const CARPETA_SALIDA = " + cadena(CARPETA_SALIDA_POR_DEFECTO),
        "Const SUBCARPETA = " + cadena(subcarpeta),
        "Const NOMBRE_MODELO = " + cadena(nombre_modelo),
        "",
        "InteractiveMode = im_Batch",
        "ValidationMode = True",
    ]
    return "\n".join(lineas)


def apertura(clase, opciones, respaldo, coleccion_diagrama):
    """Inicio de Principal: crea el modelo y obtiene el diagrama (o lo crea con CreateNew)."""
    return [
        "On Error Resume Next",
        'Paso "Crear el modelo " & NOMBRE_MODELO',
        "Set modelo = CrearModelo({}, {}, {}, NOMBRE_MODELO)".format(clase, cadena(opciones), cadena(respaldo)),
        'Revisar "crear el modelo"',
        "If modelo Is Nothing Then",
        '   Output "No se pudo crear el modelo; el script se detiene."',
        "   Exit Sub",
        "End If",
        "Set diagrama = DiagramaPrincipal(modelo, NOMBRE_MODELO)",
        "If diagrama Is Nothing Then",
        "   Set diagrama = Crear(modelo.{}, NOMBRE_MODELO)".format(coleccion_diagrama),
        '   Revisar "crear el diagrama"',
        "End If",
        "If diagrama Is Nothing Then",
        '   Output "No se pudo obtener el diagrama; el script se detiene."',
        "   Exit Sub",
        "End If",
    ]


def cierre(nombre_archivo):
    """Final de Principal: ordena, guarda en CARPETA_SALIDA\\SUBCARPETA y escribe el resumen."""
    return [
        "Ordenar diagrama",
        'Paso "Guardar el modelo"',
        "If AsegurarCarpeta(CARPETA_SALIDA & SUBCARPETA) Then",
        "   modelo.Save CARPETA_SALIDA & SUBCARPETA & {}".format(cadena(nombre_archivo)),
        '   Revisar "guardar el modelo"',
        "End If",
        "Resumen CARPETA_SALIDA & SUBCARPETA & {}".format(cadena(nombre_archivo)),
    ]


def script(titulo, descripcion, subcarpeta, nombre_modelo, ayudantes, cuerpo):
    """Arma un script completo: cabecera, biblioteca, ayudantes y Sub Principal()."""
    partes = [
        cabecera(titulo, descripcion, subcarpeta, nombre_modelo),
        BIBLIOTECA.strip("\n"),
    ]
    if ayudantes:
        partes.append(ayudantes.strip("\n"))
    principal = ["Sub Principal()"] + ["   " + linea if linea else "" for linea in cuerpo] + ["End Sub"]
    partes.append("\n".join(principal))
    partes.append("Principal")
    return "\n\n".join(partes) + "\n"


def escribir_vbs(ruta, texto, codificacion="utf-16"):
    """Escribe el script con fin de línea CRLF.

    utf-16: UTF-16 LE con BOM (el motor VBScript de Windows lo reconoce como Unicode).
    cp1252: ANSI de Windows, por si el editor de PowerDesigner no lee Unicode.
    """
    ruta = Path(ruta)
    ruta.parent.mkdir(parents=True, exist_ok=True)
    contenido = texto.replace("\r\n", "\n").replace("\n", "\r\n")
    if codificacion == "utf-16":
        datos = b"\xff\xfe" + contenido.encode("utf-16-le")
    elif codificacion == "cp1252":
        datos = contenido.encode("cp1252")
    else:
        raise ValueError("Codificación no admitida: " + codificacion)
    ruta.write_bytes(datos)


def leer_vbs(ruta):
    """Lee un script generado en cualquiera de las dos codificaciones."""
    datos = Path(ruta).read_bytes()
    if datos.startswith(b"\xff\xfe"):
        return datos[2:].decode("utf-16-le")
    return datos.decode("cp1252")
