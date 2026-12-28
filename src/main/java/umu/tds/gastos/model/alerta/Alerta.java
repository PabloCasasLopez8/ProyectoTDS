package umu.tds.gastos.model.alerta;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;

public class Alerta {

	private Integer id;
	private double limite;
	private Categoria categoria;
	private EstrategiaAlerta estrategia;
	private boolean activa;

	public Alerta(double limite, EstrategiaAlerta estrategia) {
		this(null, limite, null, estrategia, true);
	}

	public Alerta(double limite, Categoria categoria, EstrategiaAlerta estrategia) {
		this(null, limite, categoria, estrategia, true);
	}

	public Alerta(Integer id, double limite, Categoria categoria, EstrategiaAlerta estrategia, boolean activa) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		this.id = id;
		setLimite(limite);
		setCategoria(categoria);
		setEstrategia(estrategia);
		this.activa = activa;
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

	public double getLimite() {
		return limite;
	}

	public final void setLimite(double limite) {
		if (limite <= 0) {
			throw new IllegalArgumentException("El límite de la alerta debe ser mayor que 0.");
		}
		this.limite = limite;
	}

	public Optional<Categoria> getCategoria() {
		return Optional.ofNullable(categoria);
	}

	public final void setCategoria(Categoria categoria) {
		this.categoria = categoria;
	}

	public EstrategiaAlerta getEstrategia() {
		return estrategia;
	}

	public final void setEstrategia(EstrategiaAlerta estrategia) {
		this.estrategia = Objects.requireNonNull(estrategia, "La estrategia de la alerta es obligatoria.");
	}

	public TipoAlerta getTipo() {
		return estrategia.getTipo();
	}

	public boolean isActiva() {
		return activa;
	}

	public void setActiva(boolean activa) {
		this.activa = activa;
	}

	public boolean esGlobal() {
		return categoria == null;
	}

	public boolean aplicaA(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		return esGlobal() || categoria.equals(gasto.getCategoria());
	}

	public LocalDate getInicioPeriodo(LocalDate fechaReferencia) {
		return estrategia.getInicioPeriodo(fechaReferencia);
	}

	public LocalDate getFinPeriodo(LocalDate fechaReferencia) {
		return estrategia.getFinPeriodo(fechaReferencia);
	}

	public double calcularGastoEnPeriodo(List<Gasto> gastos, LocalDate fechaReferencia) {
		return estrategia.calcularGastoEnPeriodo(gastos, categoria, fechaReferencia);
	}

	public boolean estaSuperada(List<Gasto> gastos, LocalDate fechaReferencia) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");

		if (!activa) {
			return false;
		}
		return calcularGastoEnPeriodo(gastos, fechaReferencia) > limite;
	}

	public Optional<Notificacion> evaluar(List<Gasto> gastos, LocalDate fechaReferencia) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");

		if (!activa) {
			return Optional.empty();
		}

		double total = calcularGastoEnPeriodo(gastos, fechaReferencia);
		if (total <= limite) {
			return Optional.empty();
		}

		LocalDate inicio = getInicioPeriodo(fechaReferencia);
		LocalDate fin = getFinPeriodo(fechaReferencia);
		String ambito = esGlobal() ? "Global" : categoria.getNombre();
		String mensaje = String.format(
				"Alerta %s (%s) superada: %.2f € gastados de un límite de %.2f € (%s a %s).",
				estrategia.getTipo().getDescripcion(), ambito, total, limite, inicio, fin);

		return Optional.of(new Notificacion(id, mensaje, inicio, fin));
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Alerta other = (Alerta) o;

		if (this.id != null || other.id != null) {
			return Objects.equals(this.id, other.id);
		}

		return Double.compare(other.limite, limite) == 0
				&& activa == other.activa
				&& Objects.equals(categoria, other.categoria)
				&& Objects.equals(estrategia, other.estrategia);
	}

	@Override
	public int hashCode() {
		return (id != null)
				? Objects.hash(getClass(), id)
				: Objects.hash(getClass(), limite, activa, categoria, estrategia);
	}

	@Override
	public String toString() {
		String ambito = esGlobal() ? "Global" : categoria.getNombre();
		String estado = activa ? "ACTIVA" : "INACTIVA";
		return String.format("Alerta %s (%s) | Límite: %.2f € [%s]",
				estrategia.getTipo().getDescripcion(), ambito, limite, estado);
	}

}