package umu.tds.gastos.model.filtro;

import java.util.List;
import java.util.Objects;

import umu.tds.gastos.model.Gasto;

public abstract class FiltroGasto {
	
	public abstract boolean cumple(Gasto gasto);
	
	public <T extends Gasto> List<T> aplicar(List<T> gastos) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		
		return gastos.stream()
				     .filter(this::cumple)
				     .toList();
	}
}
