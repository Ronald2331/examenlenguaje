package edu.uio.clinicaveterinaria.coworking.controller;

import edu.uio.clinicaveterinaria.controller.AuthApiServlet;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.ForbiddenException;
import edu.uio.clinicaveterinaria.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Helper reutilizable para validar sesión HTTP (401) y rol administrador (403). */
final class SesionAuthHelper {

    private SesionAuthHelper() {
    }

    static Usuario exigirAutenticado(HttpServletRequest request, String accion) {
        HttpSession session = request.getSession(false);
        Object attr = session == null ? null : session.getAttribute(AuthApiServlet.USUARIO_SESION);
        if (attr instanceof Usuario usuario) {
            return usuario;
        }
        throw new UnauthorizedException("No autorizado (401): inicia sesión para " + accion + ".");
    }

    static Usuario exigirAdmin(HttpServletRequest request, String accion) {
        Usuario usuario = exigirAutenticado(request, accion);
        if (!AuthService.ROL_ADMIN.equalsIgnoreCase(usuario.getRol())) {
            throw new ForbiddenException(
                    "Acceso denegado (403): el rol " + usuario.getRol() + " no tiene permisos para " + accion + ".");
        }
        return usuario;
    }
}
