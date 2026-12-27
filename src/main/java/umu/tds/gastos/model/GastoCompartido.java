package umu.tds.gastos.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class GastoCompartido extends Gasto {

	private Persona pagador;

	public GastoCompartido(double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion, Persona pagador) {
		this(null, cantidad, categoria, fecha, descripcion, pagador);
	}

	public GastoCompartido(Integer id, double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion, Persona pagador) {
		super(id, cantidad, categoria, fecha, descripcion);
		this.pagador = Objects.requireNonNull(pagador, "El pagador es obligatorio.");
	}

	public Persona getPagador() {
		return pagador;
	}

	public void setPagador(Persona pagador) {
		this.pagador = Objects.requireNonNull(pagador, "El pagador es obligatorio.");
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof GastoCompartido other)) return false;
		return super.equals(other) && Objects.equals(pagador, other.pagador);
	}

	@Override
	public int hashCode() {
		return (getId() != null)
				? Objects.hash(getId())
				: Objects.hash(super.hashCode(), pagador);
	}

	@Override
	public String toString() {
		return String.format("%s | Pagado por: %s", super.toString(), pagador.getNombre());
	}
}
