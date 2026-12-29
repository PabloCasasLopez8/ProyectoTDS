package umu.tds.gastos.controlador;

import umu.tds.gastos.model.alerta.Notificacion;

@FunctionalInterface
public interface ObservadorAlertas {

	void onNotificacionGenerada(Notificacion notificacion);

}