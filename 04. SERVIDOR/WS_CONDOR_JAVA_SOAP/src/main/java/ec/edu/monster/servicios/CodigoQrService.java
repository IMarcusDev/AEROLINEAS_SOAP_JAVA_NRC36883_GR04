package ec.edu.monster.servicios;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

public final class CodigoQrService {
    private static final String PREFIJO = "VIAJECITOS|BOLETO|";

    private CodigoQrService() {
    }

    public static String crear() {
        return PREFIJO + UUID.randomUUID();
    }

    public static String validar(String codigo) {
        if (codigo == null || !codigo.startsWith(PREFIJO)) {
            throw new ErrorNegocio("Código QR no válido");
        }
        try {
            UUID uuid = UUID.fromString(codigo.substring(PREFIJO.length()));
            if (!(PREFIJO + uuid).equals(codigo)) {
                throw new IllegalArgumentException();
            }
            return codigo;
        } catch (IllegalArgumentException e) {
            throw new ErrorNegocio("Código QR no válido");
        }
    }

    public static byte[] generarPng(String codigo) throws WriterException, IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(new QRCodeWriter().encode(codigo, BarcodeFormat.QR_CODE, 240, 240),
                "PNG", salida);
        return salida.toByteArray();
    }
}
