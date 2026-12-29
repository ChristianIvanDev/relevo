package mx.relevo;

import java.util.UUID;

public record Aviso(UUID id, String destino, String tipo, String datos,
                    String estado, int intentos, String ultimoError) {
}
