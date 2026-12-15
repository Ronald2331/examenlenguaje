package edu.uio.clinicaveterinaria.ws;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import edu.uio.clinicaveterinaria.service.ConsultaDuplicadaException;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Endpoint SOAP que reutiliza la misma interfaz ConsultaService y las mismas reglas de Bean Validation.
 */
@Endpoint
public class ConsultaSoapEndpoint {

    private static final String NS = WebServiceConfig.NAMESPACE_URI;

    private final ConsultaService consultaService;
    private final Validator validator;

    public ConsultaSoapEndpoint(ConsultaService consultaService, Validator validator) {
        this.consultaService = consultaService;
        this.validator = validator;
    }

    @PayloadRoot(namespace = NS, localPart = "consultarConsultasRequest")
    @ResponsePayload
    public Element consultarConsultas(@RequestPayload Element request) {
        String filtroEspecie = textoElemento(request, "especie");
        List<ConsultaVeterinaria> lista = consultaService.listarConsultas(filtroEspecie);

        Document doc = nuevoDocumento();
        Element response = doc.createElementNS(NS, "consultarConsultasResponse");
        agregarTexto(doc, response, "total", String.valueOf(lista.size()));
        for (ConsultaVeterinaria c : lista) {
            response.appendChild(crearConsultaElemento(doc, "consultas", c));
        }
        return response;
    }

    @PayloadRoot(namespace = NS, localPart = "registrarConsultaRequest")
    @ResponsePayload
    public Element registrarConsulta(@RequestPayload Element request) {
        ConsultaRequest dto = new ConsultaRequest(
                textoElemento(request, "mascota"),
                textoElemento(request, "dueno"),
                null,
                textoElemento(request, "especie"),
                textoElemento(request, "motivo"));

        // Valida con exactamente las mismas reglas Bean Validation que REST
        Set<ConstraintViolation<ConsultaRequest>> violaciones = validator.validate(dto);
        if (!violaciones.isEmpty()) {
            String detalle = violaciones.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));
            throw new SoapValidationException("Validación SOAP fallida: " + detalle);
        }

        try {
            ConsultaVeterinaria creada = consultaService.registrarConsulta(dto);
            Document doc = nuevoDocumento();
            Element response = doc.createElementNS(NS, "registrarConsultaResponse");
            agregarTexto(doc, response, "mensaje", "Consulta registrada correctamente vía SOAP.");
            response.appendChild(crearConsultaElemento(doc, "consulta", creada));
            return response;
        } catch (IllegalArgumentException | ConsultaDuplicadaException e) {
            throw new SoapValidationException(e.getMessage());
        }
    }

    private Element crearConsultaElemento(Document doc, String tagName, ConsultaVeterinaria c) {
        Element el = doc.createElementNS(NS, tagName);
        agregarTexto(doc, el, "id", String.valueOf(c.getId()));
        agregarTexto(doc, el, "mascota", c.getMascota());
        agregarTexto(doc, el, "dueno", c.getDueno());
        if (c.getEspecieId() != null) {
            agregarTexto(doc, el, "especieId", String.valueOf(c.getEspecieId()));
        }
        agregarTexto(doc, el, "especie", c.getEspecie());
        agregarTexto(doc, el, "motivo", c.getMotivo());
        return el;
    }

    private String textoElemento(Element parent, String localName) {
        if (parent == null) return "";
        NodeList list = parent.getElementsByTagNameNS("*", localName);
        if (list.getLength() == 0) {
            list = parent.getElementsByTagName(localName);
        }
        if (list.getLength() == 0) return "";
        String text = list.item(0).getTextContent();
        return text == null ? "" : text.trim();
    }

    private void agregarTexto(Document doc, Element parent, String tagName, String value) {
        Element child = doc.createElementNS(NS, tagName);
        child.setTextContent(value == null ? "" : value);
        parent.appendChild(child);
    }

    private Document nuevoDocumento() {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            return factory.newDocumentBuilder().newDocument();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("No se pudo construir la respuesta XML SOAP", e);
        }
    }
}
