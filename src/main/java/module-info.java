module org.example {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;

    // Permite que o JavaFX acesse seus controllers e FXML
    opens org.example.controller to javafx.fxml;
    // Permite que o Jackson acesse seus modelos para salvar/ler JSON
    opens org.example.model to com.fasterxml.jackson.databind;
    // Permite que o JavaFX carregue a classe principal
    opens org.example to javafx.graphics, javafx.fxml;

    exports org.example;
    exports org.example.util;
    opens org.example.util to javafx.fxml, javafx.graphics;
}