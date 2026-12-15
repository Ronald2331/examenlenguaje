package edu.uio.clinicaveterinaria.coworking.service;

import edu.uio.clinicaveterinaria.coworking.dto.ReservaRequest;
import edu.uio.clinicaveterinaria.coworking.model.Reserva;
import edu.uio.clinicaveterinaria.coworking.model.Sala;
import edu.uio.clinicaveterinaria.coworking.repository.ReservaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.SalaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Implementación de reglas de negocio para reservas de coworking.
 * Centraliza validaciones, verificación de capacidad de sala (HTTP 409) y unicidad de código.
 */
public class ReservaServiceImpl implements ReservaService {

    private final ReservaRepository reservaRepository;
    private final SalaRepository salaRepository;

    public ReservaServiceImpl(ReservaRepository reservaRepository, SalaRepository salaRepository) {
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
    }

    @Override
    public List<Reserva> listarReservas(Long salaId, String estado) {
        List<Reserva> todas = reservaRepository.findAll();
        return todas.stream()
                .filter(r -> salaId == null || salaId.equals(r.getSalaId()))
                .filter(r -> estado == null || estado.isBlank()
                        || r.getEstado().equalsIgnoreCase(estado.strip()))
                .toList();
    }

    @Override
    public Reserva obtenerPorId(Long id) {
        validarId(id);
        return reservaRepository.findById(id)
                .orElseThrow(() -> new ReservaNoEncontradaException("No existe una reserva con id " + id + "."));
    }

    @Override
    public Reserva obtenerPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de reserva es obligatorio.");
        }
        String limpio = codigo.strip().toUpperCase(Locale.ROOT);
        return reservaRepository.findByCodigoIgnoreCase(limpio)
                .orElseThrow(() -> new ReservaNoEncontradaException(
                        "No existe una reserva con el código '" + limpio + "'."));
    }

    @Override
    public synchronized Reserva crearReserva(ReservaRequest request) {
        Reserva validada = validarYConstruir(request, null);
        if (reservaRepository.existsByCodigoIgnoreCase(validada.getCodigo(), null)) {
            throw new ReservaConflictoException(
                    "Ya existe una reserva con el código '" + validada.getCodigo() + "'.");
        }
        return reservaRepository.save(validada);
    }

    @Override
    public synchronized Reserva actualizarReserva(Long id, ReservaRequest request) {
        obtenerPorId(id);
        Reserva validada = validarYConstruir(request, id);
        if (reservaRepository.existsByCodigoIgnoreCase(validada.getCodigo(), id)) {
            throw new ReservaConflictoException(
                    "Ya existe otra reserva con el código '" + validada.getCodigo() + "'.");
        }
        if (!reservaRepository.update(validada)) {
            throw new ReservaNoEncontradaException("No existe una reserva con id " + id + ".");
        }
        return validada;
    }

    @Override
    public void eliminarReserva(Long id) {
        validarId(id);
        if (!reservaRepository.deleteById(id)) {
            throw new ReservaNoEncontradaException("No existe una reserva con id " + id + ".");
        }
    }

    private Reserva validarYConstruir(ReservaRequest request, Long id) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos de la reserva son obligatorios.");
        }
        String codigo = limpiarObligatorio(request.codigo(), "El código es obligatorio.").toUpperCase(Locale.ROOT);
        if (!codigo.matches("^RES-[0-9]{4}$")) {
            throw new IllegalArgumentException("El código debe cumplir el formato RES-0001.");
        }

        String responsable = limpiarObligatorio(request.responsable(), "El responsable es obligatorio.");
        if (responsable.length() < 2 || responsable.length() > 100
                || !responsable.matches("^[\\p{L}][\\p{L} .'-]+$")) {
            throw new IllegalArgumentException("El responsable debe tener entre 2 y 100 caracteres alfabéticos.");
        }

        if (request.fecha() == null) {
            throw new IllegalArgumentException("La fecha de la reserva es obligatoria.");
        }
        if (request.personas() == null || request.personas() <= 0) {
            throw new IllegalArgumentException("El número de personas debe ser mayor a 0.");
        }
        if (request.valor() == null || request.valor().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El valor debe ser mayor o igual a 0.00.");
        }
        BigDecimal valorNormalizado = request.valor().setScale(2, RoundingMode.HALF_UP);

        String estado = limpiarObligatorio(request.estado(), "El estado es obligatorio.").toUpperCase(Locale.ROOT);
        if (!"CONFIRMADA".equals(estado) && !"CANCELADA".equals(estado)) {
            throw new IllegalArgumentException("El estado debe ser CONFIRMADA o CANCELADA.");
        }

        if (request.salaId() == null || request.salaId() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar una sala válida.");
        }

        Sala sala = salaRepository.findById(request.salaId())
                .orElseThrow(() -> new SalaNoEncontradaException(
                        "No existe la sala seleccionada (id " + request.salaId() + ")."));

        // Regla de negocio Tema 6: el número de personas no puede superar la capacidad de la sala elegida (409)
        if (request.personas() > sala.getCapacidad()) {
            throw new ReservaConflictoException(
                    "El número de personas (" + request.personas()
                    + ") supera la capacidad máxima de la sala \"" + sala.getNombre()
                    + "\" (" + sala.getCapacidad() + " personas).");
        }

        return new Reserva(
                id,
                codigo,
                responsable,
                request.fecha(),
                request.personas(),
                valorNormalizado,
                estado,
                sala.getId(),
                sala.getNombre(),
                sala.getCapacidad());
    }

    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser mayor a cero.");
        }
    }

    private String limpiarObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
