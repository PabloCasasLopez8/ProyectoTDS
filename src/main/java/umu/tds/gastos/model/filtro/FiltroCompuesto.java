package umu.tds.gastos.model.filtro;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import umu.tds.gastos.model.Gasto;

public class FiltroCompuesto extends FiltroGasto {
	
	private final List<FiltroGasto> filtros;
	
	public FiltroCompuesto() {
		this.filtros = new ArrayList<>();
	}
	
	public FiltroCompuesto(Collection<FiltroGasto> filtros) {
		this();
		Objects.requireNonNull(filtros, "La colección de filtros no puede ser nula.");
		filtros.forEach(this::agregarFiltro);
	}
	
	public final void agregarFiltro(FiltroGasto filtro) {
		Objects.requireNonNull(filtro, "El filtro no puede ser nulo.");
		if (filtro == this) {
			throw new IllegalArgumentException("Un filtro compuesto no puede contenerse a sí mismo.");
		}
		filtros.add(filtro);
	}
	
	public boolean eliminarFiltro(FiltroGasto filtro) {
		return filtros.remove(filtro);
	}
	
	@Override
	public boolean cumple(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		return filtros.stream()
					  .allMatch(f -> f.cumple(gasto));
	}
	
	public List<FiltroGasto> getFiltros() {
		return Collections.unmodifiableList(filtros);
	}
}
