package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.Usuario;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TokenService {
    private static final ConcurrentHashMap<String, Sesion> SESIONES = new ConcurrentHashMap<>();

    private TokenService() {
    }

    public static String crear(Usuario usuario) {
        Instant ahora = Instant.now();
        SESIONES.values().removeIf(sesion -> !sesion.vencimiento().isAfter(ahora));
        String token = UUID.randomUUID().toString();
        SESIONES.put(token, new Sesion(usuario.id(), usuario.usuario(), usuario.tipo(), ahora.plusSeconds(900)));
        return token;
    }

    public static Sesion validar(String token) {
        if (token == null) {
            throw new ErrorNegocio("Sesión inválida o vencida");
        }

        Instant ahora = Instant.now();
        Sesion sesion = SESIONES.computeIfPresent(token, (clave, anterior) -> {
            if (!anterior.vencimiento().isAfter(ahora)) {
                return null;
            }
            return new Sesion(anterior.idUsuario(), anterior.usuario(), anterior.tipo(), ahora.plusSeconds(900));
        });
        if (sesion == null) {
            throw new ErrorNegocio("Sesión inválida o vencida");
        }
        return sesion;
    }

    public static Sesion validarTipo(String token, String tipo) {
        Sesion sesion = validar(token);
        if (!tipo.equals(sesion.tipo())) {
            throw new ErrorNegocio("No tiene permiso para esta operación");
        }
        return sesion;
    }

    public static void cerrar(String token) {
        validar(token);
        SESIONES.remove(token);
    }
}
