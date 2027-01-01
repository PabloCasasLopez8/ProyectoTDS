package umu.tds.gastos.vista.controlador;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import umu.tds.gastos.controlador.ControladorGastos;
import umu.tds.gastos.controlador.ObservadorGastos;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.EstadisticasGastos;
import umu.tds.gastos.model.Gasto;
import umu.tds.gastos.model.filtro.FiltroCompuesto;
import umu.tds.gastos.model.filtro.FiltroPorCategorias;
import umu.tds.gastos.model.filtro.FiltroPorIntervaloFechas;

public class GraficosCalendarioViewController implements ObservadorGastos {

	@FXML private ComboBox<Categoria> cmbCategoria;
	@FXML private DatePicker dpDesde;
	@FXML private DatePicker dpHasta;
	@FXML private Label lblResumen;

	@FXML private PieChart pieCategorias;
	@FXML private BarChart<String, Number> barGastos;

	@FXML private BorderPane panelCalendario;

	private final ControladorGastos controladorGastos = ControladorGastos.getInstance();

	@FXML
	private void initialize() {
		barGastos.setAnimated(false);
		pieCategorias.setLabelsVisible(false);

		controladorGastos.agregarObservador(this);
		cargarCategorias();
		actualizarDatos();
	}

	@FXML
	private void onFiltrar() {
		actualizarDatos();
	}

	@FXML
	private void onLimpiarFiltros() {
		cmbCategoria.setValue(null);
		dpDesde.setValue(null);
		dpHasta.setValue(null);
		actualizarDatos();
	}

	private void cargarCategorias() {
		Categoria seleccionada = cmbCategoria.getValue();
		List<Categoria> categorias = controladorGastos.listarCategorias();
		cmbCategoria.getItems().setAll(categorias);
		if (seleccionada != null && categorias.contains(seleccionada)) {
			cmbCategoria.setValue(seleccionada);
		}
	}

	private void actualizarDatos() {
		FiltroCompuesto filtro = construirFiltro();
		if (filtro == null) {
			return;
		}

		List<Gasto> gastos = controladorGastos.filtrarGastos(filtro);
		EstadisticasGastos estadisticas = new EstadisticasGastos(gastos);

		actualizarResumen(estadisticas);
		actualizarPieChart(estadisticas);
		actualizarBarChart(estadisticas);
	}

	private FiltroCompuesto construirFiltro() {
		LocalDate desde = dpDesde.getValue();
		LocalDate hasta = dpHasta.getValue();
		if (desde != null && hasta != null && desde.isAfter(hasta)) {
			mostrarError("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
			return null;
		}

		FiltroCompuesto filtro = new FiltroCompuesto();
		Categoria categoria = cmbCategoria.getValue();
		if (categoria != null) {
			filtro.agregarFiltro(new FiltroPorCategorias(List.of(categoria)));
		}
		if (desde != null || hasta != null) {
			filtro.agregarFiltro(new FiltroPorIntervaloFechas(desde, hasta));
		}
		return filtro;
	}

	private void actualizarResumen(EstadisticasGastos estadisticas) {
		String categoriaMasGasto = estadisticas.getCategoriaMayorGasto()
				.map(Categoria::getNombre)
				.orElse("-");

		lblResumen.setText(String.format("Gastos: %d  |  Total: %.2f €  |  Categoría con más gasto: %s",
				estadisticas.getNumeroGastos(), estadisticas.getTotal(), categoriaMasGasto));
	}

	private void actualizarPieChart(EstadisticasGastos estadisticas) {
		Map<Categoria, Double> totales = estadisticas.getTotalPorCategoria();
		Map<Categoria, Double> porcentajes = estadisticas.getPorcentajePorCategoria();

		List<PieChart.Data> datos = new ArrayList<>();
		for (Map.Entry<Categoria, Double> entry : totales.entrySet()) {
			Categoria categoria = entry.getKey();
			double importe = entry.getValue();
			double porcentaje = porcentajes.getOrDefault(categoria, 0.0);
			String etiqueta = String.format("%s (%.1f%%)", categoria.getNombre(), porcentaje);
			datos.add(new PieChart.Data(etiqueta, importe));
		}

		pieCategorias.setData(FXCollections.observableArrayList(datos));
	}

	private void actualizarBarChart(EstadisticasGastos estadisticas) {
		XYChart.Series<String, Number> serie = new XYChart.Series<>();
		Map<Categoria, Double> porCategoria = estadisticas.getTotalPorCategoria();
		for (Map.Entry<Categoria, Double> entry : porCategoria.entrySet()) {
			serie.getData().add(new XYChart.Data<>(entry.getKey().getNombre(), entry.getValue()));
		}

		barGastos.setData(FXCollections.observableArrayList(List.of(serie)));
	}

	private void mostrarError(String mensaje) {
		Alert alerta = new Alert(Alert.AlertType.ERROR);
		alerta.setTitle("Error en el filtro");
		alerta.setHeaderText(null);
		alerta.setContentText(mensaje);
		alerta.showAndWait();
	}

	@Override
	public void onGastoRegistrado(Gasto gasto) {
		cargarCategorias();
		actualizarDatos();
	}

	@Override
	public void onGastoEditado(Gasto gasto) {
		cargarCategorias();
		actualizarDatos();
	}

	@Override
	public void onGastoEliminado(Gasto gasto) {
		actualizarDatos();
	}
}
