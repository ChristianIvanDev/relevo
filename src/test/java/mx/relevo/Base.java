package mx.relevo;

import com.sun.net.httpserver.HttpServer;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Kafka y PostgreSQL de verdad, corriendo dentro de las pruebas. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "relevo.clave-api=clave-solo-para-pruebas",
        "relevo.destinos-permitidos=127.0.0.1",
        "relevo.reintentos=3",
        "relevo.espera-inicial-ms=200",
        "relevo.publicar-cada-ms=100"})
@EmbeddedKafka(partitions = 1, topics = "avisos")
abstract class Base {
    static final EmbeddedPostgres POSTGRES;

    static {
        try {
            POSTGRES = EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void base(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        r.add("spring.datasource.username", () -> "postgres");
    }

    @LocalServerPort
    int puerto;

    final HttpClient http = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().build();
    final List<String> recibidos = new CopyOnWriteArrayList<>();
    volatile int respuestaDelDestino = 200;
    HttpServer destino;

    @BeforeEach
    void levantarDestino() throws IOException {
        destino = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        destino.createContext("/", pedido -> {
            recibidos.add(pedido.getRequestHeaders().getFirst("X-Aviso-Id"));
            pedido.sendResponseHeaders(respuestaDelDestino, -1);
            pedido.close();
        });
        destino.start();
    }

    @AfterEach
    void apagarDestino() {
        destino.stop(0);
    }

    String urlDestino() {
        return "http://127.0.0.1:" + destino.getAddress().getPort() + "/aviso";
    }

    HttpResponse<String> pedir(String metodo, String ruta, String clave, String cuerpo) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + puerto + ruta))
                .header("Content-Type", "application/json")
                .header("X-Api-Key", "clave-solo-para-pruebas")
                .method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo));
        if (clave != null) {
            pedido.header("Idempotency-Key", clave);
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> crear(String clave, String url, int monto) throws Exception {
        return pedir("POST", "/avisos", clave,
                "{\"destino\":\"%s\",\"tipo\":\"pago.recibido\",\"datos\":{\"monto\":%d}}".formatted(url, monto));
    }

    JsonNode leer(HttpResponse<String> respuesta) {
        return json.readTree(respuesta.body());
    }

    JsonNode ver(String id) {
        try {
            return leer(pedir("GET", "/avisos/" + id, null, ""));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static void esperar(BooleanSupplier condicion) throws InterruptedException {
        long limite = System.currentTimeMillis() + 20_000;
        while (!condicion.getAsBoolean()) {
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError("La condición no se cumplió a tiempo");
            }
            Thread.sleep(50);
        }
    }
}
