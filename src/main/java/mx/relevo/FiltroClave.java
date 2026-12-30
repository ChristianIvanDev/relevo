package mx.relevo;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class FiltroClave extends OncePerRequestFilter {
    private final byte[] clave;

    FiltroClave(@Value("${relevo.clave-api}") String clave) {
        if (clave.length() < 16) {
            throw new IllegalStateException("RELEVO_CLAVE_API debe tener al menos 16 caracteres");
        }
        this.clave = clave.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String dada = pedido.getHeader("X-Api-Key");
        // Comparación en tiempo constante.
        if (dada == null || !MessageDigest.isEqual(clave, dada.getBytes(StandardCharsets.UTF_8))) {
            respuesta.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        cadena.doFilter(pedido, respuesta);
    }
}
