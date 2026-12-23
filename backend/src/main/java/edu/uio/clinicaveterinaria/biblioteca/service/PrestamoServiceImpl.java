package edu.uio.clinicaveterinaria.biblioteca.service;

import edu.uio.clinicaveterinaria.biblioteca.dto.PrestamoRequest;
import edu.uio.clinicaveterinaria.biblioteca.model.Libro;
import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;
import edu.uio.clinicaveterinaria.biblioteca.repository.LibroRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.PrestamoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Implementación de reglas de negocio para préstamos de biblioteca.
 * Centraliza validaciones, disponibilidad de ejemplares (HTTP 409) y unicidad de código.
 */
public class PrestamoServiceImpl implements PrestamoService {

    private final PrestamoRepository prestamoRepository;
    private final LibroRepository libroRepository;

    public PrestamoServiceImpl(PrestamoRepository prestamoRepository, LibroRepository libroRepository) {
        this.prestamoRepository = prestamoRepository;
        this.libroRepository = libroRepository;
    }

    @Override
    public List<Prestamo> listarPrestamos(Long libroId, String estado) {
        return prestamoRepository.findAll().stream()
                .filter(p -> libroId == null || libroId.equals(p.getLibroId()))
                .filter(p -> estado == null || estado.isBlank()
                        || p.getEstado().equalsIgnoreCase(estado.strip()))
                .toList();
    }

    @Override
    public Prestamo obtenerPorId(Long id) {
        validarId(id);
        return prestamoRepository.findById(id)
                .orElseThrow(() -> new PrestamoNoEncontradoException("No existe un préstamo con id " + id + "."));
    }

    @Override
    public Prestamo obtenerPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de préstamo es obligatorio.");
        }
        String limpio = codigo.strip().toUpperCase(Locale.ROOT);
        return prestamoRepository.findByCodigoIgnoreCase(limpio)
                .orElseThrow(() -> new PrestamoNoEncontradoException(
                        "No existe un préstamo con el código '" + limpio + "'."));
    }

    @Override
    public synchronized Prestamo crearPrestamo(PrestamoRequest request) {
        Prestamo validado = validarYConstruir(request, null);
        if (prestamoRepository.existsByCodigoIgnoreCase(validado.getCodigo(), null)) {
            throw new PrestamoConflictoException(
                    "Ya existe un préstamo con el código '" + validado.getCodigo() + "'.");
        }
        return prestamoRepository.save(validado);
    }

    @Override
    public synchronized Prestamo actualizarPrestamo(Long id, PrestamoRequest request) {
        obtenerPorId(id);
        Prestamo validado = validarYConstruir(request, id);
        if (prestamoRepository.existsByCodigoIgnoreCase(validado.getCodigo(), id)) {
            throw new PrestamoConflictoException(
                    "Ya existe otro préstamo con el código '" + validado.getCodigo() + "'.");
        }
        if (!prestamoRepository.update(validado)) {
            throw new PrestamoNoEncontradoException("No existe un préstamo con id " + id + ".");
        }
        return validado;
    }

    @Override
    public void eliminarPrestamo(Long id) {
        validarId(id);
        if (!prestamoRepository.deleteById(id)) {
            throw new PrestamoNoEncontradoException("No existe un préstamo con id " + id + ".");
        }
    }

    private Prestamo validarYConstruir(PrestamoRequest request, Long id) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del préstamo son obligatorios.");
        }
        String codigo = limpiarObligatorio(request.codigo(), "El código es obligatorio.").toUpperCase(Locale.ROOT);
        if (!codigo.matches("^PRE-[0-9]{4}$")) {
            throw new IllegalArgumentException("El código debe cumplir el formato PRE-0001.");
        }

        String lector = limpiarObligatorio(request.lector(), "El nombre del lector es obligatorio.");
        if (lector.length() < 2 || lector.length() > 100 || !lector.matches("^[\\p{L}][\\p{L} .'-]+$")) {
            throw new IllegalArgumentException("El lector debe tener entre 2 y 100 caracteres alfabéticos.");
        }

        String cedula = limpiarObligatorio(request.cedula(), "La cédula es obligatoria.");
        if (!cedula.matches("^[0-9]{10}$")) {
            throw new IllegalArgumentException("La cédula debe tener exactamente 10 dígitos.");
        }

        if (request.fechaPrestamo() == null) {
            throw new IllegalArgumentException("La fecha de préstamo es obligatoria.");
        }
        if (request.dias() == null || request.dias() < 1 || request.dias() > 30) {
            throw new IllegalArgumentException("Los días de préstamo deben estar entre 1 y 30.");
        }
        if (request.valor() == null || request.valor().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El valor debe ser mayor o igual a 0.00.");
        }
        BigDecimal valorNormalizado = request.valor().setScale(2, RoundingMode.HALF_UP);

        String estado = limpiarObligatorio(request.estado(), "El estado es obligatorio.").toUpperCase(Locale.ROOT);
        if (!"ACTIVO".equals(estado) && !"DEVUELTO".equals(estado)) {
            throw new IllegalArgumentException("El estado debe ser ACTIVO o DEVUELTO.");
        }

        if (request.libroId() == null || request.libroId() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un libro válido.");
        }

        Libro libro = libroRepository.findById(request.libroId())
                .orElseThrow(() -> new LibroNoEncontradoException(
                        "No existe el libro seleccionado (id " + request.libroId() + ")."));

        // Regla de negocio Biblioteca: no se puede registrar préstamo ACTIVO sin ejemplares disponibles (409)
        if ("ACTIVO".equals(estado)) {
            int activos = prestamoRepository.countActivosByLibroId(libro.getId(), id);
            if (activos >= libro.getEjemplares()) {
                throw new PrestamoConflictoException(
                        "El libro \"" + libro.getTitulo() + "\" no tiene ejemplares disponibles ("
                        + activos + "/" + libro.getEjemplares() + " préstamos ACTIVOS).");
            }
        }

        return new Prestamo(
                id,
                codigo,
                lector,
                cedula,
                request.fechaPrestamo(),
                request.dias(),
                valorNormalizado,
                estado,
                libro.getId(),
                libro.getTitulo(),
                libro.getAutor(),
                libro.getEjemplares());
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
