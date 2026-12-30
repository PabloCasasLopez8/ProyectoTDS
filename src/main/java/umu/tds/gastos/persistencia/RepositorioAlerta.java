package umu.tds.gastos.persistencia;

import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.alerta.Alerta;

public interface RepositorioAlerta {

	Alerta guardar(Alerta alerta);

	Optional<Alerta> buscarPorId(int id);

	List<Alerta> listarTodas();

	List<Alerta> listarActivas();

	boolean actualizar(Alerta alerta);

	boolean eliminar(int id);

}