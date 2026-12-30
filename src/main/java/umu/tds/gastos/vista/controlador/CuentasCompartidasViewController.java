package umu.tds.gastos.vista.controlador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import umu.tds.gastos.controlador.ControladorCuentasCompartidas;
import umu.tds.gastos.controlador.ObservadorCuentas;
import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.CuentaPorcentual;
import umu.tds.gastos.model.Participacion;

public class CuentasCompartidasViewController implements ObservadorCuentas {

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

	@FXML private Label lblMensaje;

	private final ControladorCuentasCompartidas controlador = ControladorCuentasCompartidas.getInstance();

	@FXML
	private void initialize() {
		configurarListaCuentas();
		configurarTablaParticipaciones();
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

		Optional<ButtonType> resultado = dialogo.showAndWait();
		if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
			return;
		}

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
		}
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

		if (cuenta == null) {
			lblNombreCuenta.setText("Selecciona una cuenta");
			lblTipoCuenta.setVisible(false);
			lblTipoCuenta.setManaged(false);
			lblTotalCuenta.setText("");
			tblParticipaciones.getItems().clear();
			return;
		}

		lblNombreCuenta.setText(cuenta.getNombre());
		lblTipoCuenta.setText((cuenta instanceof CuentaPorcentual) ? "PORCENTUAL" : "EQUITATIVA");
		lblTipoCuenta.setVisible(true);
		lblTipoCuenta.setManaged(true);
		lblTotalCuenta.setText(String.format("Total gastado: %.2f €", cuenta.getTotalGastado()));
		tblParticipaciones.getItems().setAll(cuenta.getParticipaciones());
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
