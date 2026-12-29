package umu.tds.gastos;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application{

	@Override
	public void start(Stage primaryStage) throws Exception {
		FXMLLoader loader = new FXMLLoader(
				App.class.getResource("/umu/tds/gastos/view/main-view.fxml"));
		Scene scene = new Scene(loader.load(), 1000, 680);
		primaryStage.setTitle("Gestión de Gastos - TDS");
		primaryStage.setScene(scene);
		primaryStage.show();
		
	}
	
	public static void main(String[] args) {
		launch(args);
	}
}
