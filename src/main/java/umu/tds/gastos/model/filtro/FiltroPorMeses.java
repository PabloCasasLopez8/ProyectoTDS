package umu.tds.gastos.model.filtro;

import java.time.Month;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;

import umu.tds.gastos.model.Gasto;

public class FiltroPorMeses extends FiltroGasto {
	
	private final Set<Month> meses;
	
	public FiltroPorMeses(Collection<Month> meses) {
		if (meses == null || meses.isEmpty()) {
			throw new IllegalArgumentException("Debe de haber al menos un mes para filtrar.");
		}
		this.meses = Set.copyOf(meses);
	}
	
	@Override
	public boolean cumple(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		return meses.contains(gasto.getMes());
	}
	
	public Set<Month> getMeses() {
		return meses;
	}

}
