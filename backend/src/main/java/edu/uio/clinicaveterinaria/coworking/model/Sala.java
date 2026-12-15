package edu.uio.clinicaveterinaria.coworking.model;

/** Entidad de dominio que representa una sala de reunión del espacio coworking. */
public class Sala {
    private Long id;
    private String nombre;
    private int capacidad;

    public Sala() {
    }

    public Sala(Long id, String nombre, int capacidad) {
        this.id = id;
        this.nombre = nombre;
        this.capacidad = capacidad;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }
}
