package edu.uio.clinicaveterinaria.biblioteca.ws;

import edu.uio.clinicaveterinaria.biblioteca.config.BibliotecaConfig;
import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoNoEncontradoException;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoService;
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
 * Endpoint SOAP para consultar préstamos por código usando el MISMO PrestamoService que REST.
 * Devuelve datos reales de PostgreSQL o SOAP Fault si el código no existe.
 */
@Endpoint
public class PrestamoSoapEndpoint {

    private static final String NS = BibliotecaConfig.PRESTAMOS_NAMESPACE_URI;

    private final PrestamoService prestamoService;

    public PrestamoSoapEndpoint(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @PayloadRoot(namespace = NS, localPart = "consultarPrestamoPorCodigoRequest")
    @ResponsePayload
    public Element consultarPrestamoPorCodigo(@RequestPayload Element request) {
        String codigo = textoElemento(request, "codigo");
        try {
            Prestamo prestamo = prestamoService.obtenerPorCodigo(codigo);
            Document doc = nuevoDocumento();
            Element response = doc.createElementNS(NS, "consultarPrestamoPorCodigoResponse");
            response.appendChild(crearPrestamoElemento(doc, prestamo));
            return response;
        } catch (IllegalArgumentException | PrestamoNoEncontradoException e) {
            throw new SoapValidationException(e.getMessage());
        }
    }

    private Element crearPrestamoElemento(Document doc, Prestamo p) {
        Element el = doc.createElementNS(NS, "prestamo");
        agregarTexto(doc, el, "id", String.valueOf(p.getId()));
        agregarTexto(doc, el, "codigo", p.getCodigo());
        agregarTexto(doc, el, "lector", p.getLector());
        agregarTexto(doc, el, "cedula", p.getCedula());
        agregarTexto(doc, el, "fechaPrestamo", p.getFechaPrestamo() != null ? p.getFechaPrestamo().toString() : "");
        agregarTexto(doc, el, "dias", String.valueOf(p.getDias()));
        agregarTexto(doc, el, "valor", p.getValor() != null ? p.getValor().toPlainString() : "0.00");
        agregarTexto(doc, el, "estado", p.getEstado());
        agregarTexto(doc, el, "libroId", String.valueOf(p.getLibroId()));
        agregarTexto(doc, el, "libroTitulo", p.getLibroTitulo());
        agregarTexto(doc, el, "libroAutor", p.getLibroAutor());
        agregarTexto(doc, el, "libroEjemplares", String.valueOf(p.getLibroEjemplares()));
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
