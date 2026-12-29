package umu.tds.gastos.controlador;

import umu.tds.gastos.model.CuentaCompartida;

public interface ObservadorCuentas {

	void onCuentaCreada(CuentaCompartida cuenta);

	void onCuentaActualizada(CuentaCompartida cuenta);

	void onCuentaEliminada(CuentaCompartida cuenta);
}
