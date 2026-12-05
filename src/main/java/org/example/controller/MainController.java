package org.example.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.model.*;
import org.example.service.*;
import org.example.util.IconUtil;
import org.example.view.*;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.scene.control.TextInputDialog;

public class MainController implements Initializable {
    @FXML private AnchorPane anchorPaneCanvas;
    @FXML private VBox vboxClassifications;
    @FXML private ColorPicker cpBackground;
    @FXML private StackPane loadingOverlay;
    @FXML private Button btnConfig;
    private Board board;
    private volatile boolean isRendering = false;
    private final StorageService storageService = new JsonPersistenceService();
    private static final String CONCLUIDOS_NAME = "Concluídos";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupLoadingOverlay();
        loadBoard();
        ensureConcluidosClassification();
        ensureConcluidosClassification();
        renderClassificationList();
        setupClassificationDragAndDrop();
        updateBackgroundColorPicker();
        if (!board.getClassifications().isEmpty()) {
            selectClassification(board.getClassifications().get(0));
        } else {
            renderBoard();
        }
        anchorPaneCanvas.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) createNewPostIt(e.getX(), e.getY());
        });
        if (btnConfig != null) {
            btnConfig.setOnAction(e -> openConfig());
        }
    }

    private void setupLoadingOverlay() {
        loadingOverlay.getChildren().clear();

        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setMaxSize(50, 50);

        loadingOverlay.getChildren().add(indicator);
        loadingOverlay.setStyle("-fx-background-color: rgba(255, 255, 255, 0.7);");

        // Garante que ele comece invisível, mas pronto para ser usado
        loadingOverlay.setVisible(false);

        // Bloqueia cliques no que está atrás:
        loadingOverlay.setMouseTransparent(true);
    }

    private void loadBoard() {
        try {
            this.board = storageService.load();
            renderBoard();
        } catch (Exception e) { this.board = new Board(); }
    }

    private void renderClassificationList() {
        vboxClassifications.getChildren().clear();
        for (Classification c : board.getClassifications()) {
            vboxClassifications.getChildren().add(new ClassificationNode(
                    c,
                    this::saveAndRefresh,
                    this::selectClassification,
                    this::confirmDeleteClassification
            ));
        }
    }

    private void renderBoard() {
        anchorPaneCanvas.getChildren().clear();
        anchorPaneCanvas.setStyle("-fx-background-color: " + board.getBackgroundColor());

        Classification selected = board.getClassifications().stream()
                .filter(Classification::isSelected)
                .findFirst()
                .orElse(null);

        if (selected == null) return;

        for (PostIt p : selected.getPostIts()) {
            renderPostIt(p);
        }
    }

    private void renderPostIt(PostIt p) {
        PostItNode node = new PostItNode(
                p,
                post -> saveBoard(),
                this::deletePostIt,
                board.getClassifications(),
                target -> movePostIt(p, target)
        );
        anchorPaneCanvas.getChildren().add(node);
    }

    private void createNewPostIt(double x, double y) {
        Classification selected = board.getClassifications().stream()
                .filter(Classification::isSelected)
                .findFirst()
                .orElse(board.getClassifications().getFirst());

        if (selected != null && "Concluídos".equals(selected.getName())) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Ação não permitida");
            alert.setContentText("Não é possível criar post-its diretamente na classificação 'Concluídos'.");
            IconUtil.applyIcon((Stage) alert.getDialogPane().getScene().getWindow());
            alert.showAndWait();
            return;
        }

        // Verifica o limite máximo definido no Board
        long totalPostIts = board.getClassifications().stream()
                .mapToLong(c -> c.getPostIts().size()).sum();

        if (totalPostIts >= board.getMaxPostIts()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Limite atingido");
            alert.setContentText("Você atingiu o limite máximo de " + board.getMaxPostIts() + " Post-its.");
            IconUtil.applyIcon((Stage) alert.getDialogPane().getScene().getWindow());
            alert.showAndWait();
            return;
        }

        // Garantir que exista ao menos uma categoria
        if (board.getClassifications().isEmpty() ||
                board.getClassifications().stream().allMatch(c -> "Concluídos".equals(c.getName()))) {
            Classification defaultClass = new Classification();
            defaultClass.setName("Geral");
            defaultClass.setColorHex(board.getDefaultClassificationColor());
            defaultClass.setSelected(true); // Já nasce selecionada
            board.getClassifications().add(defaultClass);
        }

        // Cria o objeto PostIt com as configurações padrão do Board
        PostIt newPost = new PostIt();
        newPost.setX(x);
        newPost.setY(y);
        newPost.setContent("Nova Nota");
        newPost.setColorHex(board.getDefaultPostItColor());
        newPost.setFontSize(board.getDefaultFontSize());

        assert selected != null;
        selected.getPostIts().add(newPost);
        saveAndRefresh();
    }

    @FXML
    private void handleNewClassification() {
        TextInputDialog dialog = new TextInputDialog("Nova Classificação");
        dialog.setTitle("Nova Classificação");
        dialog.setHeaderText("Nome da nova classificação:");
        IconUtil.applyIcon((Stage) dialog.getDialogPane().getScene().getWindow());

        dialog.showAndWait().ifPresent(name -> {
            if (!name.trim().isEmpty()) {
                Classification nova = new Classification();
                nova.setName(name.trim());
                nova.setColorHex(board.getDefaultClassificationColor());
                board.getClassifications().add(nova);

                ensureConcluidosClassification();   // Garante Concluídos no final
                saveBoard();
                renderClassificationList();
                saveAndRefresh();

                // Seleciona a nova
                selectClassification(nova);
            }
        });
    }

    private void selectClassification(Classification selected) {
        if (selected == null || isRendering) return;

        // Atualiza modelo
        board.getClassifications().forEach(c -> c.setSelected(c == selected));

        // Atualiza visual da lista
        vboxClassifications.getChildren().forEach(node -> {
            if (node instanceof ClassificationNode cn) cn.updateSelectionStyle();
        });

        loadingOverlay.setVisible(true);
        loadingOverlay.setMouseTransparent(false);
        isRendering = true;

        Platform.runLater(() -> {
            try {
                renderBoard();
            } finally {
                loadingOverlay.setVisible(false);
                loadingOverlay.setMouseTransparent(true);
                isRendering = false;
            }
        });
    }

    private void confirmDeleteClassification(Classification c) {
        if ("Concluídos".equals(c.getName())) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Ação não permitida");
            alert.setContentText("A classificação 'Concluídos' não pode ser excluída.");
            IconUtil.applyIcon((Stage) alert.getDialogPane().getScene().getWindow());
            alert.showAndWait();
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmar Exclusão");
        alert.setHeaderText("Excluir classificação: " + c.getName());
        alert.setContentText("Isso apagará todos os post-its contidos nela. Tem certeza?");
        IconUtil.applyIcon((Stage) alert.getDialogPane().getScene().getWindow());

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                board.getClassifications().remove(c);
                saveBoard();
                renderClassificationList();

                // Se a excluída era a selecionada, seleciona a primeira
                if (board.getClassifications().stream().noneMatch(Classification::isSelected) &&
                        !board.getClassifications().isEmpty()) {
                    selectClassification(board.getClassifications().get(0));
                }
            }
        });
    }

    private void movePostIt(PostIt p, Classification target) {
        // Remove de onde estiver
        board.getClassifications().forEach(c -> c.getPostIts().remove(p));

        // Adiciona na nova categoria
        target.getPostIts().add(p);

        // Salva a alteração no arquivo JSON
        saveBoard();

        // Salva e atualiza. Como a categoria selecionada não mudou,
        // o post-it simplesmente "desaparecerá" da visão atual.
        saveAndRefresh();
    }

    private void deletePostIt(PostIt p) {
        board.getClassifications().forEach(c -> c.getPostIts().remove(p));
        saveAndRefresh();
    }

    private void saveAndRefresh() {
        saveBoard(); // salva primeiro
        javafx.application.Platform.runLater(this::renderBoard); // depois atualiza UI
    }

    private void saveBoard() {
        try {
            storageService.save(board);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleBackgroundColorChange() {
        // cpBackground deve estar declarado com @FXML no topo do Controller
        if (cpBackground != null) {
            String hexColor = org.example.util.ColorUtil.toHex(cpBackground.getValue());
            board.setBackgroundColor(hexColor);
            saveAndRefresh(); // Aplica a cor ao AnchorPane e salva no arquivo
        }
    }

    private void ensureConcluidosClassification() {
        // Remove se existir duplicada
        board.getClassifications().removeIf(c -> "Concluídos".equals(c.getName()) &&
                board.getClassifications().stream().filter(x -> "Concluídos".equals(x.getName())).count() > 1);

        boolean hasConcluidos = board.getClassifications().stream()
                .anyMatch(c -> "Concluídos".equals(c.getName()));

        if (!hasConcluidos) {
            Classification concluidos = new Classification();
            concluidos.setName("Concluídos");
            concluidos.setColorHex("#D3D3D3");
            concluidos.setSelected(false);
            board.getClassifications().add(concluidos);
        }

        // Garante que Concluídos seja sempre o último
        board.getClassifications().sort((a, b) -> {
            if ("Concluídos".equals(a.getName())) return 1;
            if ("Concluídos".equals(b.getName())) return -1;
            return 0;
        });
    }

    private Classification getConcluidosClassification() {
        return board.getClassifications().stream()
                .filter(c -> CONCLUIDOS_NAME.equals(c.getName()))
                .findFirst()
                .orElse(null);
    }

    // Método para abrir configurações
    @FXML
    private void openConfig() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/view/config_view.fxml"));
            Parent root = loader.load();

            ConfigController configController = loader.getController();
            configController.initData(board, this::saveAndRefreshAfterConfig);

            Stage stage = new Stage();
            stage.setTitle("Configurações do Board");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.initModality(Modality.APPLICATION_MODAL);
            IconUtil.applyIcon(stage);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Não foi possível abrir as configurações.");
            IconUtil.applyIcon((Stage) alert.getDialogPane().getScene().getWindow());
            alert.showAndWait();
        }
    }

    private void saveAndRefreshAfterConfig() {
        ensureConcluidosClassification();
        saveBoard();
        renderClassificationList();   // Atualiza cores padrão das classificações
        renderBoard();                // Atualiza fundo se alterado
        updateBackgroundColorPicker();
    }

    private void updateBackgroundColorPicker() {
        if (cpBackground != null && board != null) {
            cpBackground.setValue(javafx.scene.paint.Color.web(board.getBackgroundColor()));
        }
    }

    private void setupClassificationDragAndDrop() {
        vboxClassifications.setOnDragOver(e -> {
            if (e.getDragboard().hasString()) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });

        vboxClassifications.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasString()) {
                String draggedId = db.getString();

                // Encontra o node arrastado
                Classification dragged = board.getClassifications().stream()
                        .filter(c -> draggedId.equals(c.getId()))
                        .findFirst().orElse(null);

                if (dragged == null || "Concluídos".equals(dragged.getName())) {
                    e.setDropCompleted(false);
                    return;
                }

                // Calcula nova posição (baseado na posição do mouse)
                double y = e.getY();
                int targetIndex = 0;

                for (var child : vboxClassifications.getChildren()) {
                    if (child instanceof ClassificationNode node) {
                        if (y < child.getLayoutY() + child.getBoundsInParent().getHeight() / 2) {
                            break;
                        }
                        targetIndex++;
                    }
                }

                // Não permite colocar após Concluídos
                if (targetIndex >= board.getClassifications().size() - 1) {
                    targetIndex = board.getClassifications().size() - 2;
                }

                board.getClassifications().remove(dragged);
                board.getClassifications().add(Math.max(0, targetIndex), dragged);

                ensureConcluidosClassification();
                renderClassificationList();
                saveBoard();
                e.setDropCompleted(true);
            }
        });
    }

    private void applyIconToStage(Stage stage) {
        IconUtil.applyIcon(stage);
    }
}