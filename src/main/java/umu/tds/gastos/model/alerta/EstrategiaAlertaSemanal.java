package umu.tds.gastos.model.alerta;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Objects;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;

public class EstrategiaAlertaSemanal implements EstrategiaAlerta {

	@Override
	public TipoAlerta getTipo() {
		return TipoAlerta.SEMANAL;
	}

	@Override
	public LocalDate getInicioPeriodo(LocalDate fechaReferencia) {
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");
		return fechaReferencia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}

	@Override
	public LocalDate getFinPeriodo(LocalDate fechaReferencia) {
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");
		return fechaReferencia.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
	}

	@Override
	public double calcularGastoEnPeriodo(List<Gasto> gastos, Categoria categoria, LocalDate fechaReferencia) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");
		if (gastos.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("La lista de gastos no puede contener elementos nulos.");
		}

		LocalDate inicio = getInicioPeriodo(fechaReferencia);
		LocalDate fin = getFinPeriodo(fechaReferencia);

		return gastos.stream()
				.filter(gasto -> gasto.estaEntre(inicio, fin))
				.filter(gasto -> categoria == null || categoria.equals(gasto.getCategoria()))
				.mapToDouble(Gasto::getCantidad)
				.sum();
	}

	@Override
	public boolean equals(Object o) {
		return this == o || (o != null && getClass() == o.getClass());
	}

	@Override
	public int hashCode() {
		return Objects.hash(getTipo());
	}

	@Override
	public String toString() {
		return getTipo().toString();
	}

}
