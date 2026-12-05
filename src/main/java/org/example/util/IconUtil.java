package org.example.util;

import javafx.scene.image.Image;
import javafx.stage.Stage;

public class IconUtil {

    private static Image appIcon;

    public static Image getAppIcon() {
        if (appIcon == null) {
            try {
                appIcon = new Image(IconUtil.class.getResourceAsStream("/org/example/icon/app-icon.png"));
            } catch (Exception e) {
                System.err.println("Erro ao carregar ícone: " + e.getMessage());
            }
        }
        return appIcon;
    }

    public static void applyIcon(Stage stage) {
        if (stage != null && getAppIcon() != null) {
            stage.getIcons().add(getAppIcon());
        }
    }
}
