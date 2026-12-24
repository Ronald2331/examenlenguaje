package edu.uio.clinicaveterinaria.guarderia.ws;

import edu.uio.clinicaveterinaria.guarderia.config.GuarderiaConfig;
import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeNoEncontradoException;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeService;
import edu.uio.clinicaveterinaria.ws.SoapValidationException;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Endpoint SOAP para consultar hospedajes por código usando el MISMO HospedajeService que REST.
 * Devuelve datos reales de PostgreSQL o SOAP Fault si el código no existe.
 */
@Endpoint
public class HospedajeSoapEndpoint {

    private static final String NS = GuarderiaConfig.HOSPEDAJES_NAMESPACE_URI;

    private final HospedajeService hospedajeService;

    public HospedajeSoapEndpoint(HospedajeService hospedajeService) {
        this.hospedajeService = hospedajeService;
    }

    @PayloadRoot(namespace = NS, localPart = "consultarHospedajePorCodigoRequest")
    @ResponsePayload
    public Element consultarHospedajePorCodigo(@RequestPayload Element request) {
        String codigo = textoElemento(request, "codigo");
        try {
            Hospedaje hospedaje = hospedajeService.obtenerPorCodigo(codigo);
            Document doc = nuevoDocumento();
            Element response = doc.createElementNS(NS, "consultarHospedajePorCodigoResponse");
            response.appendChild(crearHospedajeElemento(doc, hospedaje));
            return response;
        } catch (IllegalArgumentException | HospedajeNoEncontradoException e) {
            throw new SoapValidationException(e.getMessage());
        }
    }

    private Element crearHospedajeElemento(Document doc, Hospedaje h) {
        Element el = doc.createElementNS(NS, "hospedaje");
        agregarTexto(doc, el, "id", String.valueOf(h.getId()));
        agregarTexto(doc, el, "codigo", h.getCodigo());
        agregarTexto(doc, el, "mascota", h.getMascota());
        agregarTexto(doc, el, "dueno", h.getDueno());
        agregarTexto(doc, el, "cedula", h.getCedula());
        agregarTexto(doc, el, "fechaIngreso", h.getFechaIngreso() != null ? h.getFechaIngreso().toString() : "");
        agregarTexto(doc, el, "dias", String.valueOf(h.getDias()));
        agregarTexto(doc, el, "valor", h.getValor() != null ? h.getValor().toPlainString() : "0.00");
        agregarTexto(doc, el, "estado", h.getEstado());
        agregarTexto(doc, el, "canilId", String.valueOf(h.getCanilId()));
        agregarTexto(doc, el, "canilNombre", h.getCanilNombre());
        agregarTexto(doc, el, "canilTamanio", h.getCanilTamanio());
        agregarTexto(doc, el, "canilCapacidad", String.valueOf(h.getCanilCapacidad()));
        agregarTexto(doc, el, "canilTarifaDia", h.getCanilTarifaDia() != null ? h.getCanilTarifaDia().toPlainString() : "0.00");
        return el;
    }

    private String textoElemento(Element parent, String localName) {
        if (parent == null) {
            return "";
        }
        NodeList list = parent.getElementsByTagNameNS("*", localName);
        if (list.getLength() == 0) {
            list = parent.getElementsByTagName(localName);
        }
        if (list.getLength() == 0) {
            return "";
        }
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
            throw new IllegalStateException("No se pudo construir el documento XML SOAP.", e);
        }
    }
}
