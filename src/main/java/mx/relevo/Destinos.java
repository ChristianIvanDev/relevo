package mx.relevo;

import java.net.URI;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Sin esta lista, cualquiera con la clave podría hacer que Relevo llame a servicios internos (SSRF). */
@Component
public class Destinos {
    private final Set<String> permitidos;

    Destinos(@Value("${relevo.destinos-permitidos}") Set<String> permitidos) {
        this.permitidos = permitidos;
    }

    public boolean permite(String destino) {
        try {
            URI uri = URI.create(destino);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null
                    && permitidos.contains(uri.getHost());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
