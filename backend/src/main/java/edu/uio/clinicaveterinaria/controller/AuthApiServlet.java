package edu.uio.clinicaveterinaria.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.uio.clinicaveterinaria.dto.LoginRequest;
import edu.uio.clinicaveterinaria.dto.RegistroRequest;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.JwtService;
import edu.uio.clinicaveterinaria.service.UsuarioDuplicadoException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Servlet de autenticación y registro de usuarios con HttpSession y validación de cédula ecuatoriana.
 * Rutas bajo /clinica-veterinaria/api/auth/*:
 *  - POST /api/auth/login
 *  - POST /api/auth/registro
 *  - GET  /api/auth/sesion
 *  - POST /api/auth/logout
 */
@WebServlet(name = "AuthApiServlet", urlPatterns = "/api/auth/*")
public class AuthApiServlet extends HttpServlet {

    public static final String USUARIO_SESION = "usuario";

    private final ObjectMapper mapper = new ObjectMapper();
    private final JwtService jwtService = JwtService.instancia();
    private AuthService authService;

    @Override
    public void init() {
        authService = (AuthService) getServletContext().getAttribute("authService");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if ("/sesion".equals(path)) {
            HttpSession session = request.getSession(false);
            Object attr = session == null ? null : session.getAttribute(USUARIO_SESION);
            if (attr instanceof Usuario usuario) {
                escribir(response, 200, respuestaUsuario(usuario));
                return;
            }
            Optional<Usuario> porJwt = JwtService.extraerBearerToken(request.getHeader("Authorization"))
                    .flatMap(jwtService::validarYExtraerUsuario);
            if (porJwt.isPresent()) {
                escribir(response, 200, respuestaUsuario(porJwt.get()));
                return;
            }
            error(response, 401, "No hay una sesión activa");
            return;
        }
        error(response, 404, "Endpoint de autenticación no encontrado");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if ("/login".equals(path)) {
            manejarLogin(request, response);
        } else if ("/registro".equals(path)) {
            manejarRegistro(request, response);
        } else if ("/logout".equals(path)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.setStatus(204);
        } else {
            error(response, 404, "Endpoint de autenticación no encontrado");
        }
    }

    private void manejarLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            LoginRequest datos = mapper.readValue(request.getInputStream(), LoginRequest.class);
            if (datos == null || datos.username() == null || datos.username().isBlank()
                    || datos.password() == null || datos.password().isEmpty()) {
                error(response, 400, "Usuario y contraseña son obligatorios");
                return;
            }
            Optional<Usuario> encontrado = authService.autenticar(datos.username(), datos.password());
            if (encontrado.isEmpty()) {
                error(response, 401, "Usuario o contraseña incorrectos");
                return;
            }
            Usuario u = encontrado.get();
            request.getSession(true).setAttribute(USUARIO_SESION, u);
            escribir(response, 200, respuestaUsuario(u));
        } catch (JsonProcessingException e) {
            error(response, 400, "El JSON enviado no es válido");
        } catch (RuntimeException e) {
            log("Error al iniciar sesión", e);
            error(response, 500, "Error interno del servidor");
        }
    }

    private void manejarRegistro(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            RegistroRequest datos = mapper.readValue(request.getInputStream(), RegistroRequest.class);
            if (datos == null) {
                error(response, 400, "Nombre, cédula ecuatoriana, usuario y contraseña son obligatorios");
                return;
            }
            Usuario nuevo = authService.registrar(
                    datos.username(),
                    datos.password(),
                    datos.nombre(),
                    datos.cedula(),
                    datos.rol());
            request.getSession(true).setAttribute(USUARIO_SESION, nuevo);
            escribir(response, 201, respuestaUsuario(nuevo));
        } catch (JsonProcessingException e) {
            error(response, 400, "El JSON enviado no es válido");
        } catch (UsuarioDuplicadoException e) {
            error(response, 409, e.getMessage());
        } catch (IllegalArgumentException e) {
            error(response, 400, e.getMessage());
        } catch (RuntimeException e) {
            log("Error al registrar usuario", e);
            error(response, 500, "Error interno del servidor");
        }
    }

    private Map<String, String> respuestaUsuario(Usuario usuario) {
        String token = jwtService.generarToken(usuario);
        Map<String, String> body = new LinkedHashMap<>();
        body.put("username", usuario.getUsername());
        body.put("nombre", usuario.getNombreCompleto());
        body.put("rol", usuario.getRol());
        if (usuario.getCedula() != null) {
            body.put("cedula", usuario.getCedula());
        }
        body.put("token", token);
        return body;
    }

    private void escribir(HttpServletResponse response, int codigo, Object valor) throws IOException {
        response.setStatus(codigo);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), valor);
    }

    private void error(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        escribir(response, codigo, Map.of("mensaje", mensaje));
    }
}
