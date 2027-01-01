package umu.tds.gastos.importador;

import java.time.LocalDateTime;
import java.util.Objects;

public class GastoImportado {

	public static final String CUENTA_PERSONAL = "Personal";

	private final LocalDateTime fecha;
	private final String cuenta;
	private final String nombreCategoria;
	private final String descripcion;
	private final String pagador;
	private final double cantidad;

	public GastoImportado(LocalDateTime fecha, String cuenta, String nombreCategoria,
			String descripcion, String pagador, double cantidad) {
		this.fecha = Objects.requireNonNull(fecha, "La fecha del gasto importado es obligatoria.");

		if (nombreCategoria == null || nombreCategoria.isBlank()) {
			throw new IllegalArgumentException("La categoría del gasto importado no puede estar vacía.");
		}
		if (!Double.isFinite(cantidad) || cantidad <= 0) {
			throw new IllegalArgumentException("La cantidad del gasto importado debe ser mayor que 0.");
		}

		this.cuenta = (cuenta == null || cuenta.isBlank()) ? CUENTA_PERSONAL : cuenta.trim();
		this.nombreCategoria = nombreCategoria.trim();
		this.descripcion = (descripcion == null) ? "" : descripcion.trim();

		if (!esPersonal() && (pagador == null || pagador.isBlank())) {
			throw new IllegalArgumentException("El pagador es obligatorio en un gasto de cuenta compartida.");
		}
		this.pagador = (pagador == null) ? "" : pagador.trim();
		this.cantidad = cantidad;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}

	public String getCuenta() {
		return cuenta;
	}

	public String getNombreCategoria() {
		return nombreCategoria;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public String getPagador() {
		return pagador;
	}

	public double getCantidad() {
		return cantidad;
	}

	public boolean esPersonal() {
		return CUENTA_PERSONAL.equalsIgnoreCase(cuenta);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		GastoImportado other = (GastoImportado) o;
		return Double.compare(other.cantidad, cantidad) == 0
				&& Objects.equals(fecha, other.fecha)
				&& Objects.equals(cuenta, other.cuenta)
				&& Objects.equals(nombreCategoria, other.nombreCategoria)
				&& Objects.equals(descripcion, other.descripcion)
				&& Objects.equals(pagador, other.pagador);
	}

	@Override
	public int hashCode() {
		return Objects.hash(fecha, cuenta, nombreCategoria, descripcion, pagador, cantidad);
	}

	@Override
	public String toString() {
		return String.format("%s | %s | %s | %.2f € | %s (%s)",
				fecha.toLocalDate(), cuenta, nombreCategoria, cantidad, descripcion, pagador);
	}

}