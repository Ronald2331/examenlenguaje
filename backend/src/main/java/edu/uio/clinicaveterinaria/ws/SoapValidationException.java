package edu.uio.clinicaveterinaria.ws;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/** Genera un SOAP Fault (Client) cuando la petición SOAP tiene datos inválidos o duplicados. */
@SoapFault(faultCode = FaultCode.CLIENT)
public class SoapValidationException extends RuntimeException {
    public SoapValidationException(String message) {
        super(message);
    }
}
