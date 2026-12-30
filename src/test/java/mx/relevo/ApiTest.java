package mx.relevo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class ApiTest extends Base {
    @Test
    void laMismaClaveDevuelveElMismoAviso() throws Exception {
        var primero = crear("api-1", urlDestino(), 100);
        var repetido = crear("api-1", urlDestino(), 100);
        assertThat(primero.statusCode()).isEqualTo(202);
        assertThat(repetido.statusCode()).isEqualTo(200);
        assertThat(leer(repetido).get("id")).isEqualTo(leer(primero).get("id"));
    }

    @Test
    void laMismaClaveConOtroContenidoSeRechaza() throws Exception {
        crear("api-2", urlDestino(), 100);
        assertThat(crear("api-2", urlDestino(), 999).statusCode()).isEqualTo(409);
    }

    @Test
    void noLlamaADestinosFueraDeLaLista() throws Exception {
        assertThat(crear("api-3", "http://169.254.169.254/latest", 1).statusCode()).isEqualTo(422);
        assertThat(crear("api-4", "file:///etc/passwd", 1).statusCode()).isEqualTo(422);
    }

    @Test
    void sinClaveNoEntra() throws Exception {
        var pedido = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + puerto + "/avisos/x")).build();
        assertThat(http.send(pedido, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
    }
}
