package edu.uio.clinicaveterinaria.biblioteca.config;

import edu.uio.clinicaveterinaria.biblioteca.repository.JdbcLibroRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.JdbcPrestamoRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.LibroRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.PrestamoRepository;
import edu.uio.clinicaveterinaria.biblioteca.service.LibroService;
import edu.uio.clinicaveterinaria.biblioteca.service.LibroServiceImpl;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoService;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoServiceImpl;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import javax.sql.DataSource;
import java.util.EnumSet;

/** Configuración de beans del módulo Biblioteca (capas Service/Repository y WSDL SOAP). */
@Configuration
public class BibliotecaConfig {

    public static final String PRESTAMOS_NAMESPACE_URI = "http://uio.edu/clinicaveterinaria/biblioteca/ws";

    @Bean
    public LibroRepository libroRepository(DataSource dataSource) {
        return new JdbcLibroRepository(dataSource);
    }

    @Bean
    public PrestamoRepository prestamoRepository(DataSource dataSource) {
        return new JdbcPrestamoRepository(dataSource);
    }

    @Bean
    public LibroService libroService(LibroRepository libroRepository) {
        return new LibroServiceImpl(libroRepository);
    }

    @Bean
    public PrestamoService prestamoService(PrestamoRepository prestamoRepository, LibroRepository libroRepository) {
        return new PrestamoServiceImpl(prestamoRepository, libroRepository);
    }

    @Bean(name = "prestamos")
    public DefaultWsdl11Definition prestamosWsdl(XsdSchema prestamosSchema) {
        DefaultWsdl11Definition wsdl11 = new DefaultWsdl11Definition();
        wsdl11.setPortTypeName("PrestamosPort");
        wsdl11.setLocationUri("/ws");
        wsdl11.setTargetNamespace(PRESTAMOS_NAMESPACE_URI);
        wsdl11.setSchema(prestamosSchema);
        return wsdl11;
    }

    @Bean
    public XsdSchema prestamosSchema() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/prestamos.xsd"));
    }

    /**
     * Permite consultar el WSDL tanto en /ws/prestamos.wsdl (Spring-WS)
     * como en /ws/prestamos?wsdl (estilo JAX-WS).
     */
    @Bean
    public FilterRegistrationBean<Filter> wsdlQueryAliasFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setFilter((request, response, chain) -> {
            if (request instanceof HttpServletRequest httpReq
                    && "GET".equalsIgnoreCase(httpReq.getMethod())
                    && httpReq.getParameter("wsdl") != null) {
                String uri = httpReq.getRequestURI();
                if (uri.endsWith("/ws/prestamos")) {
                    httpReq.getRequestDispatcher("/ws/prestamos.wsdl").forward(request, response);
                    return;
                }
            }
            chain.doFilter(request, response);
        });
        registration.addUrlPatterns("/ws/prestamos");
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST));
        registration.setOrder(1);
        return registration;
    }
}
