package org.example.view;

import javafx.event.Event;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import org.example.model.Classification;
import org.example.model.PostIt;
import org.example.util.ColorUtil;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class PostItNode extends VBox {
    private final PostIt postIt;
    private final Consumer<PostIt> onUpdate;
    private static final String CONCLUIDOS_NAME = "Concluídos";
    private final boolean isInConcluidos;

    public PostItNode(PostIt p, Consumer<PostIt> onUpdate, Consumer<PostIt> onDelete,
                      List<Classification> allClassifications, Consumer<Classification> onMove) {
        this.postIt = p;
        this.onUpdate = onUpdate;
        this.isInConcluidos = allClassifications.stream()
                .anyMatch(c -> "Concluídos".equals(c.getName()) && c.getPostIts().contains(p));

        setPrefSize(p.getWidth(), p.getHeight());
        setLayoutX(p.getX());
        setLayoutY(p.getY());
        updateVisualStack();

        // Área de Texto
        TextArea area = new TextArea(p.getContent());
        area.setEditable(!isInConcluidos);
        area.setWrapText(true);
        VBox.setVgrow(area, Priority.ALWAYS);
        applyTextStyles(area);

        area.textProperty().addListener((obs, old, val) -> {
            p.setContent(val);
            onUpdate.accept(p);
        });

        // O Rodapé: StackPane permite sobrepor elementos
        StackPane footer = new StackPane();
        footer.setMaxWidth(Double.MAX_VALUE);
        footer.setAlignment(Pos.BOTTOM_RIGHT);

        // Botão Concluir e Alça de Redimensionamento
        Button btnComplete = new Button(p.isCompleted() ? "Reativar" : "Concluir");
        btnComplete.setMaxWidth(Double.MAX_VALUE);
        StackPane.setAlignment(btnComplete, Pos.CENTER);
        btnComplete.setOnAction(e -> {
            handleCompleteButton(btnComplete, allClassifications, onMove);
        });

        // A Alça de Redimensionamento (um triângulo visual no cantinho)
        Region resizer = new Region();
        resizer.setPrefSize(15, 15);
        resizer.setMaxSize(15, 15);
        resizer.setCursor(Cursor.SE_RESIZE);
        // Estilo visual de "cantinho" para não interferir no botão
        resizer.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-shape: 'M 0 10 L 10 10 L 10 0 Z';");

        final Delta resizeDelta = new Delta();

        resizer.setOnMousePressed(e -> {
            // Guarda a posição inicial do mouse e o tamanho atual do Post-it
            resizeDelta.x = e.getSceneX();
            resizeDelta.y = e.getSceneY();
            resizeDelta.initialWidth = getWidth();
            resizeDelta.initialHeight = getHeight();
            e.consume(); // Impede que o clique inicie um "arraste" do post-it
        });

        resizer.setOnMouseDragged(e -> {
            // Calcula o deslocamento total desde o clique inicial
            double deltaX = e.getSceneX() - resizeDelta.x;
            double deltaY = e.getSceneY() - resizeDelta.y;

            double newW = Math.max(150, resizeDelta.initialWidth + deltaX);
            double newH = Math.max(100, resizeDelta.initialHeight + deltaY);

            setPrefSize(newW, newH);
            postIt.setWidth(newW);
            postIt.setHeight(newH);

            // CRITICAL: Consome o evento para o PostItNode não "sentir" o arraste
            e.consume();

            // Opcional: onUpdate aqui pode ser pesado.
            // É melhor salvar apenas no MouseReleased, mas se quiser tempo real, mantenha:
            onUpdate.accept(postIt);
        });

        // Opcional: Consome no release também para garantir limpeza
        resizer.setOnMouseReleased(Event::consume);

        // Adiciona o botão e a alça por cima no canto
        footer.getChildren().addAll(btnComplete, resizer);
        this.getChildren().addAll(area, footer);
        setupContextMenu(area, onDelete, allClassifications, onMove);
        setupDragAndDrop();
    }

    private void applyTextStyles(TextArea area) {
        area.setStyle("-fx-background-color: transparent; -fx-control-inner-background: transparent; " +
                "-fx-font-size: " + postIt.getFontSize() + "pt; " +
                "-fx-text-fill: " + postIt.getFontColorHex() + ";");
        setStyle("-fx-background-color: " + postIt.getColorHex() + "; -fx-padding: 10; -fx-background-radius: 5; " +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.2), 8, 0, 0, 4);");
    }

    private void updateVisualStack() {
        setOpacity(postIt.isCompleted() ? 0.6 : 1.0);
    }

    private void setupContextMenu(TextArea area, Consumer<PostIt> onDelete,
                                  List<Classification> allClassifications, Consumer<Classification> onMove) {
        ContextMenu menu = new ContextMenu();

        // ==================== COR DE FUNDO DO POST-IT ====================
        MenuItem itemBgColor = new MenuItem("Cor do Post-it");
        // Cria um pequeno quadrado que mostra a cor atual
        javafx.scene.shape.Rectangle bgIndicator = new javafx.scene.shape.Rectangle(150, 12, Color.web(postIt.getColorHex()));
        bgIndicator.setStroke(Color.GRAY); // Borda cinza sutil
        itemBgColor.setGraphic(bgIndicator);

        itemBgColor.setOnAction(e -> {
            ColorPicker cp = new ColorPicker(Color.web(postIt.getColorHex()));
            cp.getCustomColors().clear();
            cp.getCustomColors().addAll(
                    Color.web("#FF0000"), Color.web("#00FF00"), Color.web("#0000FF"),
                    Color.web("#FFFF00"), Color.web("#FF00FF"), Color.web("#00FFFF")
            );
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Cor do Post-it");
            dialog.setHeaderText("Escolha a cor de fundo:");
            dialog.getDialogPane().setContent(cp);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                String hexColor = ColorUtil.toHex(cp.getValue());
                postIt.setColorHex(hexColor);
                bgIndicator.setFill(cp.getValue()); // Atualiza o quadradinho no menu para a nova cor
                applyTextStyles(area);
                onUpdate.accept(postIt);
            }
        });

        // ==================== COR DA LETRA ====================
        MenuItem itemFontColor = new MenuItem("Cor da Letra");
        // Cria o indicador para a cor da fonte
        javafx.scene.shape.Rectangle fontIndicator = new javafx.scene.shape.Rectangle(150, 12, Color.web(postIt.getFontColorHex()));
        fontIndicator.setStroke(Color.GRAY);
        itemFontColor.setGraphic(fontIndicator);

        itemFontColor.setOnAction(e -> {
            ColorPicker cp = new ColorPicker(Color.web(postIt.getFontColorHex()));
            cp.getCustomColors().clear();
            cp.getCustomColors().addAll(
                    Color.web("#FF0000"), Color.web("#00FF00"), Color.web("#0000FF"),
                    Color.web("#FFFF00"), Color.web("#FF00FF"), Color.web("#00FFFF")
            );
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Cor da Letra");
            dialog.setHeaderText("Escolha a cor do texto:");
            dialog.getDialogPane().setContent(cp);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                Color selectedColor = cp.getValue();
                postIt.setFontColorHex(ColorUtil.toHex(selectedColor));
                fontIndicator.setFill(selectedColor); // Atualiza o quadradinho no menu para a nova cor
                applyTextStyles(area);
                onUpdate.accept(postIt);
            }
        });

        // Tamanho da Fonte
        MenuItem itemFontSize = new MenuItem("Tamanho da Letra");
        Slider slider = new Slider(8, 32, postIt.getFontSize());
        slider.valueProperty().addListener((obs, old, val) -> {
            postIt.setFontSize(val.doubleValue());
            applyTextStyles(area);
            onUpdate.accept(postIt);
        });
        itemFontSize.setGraphic(slider);

        // Mover para
        Menu moveMenu = new Menu("Mover para...");

        for (Classification c : allClassifications) {
            // Não criamos um item para a categoria onde o post-it já está
            MenuItem target = new MenuItem(c.getName());

            target.setOnAction(e -> {
                // O "onMove" é a ponte que liga o Node ao MainController
                onMove.accept(c);
            });

            moveMenu.getItems().add(target);
        }

        MenuItem delete = new MenuItem("Excluir Nota");
        delete.setOnAction(e -> onDelete.accept(postIt));

        menu.getItems().addAll(itemBgColor, itemFontColor, itemFontSize, new SeparatorMenuItem(), moveMenu, delete);
        this.setOnContextMenuRequested(e -> menu.show(this, e.getScreenX(), e.getScreenY()));
    }

    private void setupDragAndDrop() {
        final Delta dragDelta = new Delta();
        this.setOnMousePressed(e -> {
            dragDelta.x = getLayoutX() - e.getSceneX();
            dragDelta.y = getLayoutY() - e.getSceneY();
            toFront();
        });
        this.setOnMouseDragged(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                // 1. Calcula a posição potencial
                double newX = e.getSceneX() + dragDelta.x;
                double newY = e.getSceneY() + dragDelta.y;
                // 2. Obtém os limites do Canvas (o pai do PostItNode)
                // Usamos parent.getLayoutBounds() para saber o tamanho da área permitida
                double canvasWidth = getParent().getLayoutBounds().getWidth();
                double canvasHeight = getParent().getLayoutBounds().getHeight();
                // 3. Aplica a restrição (Clamping)
                // Restrição X: não menor que 0, não maior que a largura do canvas menos a largura do post-it
                if (newX < 0) newX = 0;
                if (newX + getWidth() > canvasWidth) newX = canvasWidth - getWidth();

                // Restrição Y: não menor que 0, não maior que a altura do canvas menos a altura do post-it
                if (newY < 0) newY = 0;
                if (newY + getHeight() > canvasHeight) newY = canvasHeight - getHeight();

                // 4. Aplica as coordenadas validadas
                setLayoutX(newX);
                setLayoutY(newY);
                postIt.setX(newX);
                postIt.setY(newY);
            }
        });
        this.setOnMouseReleased(e -> onUpdate.accept(postIt));
    }

    private static class Delta {
        double x, y;
        double initialWidth, initialHeight;
    }

    private void handleCompleteButton(Button btn, List<Classification> allClassifications, Consumer<Classification> onMove) {
        boolean wasCompleted = postIt.isCompleted();
        postIt.setCompleted(!wasCompleted);

        if (!wasCompleted) {
            // Concluindo → mover para Concluídos
            allClassifications.stream()
                    .filter(c -> "Concluídos".equals(c.getName()))
                    .findFirst()
                    .ifPresent(onMove::accept);
        } else {
            // Reativando → apenas salva o estado (não move automaticamente)
            // O usuário poderá mover manualmente para outra classificação
            onUpdate.accept(postIt);
            updateVisualStack();
            btn.setText("Concluir");
        }
    }
}