
package cl.legga.bff.auditoria.service;

import cl.legga.bff.auditoria.repository.AuditoriaRepository;
// Servicio encargado de validar los permisos del usuario.
import cl.legga.bff.identidad.service.PermisoService;

// Contexto de identidad recuperado desde MS-Legajos.
import cl.legga.bff.legajos.client.LegajoClient.ContextoIdentidadResponse;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
//
import java.util.List;

/**
 * Servicio de negocio encargado de gestionar las consultas
 * de auditoría de LEGGA.
 *
 * Responsabilidades:
 * 1. Validar los permisos del usuario autenticado.
 * 2. Obtener la institución desde su contexto de identidad.
 * 3. Validar los filtros de fechas.
 * 4. Delegar la consulta al repositorio de auditoría.
 *
 * Este servicio solamente permite consultar registros.
 */
@Service
public class AuditoriaService {

    // Repositorio que consulta los registros en auditoria_db.
    private final AuditoriaRepository repository;

    // Servicio centralizado de validación de permisos.
    private final PermisoService permisoService;

    /**
     * Constructor con inyección de dependencias.
     */
    public AuditoriaService(
            AuditoriaRepository repository,
            PermisoService permisoService) {

        this.repository = repository;
        this.permisoService = permisoService;
    }

    /**
     * Consulta los registros de auditoría de la institución
     * asociada al usuario autenticado.
     *
     * @param contexto  Contexto de identidad del usuario.
     * @param busqueda  Texto de búsqueda.
     * @param accion    Filtro por acción.
     * @param resultado Filtro por resultado.
     * @param desde     Fecha inicial.
     * @param hasta     Fecha final.
     * @param page      Número de página.
     * @param size      Cantidad de registros por página.
     *
     * @return Página de registros de auditoría.
     */
    public AuditoriaRepository.Pagina listar(
            ContextoIdentidadResponse contexto,
            String busqueda,
            String accion,
            String resultado,
            LocalDate desde,
            LocalDate hasta,
            int page,
            int size) {

        // 1. Validar que el usuario tenga permiso para consultar historial.
        permisoService.validarPermiso(
                contexto,
                "F-08-CONSULTAR-HIST");

        // 2. Obtener la institución desde el contexto autenticado.
        UUID institucionId = contexto.institucionId();

        // Rechazar la consulta si el usuario no tiene institución asociada.
        if (institucionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asociada.");
        }

        // 3. Validar el rango de fechas solicitado.
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final.");
        }

        // 4. Delegar la consulta al repositorio.
        // El repositorio recibe exclusivamente la institución autenticada.
        return repository.listar(
                institucionId,
                busqueda,
                accion,
                resultado,
                desde,
                hasta,
                page,
                size);
    }

    public List<AuditoriaRepository.Registro> listarPorLegajo(
            ContextoIdentidadResponse contexto,
            UUID legajoId) {

        permisoService.validarPermiso(contexto, "F-08-CONSULTAR-HIST");

        UUID institucionId = contexto.institucionId();

        if (institucionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asociada.");
        }

        return repository.listarPorLegajo(institucionId, legajoId);
    }

    public AuditoriaRepository.Resumen consultarResumen(
            ContextoIdentidadResponse contexto) {

        permisoService.validarPermiso(contexto, "F-08-CONSULTAR-HIST");

        UUID institucionId = contexto.institucionId();

        if (institucionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asociada.");
        }

        return repository.consultarResumen(institucionId);
    }

    public List<String> listarAcciones(
            ContextoIdentidadResponse contexto) {

        permisoService.validarPermiso(contexto, "F-08-CONSULTAR-HIST");

        UUID institucionId = contexto.institucionId();

        if (institucionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asociada.");
        }

        return repository.listarAcciones(institucionId);
    }
}
