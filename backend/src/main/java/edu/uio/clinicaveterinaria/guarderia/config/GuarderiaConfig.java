package edu.uio.clinicaveterinaria.guarderia.config;

import edu.uio.clinicaveterinaria.guarderia.repository.CanilRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.HospedajeRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.JdbcCanilRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.JdbcHospedajeRepository;
import edu.uio.clinicaveterinaria.guarderia.service.CanilService;
import edu.uio.clinicaveterinaria.guarderia.service.CanilServiceImpl;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeService;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeServiceImpl;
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

/** Configuración de beans del módulo Guardería Canina (capas Service/Repository y WSDL SOAP). */
@Configuration
public class GuarderiaConfig {

    public static final String HOSPEDAJES_NAMESPACE_URI = "http://uio.edu/clinicaveterinaria/guarderia/ws";

    @Bean
    public CanilRepository canilRepository(DataSource dataSource) {
        return new JdbcCanilRepository(dataSource);
    }

    @Bean
    public HospedajeRepository hospedajeRepository(DataSource dataSource) {
        return new JdbcHospedajeRepository(dataSource);
    }

    @Bean
    public CanilService canilService(CanilRepository canilRepository) {
        return new CanilServiceImpl(canilRepository);
    }

    @Bean
    public HospedajeService hospedajeService(HospedajeRepository hospedajeRepository, CanilRepository canilRepository) {
        return new HospedajeServiceImpl(hospedajeRepository, canilRepository);
    }

    @Bean(name = "hospedajes")
    public DefaultWsdl11Definition hospedajesWsdl(XsdSchema hospedajesSchema) {
        DefaultWsdl11Definition wsdl11 = new DefaultWsdl11Definition();
        wsdl11.setPortTypeName("HospedajesPort");
        wsdl11.setLocationUri("/ws");
        wsdl11.setTargetNamespace(HOSPEDAJES_NAMESPACE_URI);
        wsdl11.setSchema(hospedajesSchema);
        return wsdl11;
    }

    @Bean
    public XsdSchema hospedajesSchema() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/hospedajes.xsd"));
    }

    /**
     * Permite consultar el WSDL tanto en /ws/hospedajes.wsdl (Spring-WS)
     * como en /ws/hospedajes?wsdl (estilo JAX-WS).
     */
    @Bean
    public FilterRegistrationBean<Filter> wsdlQueryAliasFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setFilter((request, response, chain) -> {
            if (request instanceof HttpServletRequest httpReq
                    && "GET".equalsIgnoreCase(httpReq.getMethod())
                    && httpReq.getParameter("wsdl") != null) {
                String uri = httpReq.getRequestURI();
                if (uri.endsWith("/ws/hospedajes")) {
                    httpReq.getRequestDispatcher("/ws/hospedajes.wsdl").forward(request, response);
                    return;
                }
            }
            chain.doFilter(request, response);
        });
        registration.addUrlPatterns("/ws/hospedajes");
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST));
        registration.setOrder(1);
        return registration;
    }
}
