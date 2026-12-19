package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.dto.LoginResponseDTO;
import ec.edu.monster.modelos.interfaces.UsuarioRepository;
import ec.edu.monster.modelos.repositorios.UsuarioImplRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.HashService;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Locale;

public final class LoginController {
    private static final UsuarioRepository USUARIOS = new UsuarioImplRepository();
    private static final String HASH_FICTICIO = "00000000000000000000000000000000:0000000000000000000000000000000000000000000000000000000000000000";

    private LoginController() {
    }

    public static void registrar(String cedula, String nombres, String correo, String usuario, String clave)
            throws SQLException, GeneralSecurityException {
        if (!Validaciones.cedulaValida(cedula)) {
            throw new ErrorNegocio("Cédula no válida");
        }

        nombres = Validaciones.texto(nombres, 120, "Nombres");
        correo = Validaciones.texto(correo, 150, "Correo").toLowerCase(Locale.ROOT);
        usuario = Validaciones.texto(usuario, 50, "Usuario").toLowerCase(Locale.ROOT);
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || !usuario.matches("[a-z0-9._-]{3,50}")) {
            throw new ErrorNegocio("Correo o usuario no válido");
        }
        if (clave == null || clave.length() < 8 || clave.length() > 128 || clave.isBlank()) {
            throw new ErrorNegocio("Ingrese una clave de 8 a 128 caracteres");
        }

        try {
            USUARIOS.registrar(cedula, nombres, correo, usuario, HashService.hash(clave));
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new ErrorNegocio("La cédula, el correo o el usuario ya existe");
            }
            throw e;
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Un usuario vacío responde igual que uno incorrecto (ECUD2).
    public static void login(String nombre, String clave, LoginResponseDTO respuesta)
            throws SQLException, GeneralSecurityException {
        nombre = nombre == null ? "" : nombre.strip().toLowerCase(Locale.ROOT);
        if (nombre.isEmpty() || nombre.length() > 50 || clave == null || clave.length() > 128) {
            throw new ErrorNegocio("Usuario o clave incorrectos");
        }

        Usuario usuario = USUARIOS.buscar(nombre);
        boolean correcta = HashService.coincide(clave, usuario == null ? HASH_FICTICIO : usuario.clave());
        if (usuario == null || !correcta) {
            throw new ErrorNegocio("Usuario o clave incorrectos");
        }

        respuesta.token = TokenService.crear(usuario);
        respuesta.usuario = usuario.usuario();
        respuesta.tipo = usuario.tipo();
        respuesta.mensaje = "Sesión iniciada";
    }
}
