package mx.relevo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class Avisos {
    private static final String CAMPOS =
            "select id, destino, tipo, datos::text as datos, estado, intentos, ultimo_error from aviso ";

    private final JdbcClient db;

    Avisos(JdbcClient db) {
        this.db = db;
    }

    /** Guarda el aviso. Si la clave ya existía no hace nada y devuelve false. */
    public boolean guardar(UUID id, String clave, String destino, String tipo, String datos) {
        return db.sql("""
                insert into aviso (id, clave, destino, tipo, datos)
                values (?, ?, ?, ?, ?::jsonb) on conflict (clave) do nothing""")
                .params(id, clave, destino, tipo, datos).update() == 1;
    }

    /** El aviso guardado con esa clave, solo si el contenido es el mismo. */
    public Optional<Aviso> igual(String clave, String destino, String tipo, String datos) {
        return db.sql(CAMPOS + "where clave = ? and destino = ? and tipo = ? and datos = ?::jsonb")
                .params(clave, destino, tipo, datos).query(Aviso.class).optional();
    }

    public Optional<Aviso> porId(UUID id) {
        return db.sql(CAMPOS + "where id = ?").param(id).query(Aviso.class).optional();
    }

    /** Aparta los pendientes; otra instancia se salta los que ya están apartados. */
    public List<Aviso> apartarPendientes(int limite) {
        return db.sql(CAMPOS + "where estado = 'PENDIENTE' order by creado limit ? for update skip locked")
                .param(limite).query(Aviso.class).list();
    }

    public void encolado(UUID id) {
        db.sql("update aviso set estado = 'ENCOLADO' where id = ?").param(id).update();
    }

    public void entregado(UUID id) {
        db.sql("""
                update aviso set estado = 'ENTREGADO', intentos = intentos + 1,
                ultimo_error = null, entregado = clock_timestamp() where id = ?""").param(id).update();
    }

    public void intentoFallido(UUID id, String error) {
        db.sql("update aviso set intentos = intentos + 1, ultimo_error = ? where id = ?")
                .params(error, id).update();
    }

    public void fallido(UUID id) {
        db.sql("update aviso set estado = 'FALLIDO' where id = ? and estado <> 'ENTREGADO'").param(id).update();
    }

    public boolean reintentar(UUID id) {
        return db.sql("update aviso set estado = 'PENDIENTE', intentos = 0 where id = ? and estado = 'FALLIDO'")
                .param(id).update() == 1;
    }
}
