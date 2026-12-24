package edu.uio.clinicaveterinaria.guarderia.controller;

import edu.uio.clinicaveterinaria.controller.AuthApiServlet;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.ForbiddenException;
import edu.uio.clinicaveterinaria.service.JwtService;
import edu.uio.clinicaveterinaria.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.Optional;

/** Utilidad compartida de control de acceso por HttpSession o Bearer JWT y rol para los controladores REST. */
final class SesionAuthHelper {

    private static final JwtService JWT_SERVICE = JwtService.instancia();

    private SesionAuthHelper() {
    }

    static Usuario exigirAutenticado(HttpServletRequest request, String accion) {
        HttpSession session = request.getSession(false);
        Object attr = session == null ? null : session.getAttribute(AuthApiServlet.USUARIO_SESION);
        if (attr instanceof Usuario usuario) {
            return usuario;
        }
        Optional<Usuario> porJwt = JWT_SERVICE.extraerBearerToken(request.getHeader("Authorization"))
                .flatMap(JWT_SERVICE::validarYExtraerUsuario);
        if (porJwt.isPresent()) {
            return porJwt.get();
        }
        throw new UnauthorizedException("No autorizado (401): inicia sesión o envía un token JWT Bearer para " + accion + ".");
    }

    static Usuario exigirAdmin(HttpServletRequest request, String accion) {
        Usuario usuario = exigirAutenticado(request, accion);
        if (!AuthService.ROL_ADMIN.equalsIgnoreCase(usuario.getRol())) {
            throw new ForbiddenException(
                    "Acceso denegado (403): el rol " + usuario.getRol() + " no tiene permiso para " + accion + ".");
        }
        return usuario;
    }
}
