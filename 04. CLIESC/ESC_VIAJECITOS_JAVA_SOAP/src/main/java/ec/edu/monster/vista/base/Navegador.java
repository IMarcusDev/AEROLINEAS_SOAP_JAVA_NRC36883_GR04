package ec.edu.monster.vista.base;

// revisado y aprobado por Marcos Escobar
/**
 * Lo que una pantalla puede pedirle a la ventana principal: cambiar de pantalla, exigir la sesión, bloquear la
 * navegación mientras procesa y refrescar la cabecera. PanelPrincipal lo implementa.
 */
public interface Navegador {

    /** Mensaje cuando la pantalla pedida todavía no está registrada. */
    String NO_DISPONIBLE = "Esta sección aún no está disponible";

    /** Muestra la pantalla; si no está registrada informa NO_DISPONIBLE y devuelve false. */
    boolean mostrar(String clave);

    /** Igual que mostrar, y la pantalla recibe el parámetro en Pantalla.alMostrar. */
    boolean mostrar(String clave, Object parametro);

    boolean registrada(String clave);

    /** Pantalla visible, por ejemplo para dejarle un mensaje después de navegar. */
    Pantalla getPantallaActual();

    /** Abre Iniciar sesión con el motivo como aviso; al iniciar la sesión ejecuta alIniciar. */
    void pedirSesion(String motivo, Runnable alIniciar);

    /** La sesión venció: se borra, se abre Iniciar sesión y, al volver a entrar, se regresa a la pantalla. */
    void sesionVencida(Pantalla origen);

    /** Llamado por Iniciar sesión y Registro: ejecuta la acción pendiente o vuelve a Inicio. */
    void sesionIniciada();

    /** Bloquea o desbloquea la barra lateral mientras una pantalla procesa. */
    void ocupado(boolean ocupado);

    boolean isOcupado();

    /** Refresca la cabecera: usuario y «Reserva vence en mm:ss». */
    void actualizarCabecera();
}
