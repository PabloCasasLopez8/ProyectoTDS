package umu.tds.gastos.persistencia;

import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;

public interface RepositorioCategoria {
	
	Categoria guardar(Categoria categoria);
	
	Optional<Categoria> buscarPorId(int id);
	
	Optional<Categoria> buscarPorNombre(String nombre);
	
	List<Categoria> listarTodos();
}
