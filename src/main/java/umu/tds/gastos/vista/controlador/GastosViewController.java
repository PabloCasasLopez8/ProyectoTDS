package umu.tds.gastos.vista.controlador;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import umu.tds.gastos.controlador.ControladorGastos;
import umu.tds.gastos.controlador.ObservadorGastos;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;

public class GastosViewController implements ObservadorGastos {

	@FXML private MenuButton mbMeses;
	@FXML private MenuButton mbCategorias;
	@FXML private DatePicker dpFiltroInicio;
	@FXML private DatePicker dpFiltroFin;

	@FXML private TableView<Gasto> tblGastos;
	@FXML private TableColumn<Gasto, String> colFecha;
	@FXML private TableColumn<Gasto, String> colCategoria;
	@FXML private TableColumn<Gasto, String> colDescripcion;
	@FXML private TableColumn<Gasto, String> colCantidad;

	@FXML private TextField txtCantidad;
	@FXML private ComboBox<Categoria> cmbCategoria;
	@FXML private DatePicker dpFecha;
	@FXML private TextField txtDescripcion;
	@FXML private Button btnAnadir;
	@FXML private Button btnEditar;
	@FXML private Button btnBorrar;
	@FXML private Button btnLimpiar;

	@FXML private TextField txtNuevaCategoria;
	@FXML private Button btnCrearCategoria;

	@FXML private Label lblResumen;
	@FXML private Label lblMensaje;

	private final ControladorGastos controlador = ControladorGastos.getInstance();

	@FXML
	private void initialize() {
		configurarTabla();
		recargarCategorias();
		dpFecha.setValue(LocalDate.now());
		tblGastos.getSelectionModel().selectedItemProperty()
				.addListener((obs, anterior, seleccionado) -> cargarEnFormulario(seleccionado));
		controlador.agregarObservador(this);
		refrescarTabla();
	}

	// --- Acciones de filtros (pendientes de conectar) ---

	@FXML
	private void onFiltrar() {
		mostrarInfo("Filtros pendientes de implementar.");
	}

	@FXML
	private void onLimpiar() {
		dpFiltroInicio.setValue(null);
		dpFiltroFin.setValue(null);
		refrescarTabla();
	}

	// --- Acciones CRUD de gastos y categorías ---

	@FXML
	private void onAnadirGasto() {
		try {
			double cantidad = parsearCantidad(txtCantidad.getText());
			Categoria categoria = cmbCategoria.getValue();
			LocalDate fecha = dpFecha.getValue();
			if (fecha == null) {
				mostrarError("Debes seleccionar una fecha.");
				return;
			}
			LocalDateTime fechaHora = fecha.equals(LocalDate.now()) ? LocalDateTime.now() : fecha.atStartOfDay();
			controlador.registrarGasto(cantidad, categoria, fechaHora, txtDescripcion.getText());
			limpiarFormulario();
			mostrarInfo("Gasto registrado correctamente.");
		} catch (IllegalArgumentException | NullPointerException e) {
			mostrarError(e.getMessage());
		}
	}

	@FXML
	private void onEditarGasto() {
		Gasto seleccionado = tblGastos.getSelectionModel().getSelectedItem();
		if (seleccionado == null) {
			mostrarError("Selecciona un gasto de la tabla para editarlo.");
			return;
		}
		try {
			double cantidad = parsearCantidad(txtCantidad.getText());
			Categoria categoria = cmbCategoria.getValue();
			LocalDate fecha = dpFecha.getValue();
			if (fecha == null) {
				mostrarError("Debes seleccionar una fecha.");
				return;
			}
			LocalDateTime fechaHora = fecha.equals(seleccionado.getFechaLocal())
					? seleccionado.getFecha()
					: fecha.atStartOfDay();
			controlador.editarGasto(seleccionado.getId(), cantidad, categoria, fechaHora, txtDescripcion.getText());
			limpiarFormulario();
			mostrarInfo("Gasto actualizado correctamente.");
		} catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
			mostrarError(e.getMessage());
		}
	}

	@FXML
	private void onBorrarGasto() {
		Gasto seleccionado = tblGastos.getSelectionModel().getSelectedItem();
		if (seleccionado == null) {
			mostrarError("Selecciona un gasto de la tabla para borrarlo.");
			return;
		}
		Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
		confirmacion.setTitle("Confirmar borrado");
		confirmacion.setHeaderText("¿Seguro que deseas borrar este gasto?");
		confirmacion.setContentText(seleccionado.toString());
		Optional<ButtonType> respuesta = confirmacion.showAndWait();
		if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
			controlador.eliminarGasto(seleccionado.getId());
			limpiarFormulario();
			mostrarInfo("Gasto borrado correctamente.");
		}
	}

	@FXML
	private void onCrearCategoria() {
		try {
			Categoria creada = controlador.crearCategoria(txtNuevaCategoria.getText());
			txtNuevaCategoria.clear();
			recargarCategorias();
			cmbCategoria.setValue(creada);
			mostrarInfo("Categoría creada: " + creada.getNombre());
		} catch (IllegalArgumentException e) {
			mostrarError(e.getMessage());
		}
	}

	@FXML
	private void onLimpiarFormulario() {
		limpiarFormulario();
		mostrarInfo("");
	}

	// --- ObservadorGastos ---

	@Override
	public void onGastoRegistrado(Gasto gasto) {
		recargarCategorias();
		refrescarTabla();
	}

	@Override
	public void onGastoEditado(Gasto gasto) {
		refrescarTabla();
	}

	@Override
	public void onGastoEliminado(Gasto gasto) {
		refrescarTabla();
	}

	// --- Funciones auxiliares ---

	private void configurarTabla() {
		DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
		colFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaLocal().format(formatoFecha)));
		colCategoria.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoria().getNombre()));
		colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcion()));
		colCantidad.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f €", c.getValue().getCantidad())));
	}

	private void recargarCategorias() {
		Categoria seleccionadaForm = cmbCategoria.getValue();
		List<Categoria> categorias = controlador.listarCategorias();
		cmbCategoria.getItems().setAll(categorias);
		if (seleccionadaForm != null && categorias.contains(seleccionadaForm)) {
			cmbCategoria.setValue(seleccionadaForm);
		}
	}

	private void refrescarTabla() {
		List<Gasto> gastos = controlador.listarGastos();
		tblGastos.getItems().setAll(gastos);
		lblResumen.setText(String.format("Gastos: %d  |  Total: %.2f €",
				gastos.size(), controlador.calcularTotal(gastos)));
	}

	private void cargarEnFormulario(Gasto gasto) {
		if (gasto == null) {
			btnEditar.setDisable(true);
			btnBorrar.setDisable(true);
		} else {
			txtCantidad.setText(String.valueOf(gasto.getCantidad()));
			cmbCategoria.setValue(gasto.getCategoria());
			dpFecha.setValue(gasto.getFechaLocal());
			txtDescripcion.setText(gasto.getDescripcion());
			btnEditar.setDisable(false);
			btnBorrar.setDisable(false);
		}
	}

	private void limpiarFormulario() {
		tblGastos.getSelectionModel().clearSelection();
		txtCantidad.clear();
		cmbCategoria.setValue(null);
		dpFecha.setValue(LocalDate.now());
		txtDescripcion.clear();
		btnEditar.setDisable(true);
		btnBorrar.setDisable(true);
	}

	private double parsearCantidad(String texto) {
		if (texto == null || texto.isBlank()) {
			throw new IllegalArgumentException("La cantidad es obligatoria.");
		}
		try {
			return Double.parseDouble(texto.trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Introduce una cantidad numérica válida (ej. 12.50).");
		}
	}

	private void mostrarInfo(String mensaje) {
		lblMensaje.setStyle("-fx-text-fill: #1a5fb4;");
		lblMensaje.setText(mensaje);
	}

	private void mostrarError(String mensaje) {
		lblMensaje.setStyle("-fx-text-fill: #c0392b;");
		lblMensaje.setText(mensaje);
	}
}