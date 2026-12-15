package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.service.ConsultaDuplicadaException;
import edu.uio.clinicaveterinaria.service.ConsultaNoEncontradaException;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Vista HTML/JSP; la API JSON independiente utiliza GET/POST/PUT/DELETE reales. */
@WebServlet(name="ConsultaServlet", urlPatterns="/consultas")
public class ConsultaServlet extends HttpServlet {
    private ConsultaService service;

    @Override
    public void init() { service = (ConsultaService) getServletContext().getAttribute("consultaService"); }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        try {
            request.setAttribute("consultas", service.listarConsultas(request.getParameter("especie")));
            request.setAttribute("filtro", request.getParameter("especie"));
            String editarId = request.getParameter("editar");
            if (editarId != null && !editarId.isBlank()) {
                request.setAttribute("edicion", service.obtenerConsulta(parsearId(editarId)));
            }
            request.setAttribute("exito", request.getParameter("exito"));
            request.getRequestDispatcher("/WEB-INF/views/consultas.jsp").forward(request, response);
        } catch (ConsultaNoEncontradaException e) {
            response.sendError(404, e.getMessage());
        } catch (IllegalArgumentException e) {
            response.sendError(400, e.getMessage());
        } catch (RuntimeException e) {
            log("Error en listado", e);
            response.sendError(500, "Error interno al consultar PostgreSQL");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        String operacion = request.getParameter("operacion");
        String mascota = request.getParameter("mascota");
        String dueno = request.getParameter("dueno");
        String especie = request.getParameter("especie");
        String motivo = request.getParameter("motivo");
        try {
            if ("eliminar".equals(operacion)) {
                service.eliminarConsulta(parsearId(request.getParameter("id")));
                response.sendRedirect(request.getContextPath() + "/consultas?exito=eliminado");
            } else if ("actualizar".equals(operacion)) {
                service.actualizarConsulta(parsearId(request.getParameter("id")),
                        new ConsultaRequest(mascota, dueno, especie, motivo));
                response.sendRedirect(request.getContextPath() + "/consultas?exito=actualizado");
            } else if (operacion == null || "crear".equals(operacion)) {
                service.registrarConsulta(mascota, dueno, especie, motivo);
                response.sendRedirect(request.getContextPath() + "/consultas?exito=creado");
            } else {
                throw new IllegalArgumentException("Operación no válida");
            }
        } catch (IllegalArgumentException | ConsultaDuplicadaException | ConsultaNoEncontradaException e) {
            response.setStatus(e instanceof ConsultaDuplicadaException ? 409 :
                    e instanceof ConsultaNoEncontradaException ? 404 : 400);
            request.setAttribute("error", e.getMessage());
            request.setAttribute("estadoError", response.getStatus());
            request.setAttribute("formMascota", mascota);
            request.setAttribute("formDueno", dueno);
            request.setAttribute("formEspecie", especie);
            request.setAttribute("formMotivo", motivo);
            request.setAttribute("filtro", "");
            request.setAttribute("consultas", service.listarConsultas(null));
            if ("actualizar".equals(operacion)) {
                try { request.setAttribute("edicion", service.obtenerConsulta(parsearId(request.getParameter("id")))); }
                catch (RuntimeException ignore) { /* un id inexistente se muestra como error arriba */ }
            }
            request.getRequestDispatcher("/WEB-INF/views/consultas.jsp").forward(request, response);
        } catch (RuntimeException e) {
            log("Error de PostgreSQL", e);
            response.sendError(500, "Error interno del servidor");
        }
    }

    private Long parsearId(String valor) {
        try {
            long id = Long.parseLong(valor);
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("El id debe ser un entero positivo");
        }
    }
}
