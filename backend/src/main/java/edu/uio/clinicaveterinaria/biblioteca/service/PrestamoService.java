package edu.uio.clinicaveterinaria.biblioteca.service;

import edu.uio.clinicaveterinaria.biblioteca.dto.PrestamoRequest;
import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;

import java.util.List;

/** Contrato de lógica de negocio para préstamos de libros (compartido por REST y SOAP). */
public interface PrestamoService {
    List<Prestamo> listarPrestamos(Long libroId, String estado);

    Prestamo obtenerPorId(Long id);

    Prestamo obtenerPorCodigo(String codigo);

    Prestamo crearPrestamo(PrestamoRequest request);

    Prestamo actualizarPrestamo(Long id, PrestamoRequest request);

    void eliminarPrestamo(Long id);
}
