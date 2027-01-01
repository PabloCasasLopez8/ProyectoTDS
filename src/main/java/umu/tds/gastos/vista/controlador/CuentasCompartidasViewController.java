package umu.tds.gastos.vista.controlador;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import umu.tds.gastos.controlador.ControladorCuentasCompartidas;
import umu.tds.gastos.controlador.ControladorGastos;
import umu.tds.gastos.controlador.ObservadorCuentas;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.CuentaPorcentual;
import umu.tds.gastos.model.GastoCompartido;
import umu.tds.gastos.model.Participacion;
import umu.tds.gastos.model.Persona;

public class CuentasCompartidasViewController implements ObservadorCuentas {

	private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	
	@FXML private ListView<CuentaCompartida> lstCuentas;
	@FXML private Button btnNuevaCuenta;
	@FXML private Button btnEliminarCuenta;

	@FXML private Label lblNombreCuenta;
	@FXML private Label lblTipoCuenta;
	@FXML private Label lblTotalCuenta;

	@FXML private TableView<Participacion> tblParticipaciones;
	@FXML private TableColumn<Participacion, String> colPersona;
	@FXML private TableColumn<Participacion, String> colPorcentaje;
	@FXML private TableColumn<Participacion, String> colPagado;
	@FXML private TableColumn<Participacion, Double> colSaldo;
	
	@FXML private Button btnNuevoGasto;
	@FXML private Button btnEditarGasto;
	@FXML private Button btnEliminarGasto;
	@FXML private TableView<GastoCompartido> tblGastos;
	@FXML private TableColumn<GastoCompartido, String> colFechaGasto;
	@FXML private TableColumn<GastoCompartido, String> colPagadorGasto;
	@FXML private TableColumn<GastoCompartido, String> colCategoriaGasto;
	@FXML private TableColumn<GastoCompartido, String> colDescripcionGasto;
	@FXML private TableColumn<GastoCompartido, String> colCantidadGasto;

	@FXML private Label lblMensaje;

	private final ControladorCuentasCompartidas controlador = ControladorCuentasCompartidas.getInstance();
	private final ControladorGastos controladorGastos = ControladorGastos.getInstance();

	@FXML
	private void initialize() {
		configurarListaCuentas();
		configurarTablaParticipaciones();
		configurarTablaGastos();
		controlador.agregarObservador(this);
		refrescarListaCuentas(null);
	}

	private void configurarListaCuentas() {
		lstCuentas.setCellFactory(lv -> new ListCell<>() {
			@Override
			protected void updateItem(CuentaCompartida cuenta, boolean empty) {
				super.updateItem(cuenta, empty);
				if (empty || cuenta == null) {
					setText(null);
				} else {
					String tipo = (cuenta instanceof CuentaPorcentual) ? "Porcentual" : "Equitativa";
					setText(cuenta.getNombre() + " (" + tipo + ")");
				}
			}
		});

		lstCuentas.getSelectionModel().selectedItemProperty()
				.addListener((obs, anterior, seleccionada) -> mostrarDetalleCuenta(seleccionada));
	}

	private void configurarTablaParticipaciones() {
		tblParticipaciones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

		colPersona.setCellValueFactory(cell ->
				new SimpleStringProperty(cell.getValue().getPersona().getNombre()));

		colPorcentaje.setCellValueFactory(cell ->
				new SimpleStringProperty(String.format("%.2f %%", cell.getValue().getPorcentaje())));

		colPagado.setCellValueFactory(cell -> {
			CuentaCompartida actual = lstCuentas.getSelectionModel().getSelectedItem();
			double pagado = (actual == null) ? 0.0 : actual.getTotalPagadoPor(cell.getValue().getPersona());
			return new SimpleStringProperty(String.format("%.2f €", pagado));
		});

		colSaldo.setCellValueFactory(cell ->
				new SimpleObjectProperty<>(cell.getValue().getSaldo()));

		colSaldo.setCellFactory(col -> new TableCell<>() {
			@Override
			protected void updateItem(Double saldo, boolean empty) {
				super.updateItem(saldo, empty);
				if (empty || saldo == null) {
					setText(null);
					setStyle("");
				} else if (saldo > 0.005) {
					setText(String.format("+%.2f €", saldo));
					setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: #1e8449; -fx-font-weight: bold;");
				} else if (saldo < -0.005) {
					setText(String.format("%.2f €", saldo));
					setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: #c0392b; -fx-font-weight: bold;");
				} else {
					setText("0,00 €");
					setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: #7f8c8d;");
				}
			}
		});
	}

	private void configurarTablaGastos() {
		tblGastos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		
		colFechaGasto.setCellValueFactory(cell ->
				new SimpleStringProperty(cell.getValue().getFechaLocal().format(FORMATO_FECHA)));
		
		colPagadorGasto.setCellValueFactory(cell ->
				new SimpleStringProperty(cell.getValue().getPagador().getNombre()));
		
		colCategoriaGasto.setCellValueFactory(cell ->
				new SimpleStringProperty(cell.getValue().getCategoria().getNombre()));
		
		colDescripcionGasto.setCellValueFactory(cell ->
				new SimpleStringProperty(cell.getValue().getDescripcion()));
		
		colCantidadGasto.setCellValueFactory(cell ->
				new SimpleStringProperty(String.format("%.2f €", cell.getValue().getCantidad())));
		
		tblGastos.getSelectionModel().selectedItemProperty()
				.addListener((obs, anterior, seleccionado) -> {
					boolean sinSeleccion = seleccionado == null;
					btnEditarGasto.setDisable(sinSeleccion);
					btnEliminarGasto.setDisable(sinSeleccion);
				});
	}
	@FXML
	private void onNuevaCuenta() {
		Dialog<ButtonType> dialogo = new Dialog<>();
		dialogo.setTitle("Nueva cuenta compartida");
		dialogo.setHeaderText("Introduce el nombre, tipo de reparto y al menos 2 participantes");
		dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

		TextField txtNombre = new TextField();
		txtNombre.setPromptText("Nombre de la cuenta");

		ToggleGroup grupoTipo = new ToggleGroup();
		RadioButton rbEquitativa = new RadioButton("Equitativa");
		rbEquitativa.setToggleGroup(grupoTipo);
		rbEquitativa.setSelected(true);
		RadioButton rbPorcentual = new RadioButton("Porcentual (suma 100%)");
		rbPorcentual.setToggleGroup(grupoTipo);
		HBox boxTipo = new HBox(12, rbEquitativa, rbPorcentual);

		TextField txtPersona = new TextField();
		txtPersona.setPromptText("Nombre de la persona");
		TextField txtPorcentaje = new TextField();
		txtPorcentaje.setPromptText("%");
		txtPorcentaje.setPrefWidth(70);
		txtPorcentaje.setVisible(false);
		txtPorcentaje.setManaged(false);
		Button btnAnadir = new Button("Añadir");
		HBox boxAnadir = new HBox(8, txtPersona, txtPorcentaje, btnAnadir);

		ListView<String> lstParticipantes = new ListView<>();
		lstParticipantes.setPrefHeight(130);
		Button btnQuitar = new Button("Quitar seleccionado");

		List<String> nombresEquitativa = new ArrayList<>();
		Map<String, Double> porcentajes = new LinkedHashMap<>();

		rbPorcentual.selectedProperty().addListener((obs, antes, esPorcentual) -> {
			txtPorcentaje.setVisible(esPorcentual);
			txtPorcentaje.setManaged(esPorcentual);
			nombresEquitativa.clear();
			porcentajes.clear();
			lstParticipantes.getItems().clear();
		});

		btnAnadir.setOnAction(e -> {
			String nombrePersona = txtPersona.getText().trim();
			if (nombrePersona.isEmpty()) {
				mostrarError("El nombre de la persona no puede estar vacío.");
				return;
			}

			if (rbEquitativa.isSelected()) {
				if (nombresEquitativa.stream().anyMatch(n -> n.equalsIgnoreCase(nombrePersona))) {
					mostrarError("Ya has añadido a '" + nombrePersona + "'.");
					return;
				}
				nombresEquitativa.add(nombrePersona);
				lstParticipantes.getItems().add(nombrePersona);
			} else {
				if (porcentajes.keySet().stream().anyMatch(n -> n.equalsIgnoreCase(nombrePersona))) {
					mostrarError("Ya has añadido a '" + nombrePersona + "'.");
					return;
				}
				try {
					double pct = Double.parseDouble(txtPorcentaje.getText().trim().replace(',', '.'));
					porcentajes.put(nombrePersona, pct);
					lstParticipantes.getItems().add(String.format("%s (%.2f %%)", nombrePersona, pct));
					txtPorcentaje.clear();
				} catch (NumberFormatException ex) {
					mostrarError("Introduce un porcentaje numérico válido.");
					return;
				}
			}
			txtPersona.clear();
		});

		btnQuitar.setOnAction(e -> {
			int indice = lstParticipantes.getSelectionModel().getSelectedIndex();
			if (indice < 0) {
				return;
			}
			lstParticipantes.getItems().remove(indice);
			if (rbEquitativa.isSelected()) {
				nombresEquitativa.remove(indice);
			} else {
				String clave = new ArrayList<>(porcentajes.keySet()).get(indice);
				porcentajes.remove(clave);
			}
		});

		VBox contenido = new VBox(8,
				new Label("Nombre:"), txtNombre,
				new Label("Tipo de reparto:"), boxTipo,
				new Label("Participantes:"), boxAnadir,
				lstParticipantes, btnQuitar);
		contenido.setPadding(new Insets(10));
		contenido.setPrefWidth(380);
		dialogo.getDialogPane().setContent(contenido);

		Button btnOk = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
		btnOk.addEventFilter(ActionEvent.ACTION, e -> {
			try {
				CuentaCompartida creada;
				if (rbEquitativa.isSelected()) {
					creada = controlador.crearCuentaEquitativa(txtNombre.getText(), nombresEquitativa);
				} else {
					creada = controlador.crearCuentaPorcentual(txtNombre.getText(), porcentajes);
				}
				lblMensaje.setText("Cuenta '" + creada.getNombre() + "' creada correctamente.");
			} catch (IllegalArgumentException ex) {
				mostrarError(ex.getMessage());
				e.consume();
			}
		});

		dialogo.showAndWait();
	}
	

	@FXML
	private void onEliminarCuenta() {
		CuentaCompartida seleccionada = lstCuentas.getSelectionModel().getSelectedItem();
		if (seleccionada == null) {
			return;
		}

		Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
		confirmacion.setTitle("Eliminar cuenta compartida");
		confirmacion.setHeaderText("¿Eliminar '" + seleccionada.getNombre() + "'?");
		confirmacion.setContentText("Se eliminarán la cuenta y todos sus gastos compartidos.");

		Optional<ButtonType> respuesta = confirmacion.showAndWait();
		if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
			controlador.eliminarCuenta(seleccionada.getId());
			lblMensaje.setText("Cuenta '" + seleccionada.getNombre() + "' eliminada.");
		}
	}

	@FXML
	private void onNuevoGasto() {
		CuentaCompartida cuenta = lstCuentas.getSelectionModel().getSelectedItem();
		if (cuenta == null) {
			return;
		}
		mostrarDialogoGasto(cuenta, null);
	}
	@FXML
	private void onEditarGasto() {
		CuentaCompartida cuenta = lstCuentas.getSelectionModel().getSelectedItem();
		GastoCompartido gasto = tblGastos.getSelectionModel().getSelectedItem();
		if (cuenta == null || gasto == null) {
			return;
		}
		mostrarDialogoGasto(cuenta, gasto);
	}
	
	@FXML
	private void onEliminarGasto() {
		CuentaCompartida cuenta = lstCuentas.getSelectionModel().getSelectedItem();
		GastoCompartido gasto = tblGastos.getSelectionModel().getSelectedItem();
		if (cuenta == null || gasto == null) {
			return;
		}
		Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
		confirmacion.setTitle("Borrar gasto compartido");
		confirmacion.setHeaderText("¿Borrar el gasto seleccionado?");
		confirmacion.setContentText(gasto.toString());
		Optional<ButtonType> respuesta = confirmacion.showAndWait();
		
		if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
			controlador.eliminarGastoCompartido(cuenta.getId(), gasto.getId());
			lblMensaje.setText("Gasto eliminado y saldos actualizados.");
		}
	}
	private void mostrarDialogoGasto(CuentaCompartida cuenta, GastoCompartido gastoEditar) {
		boolean esEdicion = gastoEditar != null;
		
		Dialog<ButtonType> dialogo = new Dialog<>();
		dialogo.setTitle(esEdicion ? "Editar gasto compartido" : "Añadir gasto compartido");
		dialogo.setHeaderText("Cuenta: " + cuenta.getNombre());
		dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
		
		ComboBox<Persona> cmbPagador = new ComboBox<>();
		cmbPagador.getItems().setAll(cuenta.getPersonas());
		cmbPagador.setMaxWidth(Double.MAX_VALUE);
		
		ComboBox<Categoria> cmbCategoria = new ComboBox<>();
		cmbCategoria.getItems().setAll(controladorGastos.listarCategorias());
		cmbCategoria.setMaxWidth(Double.MAX_VALUE);
		
		TextField txtCantidad = new TextField();
		txtCantidad.setPromptText("Ej. 30.00");
		
		DatePicker dpFecha = new DatePicker();
		dpFecha.setMaxWidth(Double.MAX_VALUE);
		
		TextField txtDescripcion = new TextField();
		txtDescripcion.setPromptText("Descripción (opcional)");
		
		if (esEdicion) {
			cmbPagador.setValue(gastoEditar.getPagador());
			cmbCategoria.setValue(gastoEditar.getCategoria());
			txtCantidad.setText(String.valueOf(gastoEditar.getCantidad()));
			dpFecha.setValue(gastoEditar.getFechaLocal());
			txtDescripcion.setText(gastoEditar.getDescripcion());
		} else {
			if (!cmbPagador.getItems().isEmpty()) {
				cmbPagador.getSelectionModel().selectFirst();
			}
			if (!cmbCategoria.getItems().isEmpty()) {
				cmbCategoria.getSelectionModel().selectFirst();
			}
			dpFecha.setValue(LocalDate.now());
		}
		
		GridPane grid = new GridPane();
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setPadding(new Insets(10));
		grid.add(new Label("Pagado por:"), 0, 0);
		grid.add(cmbPagador, 1, 0);
		grid.add(new Label("Categoría:"), 0, 1);
		grid.add(cmbCategoria, 1, 1);
		grid.add(new Label("Importe (€):"), 0, 2);
		grid.add(txtCantidad, 1, 2);
		grid.add(new Label("Fecha:"), 0, 3);
		grid.add(dpFecha, 1, 3);
		grid.add(new Label("Descripción:"), 0, 4);
		grid.add(txtDescripcion, 1, 4);
		grid.setPrefWidth(360);
		dialogo.getDialogPane().setContent(grid);
		
		Button btnOk = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
		btnOk.addEventFilter(ActionEvent.ACTION, e -> {
			try {
				Persona pagador = cmbPagador.getValue();
				Categoria categoria = cmbCategoria.getValue();
				LocalDate fechaLocal = dpFecha.getValue();
				if (pagador == null) {
					throw new IllegalArgumentException("Debes seleccionar quién pagó el gasto.");
				}
				if (categoria == null) {
					throw new IllegalArgumentException("Debes seleccionar una categoría.");
				}
				if (fechaLocal == null) {
					throw new IllegalArgumentException("Debes seleccionar una fecha.");
				}
				double cantidad;
				try {
					cantidad = Double.parseDouble(txtCantidad.getText().trim().replace(',', '.'));
				} catch (NumberFormatException ex) {
					throw new IllegalArgumentException("Introduce una cantidad numérica válida.");
				}
				
				LocalDateTime fecha = fechaLocal.atStartOfDay();
				String descripcion = txtDescripcion.getText();
				
				if (esEdicion) {
					controlador.editarGastoCompartido(cuenta.getId(), gastoEditar.getId(),
							cantidad, categoria, fecha, descripcion, pagador);
					lblMensaje.setText("Gasto actualizado y saldos recalculados.");
				} else {
					controlador.registrarGastoCompartido(cuenta.getId(),
							cantidad, categoria, fecha, descripcion, pagador);
					lblMensaje.setText("Gasto registrado y saldos actualizados.");
				}
			} catch (IllegalArgumentException ex) {
				mostrarError(ex.getMessage());
				e.consume();
			}
		});
		
		dialogo.showAndWait();
	}
	private void refrescarListaCuentas(Integer idSeleccionar) {
		Integer objetivo = idSeleccionar;
		if (objetivo == null) {
			CuentaCompartida actual = lstCuentas.getSelectionModel().getSelectedItem();
			if (actual != null) {
				objetivo = actual.getId();
			}
		}

		List<CuentaCompartida> cuentas = controlador.listarCuentas();
		lstCuentas.getItems().setAll(cuentas);

		if (objetivo != null) {
			Integer idBuscado = objetivo;
			cuentas.stream()
					.filter(c -> idBuscado.equals(c.getId()))
					.findFirst()
					.ifPresentOrElse(
							c -> {
								lstCuentas.getSelectionModel().select(c);
								mostrarDetalleCuenta(c);
							},
							() -> mostrarDetalleCuenta(null));
		} else if (!cuentas.isEmpty()) {
			lstCuentas.getSelectionModel().selectFirst();
			mostrarDetalleCuenta(lstCuentas.getSelectionModel().getSelectedItem());
		} else {
			mostrarDetalleCuenta(null);
		}
	}

	private void mostrarDetalleCuenta(CuentaCompartida cuenta) {
		btnEliminarCuenta.setDisable(cuenta == null);
		btnNuevoGasto.setDisable(cuenta == null);
		btnEditarGasto.setDisable(true);
		btnEliminarGasto.setDisable(true);
		
		if (cuenta == null) {
			lblNombreCuenta.setText("Selecciona una cuenta");
			lblTipoCuenta.setVisible(false);
			lblTipoCuenta.setManaged(false);
			lblTotalCuenta.setText("");
			tblParticipaciones.getItems().clear();
			tblGastos.getItems().clear();
			return;
		}

		lblNombreCuenta.setText(cuenta.getNombre());
		lblTipoCuenta.setText((cuenta instanceof CuentaPorcentual) ? "PORCENTUAL" : "EQUITATIVA");
		lblTipoCuenta.setVisible(true);
		lblTipoCuenta.setManaged(true);
		lblTotalCuenta.setText(String.format("Total gastado: %.2f €", cuenta.getTotalGastado()));
		tblParticipaciones.getItems().setAll(cuenta.getParticipaciones());
		tblGastos.getItems().setAll(cuenta.getGastos());
	}

	private void mostrarError(String mensaje) {
		Alert alerta = new Alert(Alert.AlertType.ERROR);
		alerta.setTitle("Error");
		alerta.setHeaderText(null);
		alerta.setContentText(mensaje);
		alerta.showAndWait();
	}

	@Override
	public void onCuentaCreada(CuentaCompartida cuenta) {
		refrescarListaCuentas(cuenta.getId());
	}

	@Override
	public void onCuentaActualizada(CuentaCompartida cuenta) {
		refrescarListaCuentas(cuenta.getId());
	}

	@Override
	public void onCuentaEliminada(CuentaCompartida cuenta) {
		refrescarListaCuentas(null);
	}
}
