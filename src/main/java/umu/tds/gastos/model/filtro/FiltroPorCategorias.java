package umu.tds.gastos.model.filtro;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;

public class FiltroPorCategorias extends FiltroGasto {
	
	private final Set<Categoria> categorias;
	
	public FiltroPorCategorias(Collection<Categoria> categorias) {
		if (categorias == null || categorias.isEmpty()) {
			throw new IllegalArgumentException("Debe indicar al menos una categoría para filtrar.");
		}
		this.categorias = Set.copyOf(categorias);
	}
	
	@Override
	public boolean cumple(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		return categorias.contains(gasto.getCategoria());
	}
	
	public Set<Categoria> getCategorias() {
		return categorias;
	}
}
