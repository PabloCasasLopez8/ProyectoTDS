package umu.tds.gastos.model;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class FiltroGastos {
	
	private final Set<Month> meses;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final Set<Categoria> categorias;
    
    public FiltroGastos(Collection<Month> meses, LocalDate fechaInicio, LocalDate fechaFin, Collection<Categoria> categorias) {
    	
    	if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
    		throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin.");
		}
    	
		this.meses = (meses == null) ? Collections.emptySet() : Set.copyOf(meses);
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
		this.categorias = (categorias == null) ? Collections.emptySet() : Set.copyOf(categorias);
	}
    
    public Set<Month> getMeses() {
		return meses;
	}
    
    public LocalDate getFechaInicio() {
		return fechaInicio;
	}
    
    public LocalDate getFechaFin() {
		return fechaFin;
	}
    
    public Set<Categoria> getCategorias() {
		return categorias;
	}
    
    public List<Gasto> aplicar(List<Gasto> gastos) {
        Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
        return gastos.stream()
                .filter(g -> meses.isEmpty() || meses.contains(g.getMes()))
                .filter(g -> g.estaEntre(fechaInicio, fechaFin))
                .filter(g -> categorias.isEmpty() || categorias.contains(g.getCategoria()))
                .toList();
    }
}
