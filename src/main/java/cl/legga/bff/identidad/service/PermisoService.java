
package cl.legga.bff.identidad.service;

// DTO que contiene el contexto de identidad y los permisos
// recuperados desde MS-Legajos.
import cl.legga.bff.legajos.client.LegajoClient.ContextoIdentidadResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Servicio encargado de validar los permisos funcionales
 * del usuario autenticado en LEGGA.
 *
 * Los permisos son obtenidos desde el contexto de identidad
 * entregado por MS-Legajos.
 *
 * Este servicio no consulta directamente la base de datos
 * de permisos; utiliza la información del contexto recibido.
 */
@Service
public class PermisoService {

    /**
     * Valida si el usuario tiene autorizado un permiso específico.
     *
     * @param contexto      Contexto de identidad del usuario.
     * @param codigoPermiso Código de la funcionalidad que se desea validar.
     *
     * @throws ResponseStatusException HTTP 403 si el permiso
     *                                 no está autorizado.
     */
    public void validarPermiso(
            ContextoIdentidadResponse contexto,
            String codigoPermiso) {

        // Verificar que exista el contexto y su lista de permisos.
        if (contexto == null || contexto.permisos() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No se pudo verificar el permiso del usuario.");
        }

        // Buscar el permiso solicitado y comprobar que esté autorizado.
        boolean permitido = contexto.permisos().stream()
                .anyMatch(permiso -> codigoPermiso.equals(permiso.codigo())
                        && Boolean.TRUE.equals(permiso.permitido()));

        // Rechazar la operación si el usuario no tiene autorización.
        if (!permitido) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para realizar esta operación.");
        }
    }
}
