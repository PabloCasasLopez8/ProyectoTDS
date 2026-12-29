package umu.tds.gastos.vista.controlador;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class MainViewController {
	
    @FXML
    private Label lblEstado;

    @FXML
    private Tab tabGastos;

    @FXML
    private TabPane tabPanePrincipal;
    
    @FXML
	private void initialize() {
		lblEstado.setText("Aplicación lista.");
	}
}
