package main;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import atlantafx.base.theme.PrimerDark;
import db.DatabaseConnection;
import javafx.application.Application;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import operation.DeleteOperations;
import operation.InsertOperations;
import operation.SelectOperation;
import operation.UpdateOperations;
import operation.ViewManager;

public class SakilaDB extends Application{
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

	private Button btnLimit = new Button("Ierobežot(LIMIT)");
	private Button btnAsc = new Button("ASC");
	private Button btnDesc = new Button("DESC");

	private boolean limited = false;
	private int limitValue = 0;
	private String sortDirection = null;
	
	public static void main(String[] args) {
		launch(args);
	}
	@Override
	public void start(Stage stage) throws Exception {
		Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
		
		try {
			con = DatabaseConnection.getConnection();
			databaseView = ViewManager.getDatabaseViews(con);
		}catch (Exception e) {
			showAlert("Savienojuma kļūda: ", e.getMessage());
		}
		
		tableSelector.getItems().add("--- Tabulas ---");
		tableSelector.getItems().addAll("city");		//Pašai jāpieliek pārējās tabulas
		tableSelector.getItems().addAll("actor");
		tableSelector.getItems().addAll("customer");
		tableSelector.getItems().addAll("film");
		
		if(databaseView.isEmpty()) {
			tableSelector.getItems().add("--- NAV ATRASTS NEVIENS SKATS ---");
			showAlert("Informācija", "Datubāzē pagaidām nav neviens skats");
		} else {
			tableSelector.getItems().add("--- SKATI ---");
			tableSelector.getItems().addAll(databaseView);
		}
		
		btnSelect.setOnAction(e -> {
			limited = false;
			limitValue = 0;
			loadData();
			});
		btnInsert.setOnAction(e -> showInsertUpdateDialog(false));
		btnUpdate.setOnAction(e -> showInsertUpdateDialog(true));
		btnDelete.setOnAction(e -> performDelete());
		
		btnLimit.setOnAction(e -> limitSelect());
		btnAsc.setOnAction(e -> {
			sortDirection = "ASC";
			loadData();
		});
		
		btnDesc.setOnAction(e -> {
			sortDirection = "DESC";
			loadData();
		});
		
		tableSelector.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
			boolean isSeperator = (newVal == null || newVal.startsWith("---"));
			btnSelect.setDisable(isSeperator);
			btnInsert.setDisable(isSeperator);
			btnUpdate.setDisable(isSeperator);
			btnDelete.setDisable(isSeperator);
		});
		
		tableSelector.getSelectionModel().select(1);
		HBox topBox = new HBox(10, new Label("Tabula/Skats:"), tableSelector, btnSelect);
		
		topBox.setPadding(new Insets(10));
		
		HBox midBox = new HBox(10, btnAsc, btnDesc, btnLimit);
		midBox.setPadding(new Insets(10));
		
		HBox bottomBox = new HBox(10, btnInsert, btnUpdate, btnDelete);
		
		VBox root = new VBox(10, topBox,midBox, table, bottomBox);
		stage.setScene(new Scene(root, 900, 600));
		stage.setTitle("Sakila DB APP");
		stage.getIcons().add(new Image(getClass().getResourceAsStream("/icon.png")));
		stage.show();
		loadData();
	}
	
	private void loadData() {
		String selectedTable = tableSelector.getValue();
		if(selectedTable == null || selectedTable.startsWith("---")) return;
		
		try {
			Integer activeLimit = limited ? limitValue : null;
			currentColumns = SelectOperation.populateTable(con, selectedTable, table, activeLimit, sortDirection);
		} catch(Exception e) {
			showAlert("Kļūda atlasot datus", e.getMessage());
		}
	}
	
	private void limitSelect() {
		Alert dialog = new Alert(Alert.AlertType.INFORMATION);
		dialog.setTitle("Limits");
		
		dialog.setHeaderText("Kādu limitu likt?");
		
		dialog.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);

		List<TextField> textFields = new ArrayList<>();
		
		
		GridPane grid = new GridPane();
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setPadding(new Insets(20));
		
		grid.add(new Label("Limits: "), 0, 0);
		TextField tf = new TextField();
		textFields.add(tf);
		
		grid.add(tf, 1, 0);
		
		dialog.getDialogPane().setContent(grid);
		
		Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
		
		okButton.addEventFilter(ActionEvent.ACTION, event -> {
			String input = tf.getText().trim();
			if(input.isEmpty()) {
				showAlert("Kļūda!", "Ievadi skaitli, kas lielāks par nulli!");
				event.consume();
				return;
			}
			try {
				int val = Integer.parseInt(input);
				
				if(val <= 0) {
					showAlert("Kļūda!", "Limits nevar būt vienāds vai mazāks par 0!");
					event.consume();
					return;
				} 
				
				limitValue = val;
				limited = true;
				loadData();
				
			} catch(NumberFormatException e) {
				showAlert("Kļūda", "Ievadi derīgu skaitli!");
				event.consume();
			}
		});
		dialog.showAndWait();
		
	}
	
	private void showAlert(String title, String msg) {
		Alert alert = new Alert(Alert.AlertType.INFORMATION);
		alert.setTitle(title);
		alert.setHeaderText(null);
		alert.setContentText(msg);
		alert.showAndWait();
	}
	
	private void showInsertUpdateDialog(boolean isUpdate) {
		String tableName = tableSelector.getValue();
		if(tableName == null || tableName.startsWith("---")) return;
		
		if(databaseView.contains(tableName)) {
			showAlert("Uzmanību!", "Izvēlētais objekts ir skats! Datus tajā mainīt nevar!");
			return;
		}
		
		loadData();
		
		Alert dialog = new Alert(Alert.AlertType.INFORMATION);
		dialog.setTitle(isUpdate ? "UPDATE "+tableName : "INSERT "+tableName);
		
		dialog.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
		
		if(isUpdate) {
			dialog.setHeaderText("Aizpildi laukus, lai atjauninātu:");
		} else {
			dialog.setHeaderText("Aizpildi laukus, lai ievietotu:");
		}
		
		GridPane grid = new GridPane();
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setPadding(new Insets(20));
		
		List<String> activeColumns = new ArrayList<>();
		List<TextField> textFields = new ArrayList<>();
		
		int gridRow = 0;
		for(int i=0; i<currentColumns.size(); i++) {
			String colName = currentColumns.get(i);
			String lowerCol = colName.toLowerCase();
			
			if(!isUpdate) {
				if(colName.equalsIgnoreCase("last_update") || colName.equalsIgnoreCase("create_date")) {
					continue;
				}
			}
			
			if(!isUpdate && (lowerCol.equals(tableName.toLowerCase()+"_id") || (i == 0 && lowerCol.endsWith("_id")))) {
				continue;
			}
			
			activeColumns.add(colName);
			grid.add(new Label(colName+ ": "), 0, gridRow);
			TextField tf = new TextField();
			if(isUpdate && i == 0) {
				tf.setPromptText("Ievadi esošu ID: ");
			}
			textFields.add(tf);
			grid.add(tf, 1, gridRow);
			gridRow++;
		}
		
		dialog.getDialogPane().setContent(grid);
		Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
		okButton.addEventFilter(ActionEvent.ACTION, event -> {
			try {
				List<String> values = new ArrayList<>();
				for(int i=0; i<textFields.size(); i++) {
					String colName = activeColumns.get(i);
					String rawValue = textFields.get(i).getText();
					values.add(rawValue);
				}
				
				if(isUpdate) {
					int rowAffected = UpdateOperations.updateRecord(con, tableName, activeColumns, values);
					
					if(rowAffected > 0) {
						showAlert("Veiksmīgi!", "Ieraksts tika atjaunināts!");
						loadData();
					} else {
						String pkColumn = currentColumns.get(0);
						String pkValue = values.get(0);
						showAlert("Informācija", "Ieraksts ar " + pkColumn + " = " + pkValue + " netika atrasts!");
						event.consume();
					}
				} else {
					InsertOperations.insertRecord(con, tableName, activeColumns, values);
					showAlert("Veiksmīgi!", "Ievietots jauns ieraksts!");
					loadData();
				}
			} catch(Exception e) {
				showAlert("SQL kļūda", e.getMessage());
				event.consume();
			}
		});
		dialog.showAndWait();
	}
	
	private void performDelete() {
		String tableName = tableSelector.getValue();
		if(tableName == null || tableName.startsWith("---")) return;
		
		if(databaseView.contains(tableName)) {
			showAlert("Uzmanību!", "No skata dzēst nedrīkst!");
			return;
		}
		
		loadData();
		Alert dialog = new Alert(Alert.AlertType.ERROR);
		dialog.setTitle("DELETE FROM " + tableName);
		
		dialog.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
		
		
		
		
		GridPane grid = new GridPane();
		
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setPadding(new Insets(20));
		List<String> pkColumns = new ArrayList<>();
		List<TextField> textFields = new ArrayList<>();
		
		pkColumns.add(currentColumns.isEmpty() ? "ID" : currentColumns.get(0));
		
		
		for(int i=0; i<pkColumns.size(); i++) {
			String colName = pkColumns.get(i);
			grid.add(new Label(colName+": "), 0, i);
			TextField tf = new TextField();
			textFields.add(tf);
			grid.add(tf, 1, i);
		}
		
		
		dialog.getDialogPane().setContent(grid);
		Button okButton = (Button)dialog.getDialogPane().lookupButton(ButtonType.OK);
		okButton.addEventFilter(ActionEvent.ACTION, event -> {
			
			try {
				List<String> validPkValues = new ArrayList<>();
				for(int i=0; i<pkColumns.size(); i++) {
					String columnName = pkColumns.get(i);
					String rawValue = textFields.get(i).getText();
					validPkValues.add(rawValue);
				}
				
				int rowsAffected = 0;
				
				rowsAffected = DeleteOperations.deleteRecord(con, tableName, 
						pkColumns.get(0), validPkValues.get(0));
				
				if(rowsAffected > 0){
					showAlert("Veiksmīgi dzēsts!", "Ieraksti dzēsti " + rowsAffected);
				} else {
					showAlert("Dzēšana nenotika!", "Norādītais ieraksts netika atrasts!");
				}
			}catch (IllegalArgumentException e) {
				showAlert("Ievades datu kļūda!", e.getMessage());
				event.consume();
			} catch (SQLException e) {
				showAlert("SQL kļūda!", e.getMessage());
			}
		});
		dialog.showAndWait();
	}

}
