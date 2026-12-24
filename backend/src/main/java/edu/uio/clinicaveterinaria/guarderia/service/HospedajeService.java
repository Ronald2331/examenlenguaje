package edu.uio.clinicaveterinaria.guarderia.service;

import edu.uio.clinicaveterinaria.guarderia.dto.HospedajeRequest;
import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;

import java.util.List;

/** Contrato de negocio compartido por REST y SOAP para hospedajes caninos. */
public interface HospedajeService {
    List<Hospedaje> listarHospedajes(Long canilId, String estado);

    Hospedaje obtenerPorId(Long id);

    Hospedaje obtenerPorCodigo(String codigo);

    Hospedaje crearHospedaje(HospedajeRequest request);

    Hospedaje actualizarHospedaje(Long id, HospedajeRequest request);

    void eliminarHospedaje(Long id);
}
