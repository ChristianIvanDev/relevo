create table aviso (
    id          uuid primary key,
    clave       text not null unique,
    destino     text not null,
    tipo        text not null,
    datos       jsonb not null,
    estado      text not null default 'PENDIENTE'
                check (estado in ('PENDIENTE', 'ENCOLADO', 'ENTREGADO', 'FALLIDO')),
    intentos    int not null default 0,
    ultimo_error text,
    creado      timestamptz not null default clock_timestamp(),
    entregado   timestamptz
);

-- La "bandeja de salida": solo lo que falta por publicar en Kafka.
create index aviso_pendiente on aviso (creado) where estado = 'PENDIENTE';
