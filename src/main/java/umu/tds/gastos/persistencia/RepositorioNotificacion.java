package umu.tds.gastos.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import umu.tds.gastos.model.alerta.Notificacion;

public interface RepositorioNotificacion {

	Notificacion guardar(Notificacion notificacion);

	Optional<Notificacion> buscarPorId(int id);

	List<Notificacion> listarTodas();

	List<Notificacion> listarNoLeidas();

	boolean marcarComoLeida(int id);

	boolean existeParaAlertaEnPeriodo(int alertaId, LocalDate inicioPeriodo, LocalDate finPeriodo);

	boolean eliminar(int id);

}