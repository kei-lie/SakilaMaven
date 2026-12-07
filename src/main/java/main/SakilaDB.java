package main;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import atlantafx.base.theme.PrimerDark;
import javafx.application.Application;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

public class SakilaDB {
	private Connection con;
	private TableView<ObservableList<String>> table = new TableView<>();

	private List<String> currentColumns = new ArrayList<>();
	private List<String> databaseView = new ArrayList<>();
	private ComboBox<String> tableSelector
	=new ComboBox<>();
	
	private Button btnSelect = new Button("Atlasīt (SELECT)");
	private Button btnInsert = new Button("Ievietot (INSERT)");
	private Button btnUpdate = new Button("Atjaunot (UPDATE)");
	private Button btnDelete = new Button("Dzēst (DELETE)");
	

	public static void main(String[] args) {
		launch(args);
	}

	@Override
	public void start(Stage stage) throws Exception {
		Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
	}
}
