package edu.uio.clinicaveterinaria.biblioteca.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entidad de dominio para un préstamo de libro en la biblioteca. */
public class Prestamo {
    private Long id;
    private String codigo;
    private String lector;
    private String cedula;
    private LocalDate fechaPrestamo;
    private int dias;
    private BigDecimal valor;
    private String estado;
    private Long libroId;
    private String libroTitulo;
    private String libroAutor;
    private Integer libroEjemplares;

    public Prestamo() {
    }

    public Prestamo(
            Long id,
            String codigo,
            String lector,
            String cedula,
            LocalDate fechaPrestamo,
            int dias,
            BigDecimal valor,
            String estado,
            Long libroId,
            String libroTitulo,
            String libroAutor,
            Integer libroEjemplares) {
        this.id = id;
        this.codigo = codigo;
        this.lector = lector;
        this.cedula = cedula;
        this.fechaPrestamo = fechaPrestamo;
        this.dias = dias;
        this.valor = valor;
        this.estado = estado;
        this.libroId = libroId;
        this.libroTitulo = libroTitulo;
        this.libroAutor = libroAutor;
        this.libroEjemplares = libroEjemplares;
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

    public String getLector() {
        return lector;
    }

    public void setLector(String lector) {
        this.lector = lector;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public void setFechaPrestamo(LocalDate fechaPrestamo) {
        this.fechaPrestamo = fechaPrestamo;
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

    public Long getLibroId() {
        return libroId;
    }

    public void setLibroId(Long libroId) {
        this.libroId = libroId;
    }

    public String getLibroTitulo() {
        return libroTitulo;
    }

    public void setLibroTitulo(String libroTitulo) {
        this.libroTitulo = libroTitulo;
    }

    public String getLibroAutor() {
        return libroAutor;
    }

    public void setLibroAutor(String libroAutor) {
        this.libroAutor = libroAutor;
    }

    public Integer getLibroEjemplares() {
        return libroEjemplares;
    }

    public void setLibroEjemplares(Integer libroEjemplares) {
        this.libroEjemplares = libroEjemplares;
    }
}
