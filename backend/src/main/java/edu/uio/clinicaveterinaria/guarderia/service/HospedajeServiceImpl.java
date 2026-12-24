package edu.uio.clinicaveterinaria.guarderia.service;

import edu.uio.clinicaveterinaria.guarderia.dto.HospedajeRequest;
import edu.uio.clinicaveterinaria.guarderia.model.Canil;
import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;
import edu.uio.clinicaveterinaria.guarderia.repository.CanilRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.HospedajeRepository;
import edu.uio.clinicaveterinaria.service.CedulaEcuatorianaValidator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Implementación de reglas de negocio para hospedajes de guardería canina.
 * Centraliza validaciones (incluyendo cédula ecuatoriana), capacidad del canil (HTTP 409) y unicidad de código.
 */
public class HospedajeServiceImpl implements HospedajeService {

    private final HospedajeRepository hospedajeRepository;
    private final CanilRepository canilRepository;

    public HospedajeServiceImpl(HospedajeRepository hospedajeRepository, CanilRepository canilRepository) {
        this.hospedajeRepository = hospedajeRepository;
        this.canilRepository = canilRepository;
    }

    @Override
    public List<Hospedaje> listarHospedajes(Long canilId, String estado) {
        return hospedajeRepository.findAll().stream()
                .filter(h -> canilId == null || canilId.equals(h.getCanilId()))
                .filter(h -> estado == null || estado.isBlank()
                        || h.getEstado().equalsIgnoreCase(estado.strip()))
                .toList();
    }

    @Override
    public Hospedaje obtenerPorId(Long id) {
        validarId(id);
        return hospedajeRepository.findById(id)
                .orElseThrow(() -> new HospedajeNoEncontradoException("No existe un hospedaje con id " + id + "."));
    }

    @Override
    public Hospedaje obtenerPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de hospedaje es obligatorio.");
        }
        String limpio = codigo.strip().toUpperCase(Locale.ROOT);
        return hospedajeRepository.findByCodigoIgnoreCase(limpio)
                .orElseThrow(() -> new HospedajeNoEncontradoException(
                        "No existe un hospedaje con el código '" + limpio + "'."));
    }

    @Override
    public synchronized Hospedaje crearHospedaje(HospedajeRequest request) {
        Hospedaje validado = validarYConstruir(request, null);
        if (hospedajeRepository.existsByCodigoIgnoreCase(validado.getCodigo(), null)) {
            throw new HospedajeConflictoException(
                    "Ya existe un hospedaje con el código '" + validado.getCodigo() + "'.");
        }
        return hospedajeRepository.save(validado);
    }

    @Override
    public synchronized Hospedaje actualizarHospedaje(Long id, HospedajeRequest request) {
        obtenerPorId(id);
        Hospedaje validado = validarYConstruir(request, id);
        if (hospedajeRepository.existsByCodigoIgnoreCase(validado.getCodigo(), id)) {
            throw new HospedajeConflictoException(
                    "Ya existe otro hospedaje con el código '" + validado.getCodigo() + "'.");
        }
        if (!hospedajeRepository.update(validado)) {
            throw new HospedajeNoEncontradoException("No existe un hospedaje con id " + id + ".");
        }
        return validado;
    }

    @Override
    public void eliminarHospedaje(Long id) {
        validarId(id);
        if (!hospedajeRepository.deleteById(id)) {
            throw new HospedajeNoEncontradoException("No existe un hospedaje con id " + id + ".");
        }
    }

    private Hospedaje validarYConstruir(HospedajeRequest request, Long id) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del hospedaje son obligatorios.");
        }
        String codigo = limpiarObligatorio(request.codigo(), "El código es obligatorio.").toUpperCase(Locale.ROOT);
        if (!codigo.matches("^HSP-[0-9]{4}$")) {
            throw new IllegalArgumentException("El código debe cumplir el formato HSP-0001.");
        }

        String mascota = limpiarObligatorio(request.mascota(), "El nombre de la mascota es obligatorio.");
        if (mascota.length() < 2 || mascota.length() > 100 || !mascota.matches("^[\\p{L}0-9][\\p{L}0-9 .'-]+$")) {
            throw new IllegalArgumentException("El nombre de la mascota debe tener entre 2 y 100 caracteres válidos.");
        }

        String dueno = limpiarObligatorio(request.dueno(), "El nombre del dueño es obligatorio.");
        if (dueno.length() < 2 || dueno.length() > 100 || !dueno.matches("^[\\p{L}][\\p{L} .'-]+$")) {
            throw new IllegalArgumentException("El dueño debe tener entre 2 y 100 caracteres alfabéticos.");
        }

        String cedula = CedulaEcuatorianaValidator.validarONormalizar(request.cedula());

        if (request.fechaIngreso() == null) {
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria.");
        }
        if (request.dias() == null || request.dias() < 1 || request.dias() > 30) {
            throw new IllegalArgumentException("Los días de hospedaje deben estar entre 1 y 30.");
        }
        if (request.valor() == null || request.valor().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El valor debe ser mayor o igual a 0.00.");
        }
        BigDecimal valorNormalizado = request.valor().setScale(2, RoundingMode.HALF_UP);

        String estado = limpiarObligatorio(request.estado(), "El estado es obligatorio.").toUpperCase(Locale.ROOT);
        if (!"ACTIVO".equals(estado) && !"FINALIZADO".equals(estado)) {
            throw new IllegalArgumentException("El estado debe ser ACTIVO o FINALIZADO.");
        }

        if (request.canilId() == null || request.canilId() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un canil válido.");
        }

        Canil canil = canilRepository.findById(request.canilId())
                .orElseThrow(() -> new CanilNoEncontradoException(
                        "No existe el canil seleccionado (id " + request.canilId() + ")."));

        // Regla de negocio Guardería Canina: un canil no puede superar su capacidad en hospedajes ACTIVOS (409)
        if ("ACTIVO".equals(estado)) {
            int activos = hospedajeRepository.countActivosByCanilId(canil.getId(), id);
            if (activos >= canil.getCapacidad()) {
                throw new HospedajeConflictoException(
                        "El canil \"" + canil.getNombre() + "\" alcanzó su capacidad máxima ("
                        + activos + "/" + canil.getCapacidad() + " hospedajes ACTIVOS).");
            }
        }

        return new Hospedaje(
                id,
                codigo,
                mascota,
                dueno,
                cedula,
                request.fechaIngreso(),
                request.dias(),
                valorNormalizado,
                estado,
                canil.getId(),
                canil.getNombre(),
                canil.getTamanio(),
                canil.getCapacidad(),
                canil.getTarifaDia());
    }

    private String limpiarObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip().replaceAll("\\s+", " ");
    }

    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de hospedaje no es válido.");
        }
    }
}
