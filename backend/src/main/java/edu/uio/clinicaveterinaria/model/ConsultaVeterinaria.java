package edu.uio.clinicaveterinaria.model;

/** Entidad principal: consulta veterinaria vinculada a la tabla especies mediante especieId. */
public class ConsultaVeterinaria {
    private final Long id;
    private final String mascota;
    private final String dueno;
    private final Long especieId;
    private final String especie;
    private final String motivo;

    public ConsultaVeterinaria(Long id, String mascota, String dueno, String especie, String motivo) {
        this(id, mascota, dueno, null, especie, motivo);
    }

    public ConsultaVeterinaria(Long id, String mascota, String dueno, Long especieId, String especie, String motivo) {
        this.id = id;
        this.mascota = mascota;
        this.dueno = dueno;
        this.especieId = especieId;
        this.especie = especie;
        this.motivo = motivo;
    }

    public Long getId() { return id; }
    public String getMascota() { return mascota; }
    public String getDueno() { return dueno; }
    public Long getEspecieId() { return especieId; }
    public String getEspecie() { return especie; }
    public String getMotivo() { return motivo; }
}
