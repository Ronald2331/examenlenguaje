package edu.uio.clinicaveterinaria.config;

import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import edu.uio.clinicaveterinaria.service.CsvImportService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

/** Publica en el ServletContext los servicios inicializados por Spring para los Servlets JSP/Auth. */
@WebListener
public class DatabaseInitializer implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        WebApplicationContext ctx = WebApplicationContextUtils.getRequiredWebApplicationContext(event.getServletContext());
        event.getServletContext().setAttribute("consultaService", ctx.getBean(ConsultaService.class));
        event.getServletContext().setAttribute("authService", ctx.getBean(AuthService.class));
        event.getServletContext().setAttribute("csvImportService", ctx.getBean(CsvImportService.class));
        event.getServletContext().log("Guardería Canina Hospedaje: esquema PostgreSQL inicializado");
    }
}
