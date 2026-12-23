package edu.uio.clinicaveterinaria.biblioteca.model;

/** Entidad de dominio que representa un libro del catálogo de la biblioteca. */
public class Libro {
    private Long id;
    private String titulo;
    private String autor;
    private int ejemplares;

    public Libro() {
    }

    public Libro(Long id, String titulo, String autor, int ejemplares) {
        this.id = id;
        this.titulo = titulo;
        this.autor = autor;
        this.ejemplares = ejemplares;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    public int getEjemplares() {
        return ejemplares;
    }

    public void setEjemplares(int ejemplares) {
        this.ejemplares = ejemplares;
    }
}
