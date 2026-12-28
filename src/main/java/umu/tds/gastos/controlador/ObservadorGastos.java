package umu.tds.gastos.controlador;

import umu.tds.gastos.model.Gasto;

public interface ObservadorGastos {
	
	void onGastoRegistrado(Gasto gasto);
	void onGastoEditado(Gasto gasto);
	void onGastoEliminado(Gasto gasto);
	
}
