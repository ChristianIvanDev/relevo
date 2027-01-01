package mx.relevo;

import java.util.concurrent.TimeUnit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bandeja de salida: el aviso se guarda primero en la base y de ahí pasa a Kafka.
 * Si Kafka no responde, la transacción se deshace y se vuelve a intentar.
 */
@Component
class Publicador {
    static final String TEMA = "avisos";

    private final Avisos avisos;
    private final KafkaTemplate<String, String> kafka;

    Publicador(Avisos avisos, KafkaTemplate<String, String> kafka) {
        this.avisos = avisos;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${relevo.publicar-cada-ms}")
    @Transactional
    void publicar() throws Exception {
        for (Aviso aviso : avisos.apartarPendientes(100)) {
            // La llave es el destino: sus avisos caen en la misma partición y conservan el orden.
            kafka.send(TEMA, aviso.destino(), aviso.id().toString()).get(10, TimeUnit.SECONDS);
            avisos.encolado(aviso.id());
        }
    }
}
