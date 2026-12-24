package edu.uio.clinicaveterinaria.guarderia.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entidad de dominio para un hospedaje canino en la guardería. */
public class Hospedaje {
    private Long id;
    private String codigo;
    private String mascota;
    private String dueno;
    private String cedula;
    private LocalDate fechaIngreso;
    private int dias;
    private BigDecimal valor;
    private String estado;
    private Long canilId;
    private String canilNombre;
    private String canilTamanio;
    private Integer canilCapacidad;
    private BigDecimal canilTarifaDia;

    public Hospedaje() {
    }

    public Hospedaje(
            Long id,
            String codigo,
            String mascota,
            String dueno,
            String cedula,
            LocalDate fechaIngreso,
            int dias,
            BigDecimal valor,
            String estado,
            Long canilId,
            String canilNombre,
            String canilTamanio,
            Integer canilCapacidad,
            BigDecimal canilTarifaDia) {
        this.id = id;
        this.codigo = codigo;
        this.mascota = mascota;
        this.dueno = dueno;
        this.cedula = cedula;
        this.fechaIngreso = fechaIngreso;
        this.dias = dias;
        this.valor = valor;
        this.estado = estado;
        this.canilId = canilId;
        this.canilNombre = canilNombre;
        this.canilTamanio = canilTamanio;
        this.canilCapacidad = canilCapacidad;
        this.canilTarifaDia = canilTarifaDia;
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

    public String getMascota() {
        return mascota;
    }

    public void setMascota(String mascota) {
        this.mascota = mascota;
    }

    public String getDueno() {
        return dueno;
    }

    public void setDueno(String dueno) {
        this.dueno = dueno;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDate fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public int getDias() {
        return dias;
    }

    public void setDias(int dias) {
        this.dias = dias;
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

    public Long getCanilId() {
        return canilId;
    }

    public void setCanilId(Long canilId) {
        this.canilId = canilId;
    }

    public String getCanilNombre() {
        return canilNombre;
    }

    public void setCanilNombre(String canilNombre) {
        this.canilNombre = canilNombre;
    }

    public String getCanilTamanio() {
        return canilTamanio;
    }

    public void setCanilTamanio(String canilTamanio) {
        this.canilTamanio = canilTamanio;
    }

    public Integer getCanilCapacidad() {
        return canilCapacidad;
    }

    public void setCanilCapacidad(Integer canilCapacidad) {
        this.canilCapacidad = canilCapacidad;
    }

    public BigDecimal getCanilTarifaDia() {
        return canilTarifaDia;
    }

    public void setCanilTarifaDia(BigDecimal canilTarifaDia) {
        this.canilTarifaDia = canilTarifaDia;
    }
}
