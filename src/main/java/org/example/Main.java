package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.example.util.IconUtil;

import java.net.URL;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        URL url = getClass().getResource("/org/example/view/main_view.fxml");
        System.out.println("URL do FXML: " + url);
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/view/main_view.fxml"));
        Scene scene = new Scene(loader.load());
        Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.min(1400, screenBounds.getWidth() * 0.95));
        stage.setHeight(Math.min(900, screenBounds.getHeight() * 0.95));
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setTitle("Gerenciador de Atividades");
        stage.setMaximized(false);
        IconUtil.applyIcon(stage);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}