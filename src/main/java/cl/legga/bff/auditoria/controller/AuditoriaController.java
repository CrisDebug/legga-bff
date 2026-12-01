package cl.legga.bff.auditoria.controller;

import cl.legga.bff.auditoria.repository.AuditoriaRepository.Pagina;
// Servicio de consulta de auditoría.
import cl.legga.bff.auditoria.service.AuditoriaService;
// Resolver de identidad autenticada mediante Azure Easy Auth.
import cl.legga.bff.identidad.resolver.EasyAuthPrincipalResolver;

// Cliente encargado de consultar el contexto del usuario en MS-Legajos.
import cl.legga.bff.legajos.client.LegajoClient;

import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;

// Anotaciones para recibir y validar parámetros HTTP.
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// Anotaciones REST de Spring.
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
//
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Controlador REST encargado de exponer las consultas
 * de auditoría de LEGGA.
 *
 * Flujo:
 * 1. Recibe la solicitud desde Angular.
 * 2. Obtiene la identidad autenticada mediante Easy Auth.
 * 3. Consulta el contexto del usuario en MS-Legajos.
 * 4. Delega la consulta en AuditoriaService.
 *
 * La institución y los permisos se obtienen desde
 * el contexto autenticado, nunca desde Angular.
 */
@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {

    // Resolver de identidad autenticada.
    private final EasyAuthPrincipalResolver identityResolver;

    // Cliente para recuperar el contexto desde MS-Legajos.
    private final LegajoClient legajoClient;

    // Servicio encargado de validar permisos y consultar auditoría.
    private final AuditoriaService auditoriaService;

    /**
     * Constructor con inyección de dependencias.
     */
    public AuditoriaController(
            EasyAuthPrincipalResolver identityResolver,
            LegajoClient legajoClient,
            AuditoriaService auditoriaService) {

        this.identityResolver = identityResolver;
        this.legajoClient = legajoClient;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Consulta paginada del historial de auditoría.
     *
     * Endpoint:
     * GET /api/v1/auditoria
     *
     * Parámetros opcionales:
     * busqueda, accion, resultado, desde, hasta, page y size.
     *
     * @return Página de registros de auditoría.
     */
    @GetMapping
    public ResponseEntity<?> listar(
            HttpServletRequest request,

            @RequestParam(required = false) String busqueda,

            @RequestParam(required = false) String accion,

            @RequestParam(required = false) String resultado,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        // 1. Obtener la identidad autenticada desde Easy Auth.
        var identity = identityResolver.resolve(request);

        // Rechazar solicitudes sin identidad válida.
        if (identity.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("No se pudo obtener la identidad autenticada.");
        }

        // 2. Recuperar el contexto de identidad desde MS-Legajos.
        var contexto = legajoClient.consultarContexto(identity.get());

        // 3. Consultar auditoría.
        // AuditoriaService valida el permiso F-08-CONSULTAR-HIST
        // y obtiene la institución desde el contexto autenticado.
        var pagina = auditoriaService.listar(
                contexto,
                busqueda,
                accion,
                resultado,
                desde,
                hasta,
                page,
                size);

        // 4. Devolver los resultados al frontend.
        return ResponseEntity.ok(pagina);
    }

    /**
     * Consulta el historial de auditoría asociado a un legajo.
     *
     * Endpoint:
     * GET /api/v1/auditoria/legajo/{legajoId}
     */
    @GetMapping("/legajo/{legajoId}")
    public ResponseEntity<?> listarPorLegajo(
            HttpServletRequest request,
            @PathVariable UUID legajoId) {

        // 1. Obtener identidad autenticada.
        var identity = identityResolver.resolve(request);

        if (identity.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("No se pudo obtener la identidad autenticada.");
        }

        // 2. Recuperar contexto del usuario.
        var contexto = legajoClient.consultarContexto(identity.get());

        // 3. Validar permisos y consultar historial del legajo.
        var registros = auditoriaService.listarPorLegajo(
                contexto,
                legajoId);

        // 4. Devolver registros.
        return ResponseEntity.ok(registros);
    }

    @GetMapping("/resumen")
    public ResponseEntity<?> consultarResumen(HttpServletRequest request) {

        var identity = identityResolver.resolve(request);

        if (identity.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("No se pudo obtener la identidad autenticada.");
        }

        var contexto = legajoClient.consultarContexto(identity.get());

        var resumen = auditoriaService.consultarResumen(contexto);

        return ResponseEntity.ok(resumen);
    }

    @GetMapping("/acciones")
    public ResponseEntity<?> listarAcciones(HttpServletRequest request) {

        var identity = identityResolver.resolve(request);

        if (identity.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("No se pudo obtener la identidad autenticada.");
        }

        var contexto = legajoClient.consultarContexto(identity.get());

        var acciones = auditoriaService.listarAcciones(contexto);

        return ResponseEntity.ok(acciones);
    }
}
