package umu.tds.gastos.model;

import java.util.List;
import java.util.Objects;

public class Categoria {

	public static final List<String> CATEGORIAS_POR_DEFECTO = List.of("Alimentación", "Transporte", "Entretenimiento");
	
	private Integer id;
	private final String nombre;
	private final boolean porDefecto;
	
	public Categoria(String nombre, boolean porDefecto) {
        this(null, nombre, porDefecto);
    }
	
	public Categoria(Integer id, String nombre, boolean porDefecto) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("La categoría debe tener nombre y no ser vacío");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.porDefecto = porDefecto;
    }
	
	public Integer getId() {
		return id;
	}
	
	public String getNombre() {
		return nombre;
	}
	
	public boolean isPorDefecto() {
		return porDefecto;
	}
	
	public void setId(Integer id) {
		if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo.");
        }
		this.id = id;
	}
	
	@Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Categoria other)) return false;
        return nombre.equalsIgnoreCase(other.nombre);
    }
	
    @Override
    public int hashCode() {
        return Objects.hash(nombre.toLowerCase());
    }
    
    @Override
    public String toString() {
        return nombre;
    }

}
