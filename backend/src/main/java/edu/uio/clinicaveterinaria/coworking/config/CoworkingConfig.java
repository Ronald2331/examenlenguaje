package edu.uio.clinicaveterinaria.coworking.config;

import edu.uio.clinicaveterinaria.coworking.repository.JdbcReservaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.JdbcSalaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.ReservaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.SalaRepository;
import edu.uio.clinicaveterinaria.coworking.service.ReservaService;
import edu.uio.clinicaveterinaria.coworking.service.ReservaServiceImpl;
import edu.uio.clinicaveterinaria.coworking.service.SalaService;
import edu.uio.clinicaveterinaria.coworking.service.SalaServiceImpl;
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

/** Configuración de beans del módulo Coworking (capas Service/Repository y WSDL SOAP). */
@Configuration
public class CoworkingConfig {

    public static final String RESERVAS_NAMESPACE_URI = "http://uio.edu/clinicaveterinaria/coworking/ws";

    @Bean
    public SalaRepository salaRepository(DataSource dataSource) {
        return new JdbcSalaRepository(dataSource);
    }

    @Bean
    public ReservaRepository reservaRepository(DataSource dataSource) {
        return new JdbcReservaRepository(dataSource);
    }

    @Bean
    public SalaService salaService(SalaRepository salaRepository) {
        return new SalaServiceImpl(salaRepository);
    }

    @Bean
    public ReservaService reservaService(ReservaRepository reservaRepository, SalaRepository salaRepository) {
        return new ReservaServiceImpl(reservaRepository, salaRepository);
    }

    @Bean(name = "reservas")
    public DefaultWsdl11Definition reservasWsdl(XsdSchema reservasSchema) {
        DefaultWsdl11Definition wsdl11 = new DefaultWsdl11Definition();
        wsdl11.setPortTypeName("ReservasPort");
        wsdl11.setLocationUri("/ws");
        wsdl11.setTargetNamespace(RESERVAS_NAMESPACE_URI);
        wsdl11.setSchema(reservasSchema);
        return wsdl11;
    }

    @Bean
    public XsdSchema reservasSchema() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/reservas.xsd"));
    }

    /**
     * Permite consultar el WSDL tanto en /ws/reservas.wsdl (Spring-WS)
     * como en /ws/reservas?wsdl (estilo JAX-WS).
     */
    @Bean
    public FilterRegistrationBean<Filter> wsdlQueryAliasFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setFilter((request, response, chain) -> {
            if (request instanceof HttpServletRequest httpReq
                    && "GET".equalsIgnoreCase(httpReq.getMethod())
                    && httpReq.getParameter("wsdl") != null) {
                String uri = httpReq.getRequestURI();
                if (uri.endsWith("/ws/reservas")) {
                    httpReq.getRequestDispatcher("/ws/reservas.wsdl").forward(request, response);
                    return;
                }
            }
            chain.doFilter(request, response);
        });
        registration.addUrlPatterns("/ws/reservas");
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST));
        registration.setOrder(1);
        return registration;
    }
}
