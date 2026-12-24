package edu.uio.clinicaveterinaria.guarderia.model;

import java.math.BigDecimal;

/** Entidad de dominio para un canil o suite de hospedaje en la guardería canina. */
public class Canil {
    private Long id;
    private String nombre;
    private String tamanio;
    private int capacidad;
    private BigDecimal tarifaDia;

    public Canil() {
    }

    public Canil(Long id, String nombre, String tamanio, int capacidad, BigDecimal tarifaDia) {
        this.id = id;
        this.nombre = nombre;
        this.tamanio = tamanio;
        this.capacidad = capacidad;
        this.tarifaDia = tarifaDia;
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

    public String getTamanio() {
        return tamanio;
    }

    public void setTamanio(String tamanio) {
        this.tamanio = tamanio;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public BigDecimal getTarifaDia() {
        return tarifaDia;
    }

    public void setTarifaDia(BigDecimal tarifaDia) {
        this.tarifaDia = tarifaDia;
    }
}
