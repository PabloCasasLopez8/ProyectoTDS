package umu.tds.gastos.model.filtro;

import java.time.LocalDate;
import java.util.Objects;

import umu.tds.gastos.model.Gasto;

public class FiltroPorIntervaloFechas extends FiltroGasto {
	
	private final LocalDate fechaInicio;
	private final LocalDate fechaFin;
	
	public FiltroPorIntervaloFechas(LocalDate fechaInicio, LocalDate fechaFin) {
		if (fechaInicio == null && fechaFin == null) {
			throw new IllegalArgumentException("Debe de haber al menos una fecha de inicio o de fin para poder filtrar.");
		}
		if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
			throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin.");
		}
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
	}
	
	@Override
	public boolean cumple(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		return gasto.estaEntre(fechaInicio, fechaFin);
	}
	
	public LocalDate getFechaFin() {
		return fechaFin;
	}
	
	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

}
