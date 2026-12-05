package org.example.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.example.model.Board;
import org.example.util.ColorUtil;

public class ConfigController {

    @FXML private ColorPicker cpPostIt, cpClass, cpBackground;
    @FXML private Spinner<Integer> spMax, spMonths;
    @FXML private Spinner<Double> spFontSize;

    private Board board;
    private Runnable onSaveCallback;

    public void initData(Board board, Runnable onSaveCallback) {
        this.board = board;
        this.onSaveCallback = onSaveCallback;

        setupColorPicker(cpPostIt, board.getDefaultPostItColor());
        setupColorPicker(cpClass, board.getDefaultClassificationColor());
        setupColorPicker(cpBackground, board.getBackgroundColor());

        spMax.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 1000, board.getMaxPostIts()));
        spMonths.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 60, board.getAutoDeleteMonths()));

        spFontSize.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(8, 32, board.getDefaultFontSize(), 1));
    }

    private void setupColorPicker(ColorPicker cp, String initialColor) {
        if (cp != null) {
            cp.setValue(Color.web(initialColor));
            cp.getCustomColors().clear();
            cp.getCustomColors().addAll(
                    Color.web("#FF0000"), Color.web("#00FF00"), Color.web("#0000FF"),
                    Color.web("#FFFF00"), Color.web("#FF00FF"), Color.web("#00FFFF")
            );
        }
    }

    @FXML
    private void handleSave() {
        board.setDefaultPostItColor(ColorUtil.toHex(cpPostIt.getValue()));
        board.setDefaultClassificationColor(ColorUtil.toHex(cpClass.getValue()));
        board.setBackgroundColor(ColorUtil.toHex(cpBackground.getValue()));
        board.setMaxPostIts(spMax.getValue());
        board.setAutoDeleteMonths(spMonths.getValue());
        board.setDefaultFontSize(spFontSize.getValue());

        if (onSaveCallback != null) {
            onSaveCallback.run();
        }

        ((Stage) cpPostIt.getScene().getWindow()).close();
    }

    @FXML
    private void handleCancel() {
        ((Stage) cpPostIt.getScene().getWindow()).close();
    }
}