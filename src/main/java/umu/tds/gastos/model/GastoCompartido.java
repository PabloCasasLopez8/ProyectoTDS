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

	public boolean esPagadoPor(Persona persona) {
		return this.pagador.equals(persona);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!super.equals(o)) return false;
		
		GastoCompartido other = (GastoCompartido) o;
		if (getId() != null || other.getId() != null) {
			return true;
		}
		
		return Objects.equals(pagador, other.pagador);
	}

	@Override
	public int hashCode() {
		return (getId() != null)
				? super.hashCode()
				: Objects.hash(super.hashCode(), pagador);
	}

	@Override
	public String toString() {
		return String.format("%s | Pagado por: %s", super.toString(), pagador.getNombre());
	}
}
