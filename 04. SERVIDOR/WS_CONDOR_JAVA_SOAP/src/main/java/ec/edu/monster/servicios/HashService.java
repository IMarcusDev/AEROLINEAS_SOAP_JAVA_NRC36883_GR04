package ec.edu.monster.servicios;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class HashService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private HashService() {
    }

    public static String hash(String clave) throws GeneralSecurityException {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        return HEX.formatHex(sal) + ":" + HEX.formatHex(calcular(clave, sal));
    }

    public static boolean coincide(String clave, String guardada) throws GeneralSecurityException {
        String[] partes = guardada.split(":");
        byte[] calculada = calcular(clave, HEX.parseHex(partes[0]));
        return MessageDigest.isEqual(calculada, HEX.parseHex(partes[1]));
    }

    private static byte[] calcular(String clave, byte[] sal) throws GeneralSecurityException {
        PBEKeySpec datos = new PBEKeySpec(clave.toCharArray(), sal, 210000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(datos).getEncoded();
        } finally {
            datos.clearPassword();
        }
    }
}
