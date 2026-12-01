package cl.legga.bff.auditoria.repository;

// Repositorio de auditoría.
import cl.legga.bff.auditoria.repository.AuditoriaRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AuditoriaRepository {

    private final JdbcTemplate jdbcTemplate;

    public AuditoriaRepository(
            @Qualifier("auditoriaJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String LEGAJO_EXPR = "COALESCE(NULLIF(metadata->>'legajoId', ''), " +
            "CASE WHEN UPPER(entidad) = 'LEGAJO' THEN entidad_id END)";

    private static final RowMapper<Registro> ROW_MAPPER = (rs, rowNum) -> mapRegistro(rs);

    private static Registro mapRegistro(ResultSet rs)
            throws SQLException {

        return new Registro(
                rs.getString("event_id"),
                rs.getString("legajo_id"),
                rs.getTimestamp("fecha_hora").toInstant().toString(),
                rs.getString("actor_user_id"),
                null,
                rs.getString("accion"),
                rs.getString("entidad"),
                rs.getString("entidad_id"),
                rs.getString("resultado"),
                rs.getString("descripcion"),
                rs.getString("correlation_id"));
    }

    public Pagina listar(
            UUID institucionId,
            String busqueda,
            String accion,
            String resultado,
            LocalDate desde,
            LocalDate hasta,
            int page,
            int size) {

        int pagina = Math.max(0, page);
        int tamanio = Math.min(Math.max(1, size), 100);

        StringBuilder where = new StringBuilder(
                " WHERE institucion_id = ? ");

        List<Object> parametros = new ArrayList<>();
        parametros.add(institucionId);

        if (busqueda != null && !busqueda.isBlank()) {
            where.append("""
                    AND (
                        CAST(event_id AS TEXT) ILIKE ?
                        OR COALESCE(actor_user_id, actor_id, '') ILIKE ?
                        OR accion ILIKE ?
                        OR entidad ILIKE ?
                        OR entidad_id ILIKE ?
                        OR
                    """).append(LEGAJO_EXPR).append(" ILIKE ? ) ");

            String termino = "%" + busqueda.trim() + "%";

            for (int i = 0; i < 6; i++) {
                parametros.add(termino);
            }
        }

        if (accion != null && !accion.isBlank()) {
            where.append(" AND accion = ? ");
            parametros.add(accion);
        }

        if (resultado != null && !resultado.isBlank()) {
            where.append(" AND resultado = ? ");
            parametros.add(resultado);
        }

        if (desde != null) {
            where.append(" AND fecha_hora >= ? ");
            parametros.add(desde.atStartOfDay());
        }

        if (hasta != null) {
            where.append(" AND fecha_hora < ? ");
            parametros.add(hasta.plusDays(1).atStartOfDay());
        }

        String fromWhere = " FROM auditoria.auditoria " + where;

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) " + fromWhere,
                Long.class,
                parametros.toArray());

        String sql = """
                SELECT
                    event_id,
                    %s AS legajo_id,
                    fecha_hora,
                    actor_user_id,
                    accion,
                    entidad,
                    entidad_id,
                    resultado,
                    COALESCE(NULLIF(metadata->>'descripcion', ''), accion)
                        AS descripcion,
                    correlation_id
                %s
                ORDER BY fecha_hora DESC
                LIMIT ? OFFSET ?
                """.formatted(LEGAJO_EXPR, fromWhere);

        List<Object> parametrosConsulta = new ArrayList<>(parametros);

        parametrosConsulta.add(tamanio);
        parametrosConsulta.add(pagina * tamanio);

        List<Registro> registros = jdbcTemplate.query(
                sql,
                ROW_MAPPER,
                parametrosConsulta.toArray());

        long totalElementos = total != null ? total : 0;

        int totalPaginas = (int) Math.ceil(
                (double) totalElementos / tamanio);

        return new Pagina(
                registros,
                totalElementos,
                totalPaginas,
                pagina,
                tamanio);
    }

    public List<Registro> listarPorLegajo(UUID institucionId, UUID legajoId) {

        String sql = """
                SELECT event_id,
                    %s AS legajo_id,
                    fecha_hora,
                    actor_user_id,
                    accion,
                    entidad,
                    entidad_id,
                    resultado,
                    COALESCE(NULLIF(metadata->>'descripcion', ''), accion) AS descripcion,
                    correlation_id
                FROM auditoria.auditoria
                WHERE institucion_id = ?
                  AND %s = ?
                ORDER BY fecha_hora DESC
                """.formatted(LEGAJO_EXPR, LEGAJO_EXPR);

        return jdbcTemplate.query(
                sql,
                ROW_MAPPER,
                institucionId,
                legajoId.toString());
    }

    public Resumen consultarResumen(UUID institucionId) {

        String sql = """
                SELECT
                    COUNT(*) AS total_eventos,
                    COUNT(*) FILTER (
                        WHERE fecha_hora::date = CURRENT_DATE
                    ) AS eventos_hoy,
                    COUNT(DISTINCT (%s)::text) AS legajos_con_actividad,
                    COUNT(*) FILTER (
                        WHERE UPPER(resultado) = 'FALLIDO'
                    ) AS operaciones_fallidas
                FROM auditoria.auditoria
                WHERE institucion_id = ?
                """.formatted(LEGAJO_EXPR);

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new Resumen(
                        rs.getLong("total_eventos"),
                        rs.getLong("eventos_hoy"),
                        rs.getLong("legajos_con_actividad"),
                        rs.getLong("operaciones_fallidas")),
                institucionId);
    }

    public List<String> listarAcciones(UUID institucionId) {

        String sql = """
                SELECT DISTINCT accion
                FROM auditoria.auditoria
                WHERE institucion_id = ?
                  AND accion IS NOT NULL
                ORDER BY accion
                """;

        return jdbcTemplate.queryForList(
                sql,
                String.class,
                institucionId);
    }

    public record Registro(
            String eventId,
            String legajoId,
            String fechaHora,
            String actorUserId,
            String actorNombre,
            String accion,
            String entidad,
            String entidadId,
            String resultado,
            String descripcion,
            String correlationId) {
    }

    public record Pagina(
            List<Registro> content,
            long totalElements,
            int totalPages,
            int page,
            int size) {
    }

    public record Resumen(
            long totalEventos,
            long eventosHoy,
            long legajosConActividad,
            long operacionesFallidas) {
    }
}
