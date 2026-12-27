package umu.tds.gastos.persistencia;

import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.CuentaCompartida;

public interface RepositorioCuentaCompartida {

	CuentaCompartida guardar(CuentaCompartida cuenta);

	Optional<CuentaCompartida> buscarPorId(int id);

	Optional<CuentaCompartida> buscarPorNombre(String nombre);

	List<CuentaCompartida> listarTodos();

	boolean eliminar(int id);
}
