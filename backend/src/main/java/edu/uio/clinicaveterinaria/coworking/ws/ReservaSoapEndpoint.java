package edu.uio.clinicaveterinaria.coworking.ws;

import edu.uio.clinicaveterinaria.coworking.config.CoworkingConfig;
import edu.uio.clinicaveterinaria.coworking.model.Reserva;
import edu.uio.clinicaveterinaria.coworking.service.ReservaNoEncontradaException;
import edu.uio.clinicaveterinaria.coworking.service.ReservaService;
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
 * Endpoint SOAP para consultar reservas por código usando el MISMO ReservaService que REST.
 * Devuelve datos reales de PostgreSQL o SOAP Fault si el código no existe.
 */
@Endpoint
public class ReservaSoapEndpoint {

    private static final String NS = CoworkingConfig.RESERVAS_NAMESPACE_URI;

    private final ReservaService reservaService;

    public ReservaSoapEndpoint(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @PayloadRoot(namespace = NS, localPart = "consultarReservaPorCodigoRequest")
    @ResponsePayload
    public Element consultarReservaPorCodigo(@RequestPayload Element request) {
        String codigo = textoElemento(request, "codigo");
        try {
            Reserva reserva = reservaService.obtenerPorCodigo(codigo);
            Document doc = nuevoDocumento();
            Element response = doc.createElementNS(NS, "consultarReservaPorCodigoResponse");
            response.appendChild(crearReservaElemento(doc, reserva));
            return response;
        } catch (IllegalArgumentException | ReservaNoEncontradaException e) {
            throw new SoapValidationException(e.getMessage());
        }
    }

    private Element crearReservaElemento(Document doc, Reserva r) {
        Element el = doc.createElementNS(NS, "reserva");
        agregarTexto(doc, el, "id", String.valueOf(r.getId()));
        agregarTexto(doc, el, "codigo", r.getCodigo());
        agregarTexto(doc, el, "responsable", r.getResponsable());
        agregarTexto(doc, el, "fecha", r.getFecha() != null ? r.getFecha().toString() : "");
        agregarTexto(doc, el, "personas", String.valueOf(r.getPersonas()));
        agregarTexto(doc, el, "valor", r.getValor() != null ? r.getValor().toPlainString() : "0.00");
        agregarTexto(doc, el, "estado", r.getEstado());
        agregarTexto(doc, el, "salaId", String.valueOf(r.getSalaId()));
        agregarTexto(doc, el, "salaNombre", r.getSalaNombre());
        agregarTexto(doc, el, "salaCapacidad", String.valueOf(r.getSalaCapacidad()));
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
