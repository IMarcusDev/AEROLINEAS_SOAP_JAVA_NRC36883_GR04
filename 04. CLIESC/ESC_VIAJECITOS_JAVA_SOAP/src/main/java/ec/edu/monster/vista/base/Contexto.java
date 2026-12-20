package ec.edu.monster.vista.base;

import ec.edu.monster.AplicacionEscritorio;

// revisado y aprobado por Marcos Escobar
/** Lo que recibe cada pantalla: la aplicación (controladores y servicios), los diálogos, el ejecutor y el navegador. */
public final class Contexto {

    private final AplicacionEscritorio app;
    private final Dialogos dialogos;
    private final Ejecutor ejecutor;
    private final Navegador navegador;

    public Contexto(AplicacionEscritorio app, Dialogos dialogos, Ejecutor ejecutor, Navegador navegador) {
        this.app = app;
        this.dialogos = dialogos;
        this.ejecutor = ejecutor;
        this.navegador = navegador;
    }

    public AplicacionEscritorio getApp() {
        return app;
    }

    public Dialogos getDialogos() {
        return dialogos;
    }

    public Ejecutor getEjecutor() {
        return ejecutor;
    }

    public Navegador getNavegador() {
        return navegador;
    }
}
