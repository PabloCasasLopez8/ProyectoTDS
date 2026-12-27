package umu.tds.gastos.persistencia;

import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.Gasto;

public interface RepositorioGasto {
	
	Gasto guardar(Gasto gasto);
	
	Optional<Gasto> buscarPorId(int id);
	
	List<Gasto> listarTodos();
	
	boolean actualizar(Gasto gasto);
	
	boolean eliminar(int id);
}
