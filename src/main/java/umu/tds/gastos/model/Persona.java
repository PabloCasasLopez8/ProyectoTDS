package umu.tds.gastos.model;

import java.util.Objects;

public class Persona {

	private Integer id;
	private final String nombre;

	public Persona(String nombre) {
		this(null, nombre);
	}

	public Persona(Integer id, String nombre) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("La persona debe tener un nombre válido.");
		}
		this.id = id;
		this.nombre = nombre.trim();
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		this.id = id;
	}

	public String getNombre() {
		return nombre;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Persona other)) return false;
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
