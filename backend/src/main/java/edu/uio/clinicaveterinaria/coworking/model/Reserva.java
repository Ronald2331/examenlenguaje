package edu.uio.clinicaveterinaria.coworking.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entidad de dominio para una reserva de sala en el coworking. */
public class Reserva {
    private Long id;
    private String codigo;
    private String responsable;
    private LocalDate fecha;
    private int personas;
    private BigDecimal valor;
    private String estado;
    private Long salaId;
    private String salaNombre;
    private Integer salaCapacidad;

    public Reserva() {
    }

    public Reserva(
            Long id,
            String codigo,
            String responsable,
            LocalDate fecha,
            int personas,
            BigDecimal valor,
            String estado,
            Long salaId,
            String salaNombre,
            Integer salaCapacidad) {
        this.id = id;
        this.codigo = codigo;
        this.responsable = responsable;
        this.fecha = fecha;
        this.personas = personas;
        this.valor = valor;
        this.estado = estado;
        this.salaId = salaId;
        this.salaNombre = salaNombre;
        this.salaCapacidad = salaCapacidad;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(String responsable) {
        this.responsable = responsable;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public int getPersonas() {
        return personas;
    }

    public void setPersonas(int personas) {
        this.personas = personas;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Long getSalaId() {
        return salaId;
    }

    public void setSalaId(Long salaId) {
        this.salaId = salaId;
    }

    public String getSalaNombre() {
        return salaNombre;
    }

    public void setSalaNombre(String salaNombre) {
        this.salaNombre = salaNombre;
    }

    public Integer getSalaCapacidad() {
        return salaCapacidad;
    }

    public void setSalaCapacidad(Integer salaCapacidad) {
        this.salaCapacidad = salaCapacidad;
    }
}
