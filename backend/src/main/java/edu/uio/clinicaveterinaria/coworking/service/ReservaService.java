package edu.uio.clinicaveterinaria.coworking.service;

import edu.uio.clinicaveterinaria.coworking.dto.ReservaRequest;
import edu.uio.clinicaveterinaria.coworking.model.Reserva;

import java.util.List;

/** Contrato de lógica de negocio para reservas de salas (compartido por REST y SOAP). */
public interface ReservaService {
    List<Reserva> listarReservas(Long salaId, String estado);

    Reserva obtenerPorId(Long id);

    Reserva obtenerPorCodigo(String codigo);

    Reserva crearReserva(ReservaRequest request);

    Reserva actualizarReserva(Long id, ReservaRequest request);

    void eliminarReserva(Long id);
}
