package umu.tds.gastos.persistencia;

import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.GastoCompartido;

public interface RepositorioCuentaCompartida {

	CuentaCompartida guardar(CuentaCompartida cuenta);

	Optional<CuentaCompartida> buscarPorId(int id);

	Optional<CuentaCompartida> buscarPorNombre(String nombre);

	List<CuentaCompartida> listarTodos();

	boolean eliminar(int id);

	GastoCompartido guardarGasto(int cuentaId, GastoCompartido gasto);

	boolean actualizarGasto(GastoCompartido gasto);

	boolean eliminarGasto(int gastoId);
}
