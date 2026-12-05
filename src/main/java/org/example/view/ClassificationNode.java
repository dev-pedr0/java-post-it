package org.example.view;

import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import org.example.model.Classification;
import org.example.util.ColorUtil;

import java.util.function.Consumer;

public class ClassificationNode extends VBox {
    private final Classification classification;
    private final Label lblName;
    private final TextField txtEdit;

    public ClassificationNode(Classification c, Runnable onRefresh, Consumer<Classification> onSelect, Consumer<Classification> onDelete) {
        this.classification = c;

        setSpacing(8);
        setPadding(new Insets(10, 8, 8, 8));
        setAlignment(Pos.CENTER_LEFT);
        setCursor(Cursor.HAND);
        updateSelectionStyle();

        // Nome
        lblName = new Label(c.getName());
        lblName.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; " +
                "-fx-background-color: rgba(255,255,255,0.85); " +
                "-fx-text-fill: #2c2c2c; " +
                "-fx-padding: 4 8; " +
                "-fx-background-radius: 4;");

        // Campo de edição inline
        txtEdit = new TextField(c.getName());
        txtEdit.setManaged(false);
        txtEdit.setVisible(false);
        txtEdit.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-color: white;");

        // Linha inferior: Cor + Delete
        HBox bottom = new HBox(8);
        bottom.setAlignment(Pos.CENTER_LEFT);

        ColorPicker cp = new ColorPicker(Color.web(c.getColorHex()));
        cp.getCustomColors().clear();
        cp.getCustomColors().addAll(
                Color.web("#FF0000"), Color.web("#00FF00"), Color.web("#0000FF"),
                Color.web("#FFFF00"), Color.web("#FF00FF"), Color.web("#00FFFF")
        );

        Button btnDel = new Button("X");
        btnDel.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 11px;");
        btnDel.setOnAction(e -> onDelete.accept(classification));

        bottom.getChildren().addAll(cp, btnDel);

        getChildren().addAll(lblName, txtEdit, bottom);

        setupDragAndDrop(onRefresh);
        setupClickHandlers(onRefresh, onSelect);
        setupColorPicker(cp, onRefresh);
        setupDeleteButton(btnDel);
        setupEditing(onRefresh);
    }

    private void setupClickHandlers(Runnable onRefresh, Consumer<Classification> onSelect) {
        this.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                startEditing();
            } else if (e.getButton() == MouseButton.PRIMARY) {
                onSelect.accept(classification);
            }
        });
    }

    private void startEditing() {
        if ("Concluídos".equals(classification.getName())) return; // Não permite editar Concluídos

        txtEdit.setText(classification.getName());
        lblName.setManaged(false);
        lblName.setVisible(false);
        txtEdit.setManaged(true);
        txtEdit.setVisible(true);
        txtEdit.requestFocus();
        txtEdit.selectAll();
    }

    private void setupEditing(Runnable onRefresh) {
        txtEdit.setOnAction(e -> finishEditing(onRefresh));

        txtEdit.focusedProperty().addListener((obs, old, focused) -> {
            if (!focused) {
                finishEditing(onRefresh);
            }
        });
    }

    private void finishEditing(Runnable onRefresh) {
        String newName = txtEdit.getText().trim();
        if (!newName.isEmpty()) {
            classification.setName(newName);
        }
        lblName.setText(classification.getName());
        lblName.setManaged(true);
        lblName.setVisible(true);
        txtEdit.setManaged(false);
        txtEdit.setVisible(false);
        onRefresh.run();
    }

    private void setupDragAndDrop(Runnable onRefresh) {
        if ("Concluídos".equals(classification.getName())) {
            return; // Não permite mover Concluídos
        }

        setOnDragDetected(e -> {
            Dragboard db = startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(classification.getId());
            db.setContent(content);
            e.consume();
        });

        setOnDragOver(e -> {
            if (e.getDragboard().hasString() && !"Concluídos".equals(classification.getName())) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });

        setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasString()) {
                // A lógica de reordenação será feita no Controller
                e.setDropCompleted(true);
            }
            e.consume();
        });
    }

    private void setupColorPicker(ColorPicker cp, Runnable onRefresh) {
        cp.setOnAction(e -> {
            classification.setColorHex(ColorUtil.toHex(cp.getValue()));
            onRefresh.run();           // Atualiza lista
            updateSelectionStyle();    // Atualiza imediatamente esta própria node
        });
    }

    private void setupDeleteButton(Button btnDel) {
        btnDel.setOnMouseClicked(Event::consume); // Evita clique propagar
    }

    public void updateSelectionStyle() {
        String color = classification.getColorHex();
        String border = classification.isSelected()
                ? "-fx-border-color: #2196F3; -fx-border-width: 3; -fx-border-radius: 5;"
                : "-fx-border-color: transparent;";

        setStyle("-fx-background-color: " + color + "; " +
                "-fx-background-radius: 5; " + border);
    }
}