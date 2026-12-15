package edu.uio.clinicaveterinaria.ws;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

/**
 * Publica el servicio SOAP y su WSDL dinámico en:
 *  - WSDL: http://localhost:8080/clinica-veterinaria/ws/consultas.wsdl
 *  - Endpoint SOAP: http://localhost:8080/clinica-veterinaria/ws
 */
@EnableWs
@Configuration
public class WebServiceConfig {

    public static final String NAMESPACE_URI = "http://uio.edu/clinicaveterinaria/ws";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean(name = "consultas")
    public DefaultWsdl11Definition defaultWsdl11Definition(XsdSchema consultasSchema) {
        DefaultWsdl11Definition wsdl11 = new DefaultWsdl11Definition();
        wsdl11.setPortTypeName("ConsultasPort");
        wsdl11.setLocationUri("/ws");
        wsdl11.setTargetNamespace(NAMESPACE_URI);
        wsdl11.setSchema(consultasSchema);
        return wsdl11;
    }

    @Bean
    public XsdSchema consultasSchema() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/consultas.xsd"));
    }
}
