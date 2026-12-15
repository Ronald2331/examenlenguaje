package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import edu.uio.clinicaveterinaria.model.Especie;
import edu.uio.clinicaveterinaria.repository.ConsultaRepository;
import edu.uio.clinicaveterinaria.repository.EspecieRepository;

import java.util.List;
import java.util.Locale;

/** Lógica de negocio desacoplada de HTTP, SOAP y JDBC; valida reglas y FK de especies. */
public class ConsultaServiceImpl implements ConsultaService {
    private static final List<String> ESPECIES_DEFECTO = List.of("Perro", "Gato", "Ave", "Conejo", "Otro");

    private final ConsultaRepository repository;
    private final EspecieRepository especieRepository;

    public ConsultaServiceImpl(ConsultaRepository repository) {
        this(repository, null);
    }

    public ConsultaServiceImpl(ConsultaRepository repository, EspecieRepository especieRepository) {
        this.repository = repository;
        this.especieRepository = especieRepository;
    }

    @Override
    public List<ConsultaVeterinaria> listarConsultas(String filtroEspecie) {
        List<ConsultaVeterinaria> registros = repository.findAll();
        if (filtroEspecie == null || filtroEspecie.isBlank()) return registros;
        String filtro = filtroEspecie.strip().toLowerCase(Locale.ROOT);
        return registros.stream().filter(c -> c.getEspecie().toLowerCase(Locale.ROOT).contains(filtro)).toList();
    }

    @Override
    public ConsultaVeterinaria obtenerConsulta(Long id) {
        validarId(id);
        return repository.findById(id).orElseThrow(
                () -> new ConsultaNoEncontradaException("No existe una consulta con id " + id));
    }

    @Override
    public synchronized ConsultaVeterinaria registrarConsulta(ConsultaRequest request) {
        ConsultaVeterinaria datos = validar(request);
        if (repository.existsDuplicate(datos.getMascota(), datos.getDueno(), datos.getEspecie(), datos.getMotivo())) {
            throw new ConsultaDuplicadaException("Ya existe una consulta con esos mismos datos");
        }
        return repository.save(datos);
    }

    @Override
    public ConsultaVeterinaria registrarConsulta(String mascota, String dueno, String especie, String motivo) {
        return registrarConsulta(new ConsultaRequest(mascota, dueno, null, especie, motivo));
    }

    @Override
    public synchronized ConsultaVeterinaria actualizarConsulta(Long id, ConsultaRequest request) {
        obtenerConsulta(id);
        ConsultaVeterinaria datos = validar(request);
        if (repository.existsDuplicateExceptId(datos.getMascota(), datos.getDueno(), datos.getEspecie(),
                datos.getMotivo(), id)) {
            throw new ConsultaDuplicadaException("Ya existe otra consulta con esos mismos datos");
        }
        ConsultaVeterinaria modificada = new ConsultaVeterinaria(
                id, datos.getMascota(), datos.getDueno(), datos.getEspecieId(), datos.getEspecie(), datos.getMotivo());
        if (!repository.update(modificada)) {
            throw new ConsultaNoEncontradaException("No existe una consulta con id " + id);
        }
        return modificada;
    }

    @Override
    public void eliminarConsulta(Long id) {
        validarId(id);
        if (!repository.deleteById(id)) {
            throw new ConsultaNoEncontradaException("No existe una consulta con id " + id);
        }
    }

    private ConsultaVeterinaria validar(ConsultaRequest request) {
        if (request == null) throw new IllegalArgumentException("Los datos de la consulta son obligatorios");
        String mascota = obligatorio(request.mascota(), "El nombre de la mascota es obligatorio", 60);
        String dueno = obligatorio(request.dueno(), "El nombre del dueño es obligatorio", 80);
        String motivo = obligatorio(request.motivo(), "El motivo es obligatorio", 250);

        if (!mascota.matches("[\\p{L}0-9][\\p{L}0-9 .'-]*")) {
            throw new IllegalArgumentException("El nombre de la mascota contiene caracteres no válidos");
        }
        if (!dueno.matches("[\\p{L}][\\p{L} .'-]+")) {
            throw new IllegalArgumentException("El nombre del dueño debe contener letras y espacios");
        }
        if (motivo.length() < 5) {
            throw new IllegalArgumentException("El motivo debe tener al menos 5 caracteres");
        }

        EspecieResuelta especieResuelta = resolverEspecie(request.especieId(), request.especie());
        return new ConsultaVeterinaria(
                null, mascota, dueno, especieResuelta.id(), especieResuelta.nombre(), motivo);
    }

    private EspecieResuelta resolverEspecie(Long especieId, String especieNombre) {
        if (especieRepository != null) {
            if (especieId != null) {
                Especie esp = especieRepository.findById(especieId)
                        .orElseThrow(() -> new IllegalArgumentException("La especie seleccionada no existe (ID: " + especieId + ")"));
                return new EspecieResuelta(esp.getId(), esp.getNombre());
            }
            String nombreLimpio = obligatorio(especieNombre, "La especie es obligatoria", 30);
            Especie esp = especieRepository.findByNombreIgnoreCase(nombreLimpio)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Seleccione una especie válida: Perro, Gato, Ave, Conejo u Otro"));
            return new EspecieResuelta(esp.getId(), esp.getNombre());
        }

        String especieLimpia = obligatorio(especieNombre, "La especie es obligatoria", 30);
        String canonica = ESPECIES_DEFECTO.stream()
                .filter(s -> s.equalsIgnoreCase(especieLimpia))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Seleccione una especie válida: Perro, Gato, Ave, Conejo u Otro"));
        return new EspecieResuelta(especieId, canonica);
    }

    private String obligatorio(String valor, String mensaje, int maximo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(mensaje);
        String limpio = valor.strip().replaceAll("\\s+", " ");
        if (limpio.length() > maximo)
            throw new IllegalArgumentException("El campo excede el máximo de " + maximo + " caracteres");
        return limpio;
    }

    private void validarId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("El id debe ser un entero positivo");
    }

    private record EspecieResuelta(Long id, String nombre) { }
}
