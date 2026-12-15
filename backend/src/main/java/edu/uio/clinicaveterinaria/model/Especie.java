package edu.uio.clinicaveterinaria.model;

/** Catálogo maestro de especies atendidas en la clínica (tabla relacionada). */
public class Especie {
    private final Long id;
    private final String nombre;
    private final String descripcion;
    private final boolean activo;

    public Especie(Long id, String nombre, String descripcion, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.activo = activo;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public boolean isActivo() { return activo; }
}
