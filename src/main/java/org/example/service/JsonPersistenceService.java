package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.model.Board;
import org.example.model.PostIt;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

public class JsonPersistenceService implements StorageService {

    private static final String FILE_PATH = "data.json";

    /**
     * Nome da classificação gerada automaticamente pelo programa que é o único
     * alvo da exclusão automática por tempo.
     */
    private static final String CONCLUIDOS_NAME = "Concluídos";

    private final ObjectMapper mapper;

    public JsonPersistenceService() {
        this.mapper = new ObjectMapper();
        // Necessário para suportar LocalDateTime do Java 21
        this.mapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void save(Board board) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(new File(FILE_PATH), board);
    }

    @Override
    public Board load() throws IOException {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return new Board(); // Retorna um board vazio se não houver arquivo
        }

        Board board = mapper.readValue(file, Board.class);
        applyBusinessRules(board);
        return board;
    }

    /**
     * Aplica regras de negócio como a exclusão automática por tempo.
     * <p>
     * A exclusão por tempo se aplica apenas à classificação "Concluídos", que é
     * gerada automaticamente pelo programa. Post-its nas demais classificações
     * são sempre preservados, independentemente da data de criação.
     */
    private void applyBusinessRules(Board board) {
        if (board.getAutoDeleteMonths() <= 0) return;

        LocalDateTime cutoffDate = LocalDateTime.now().minusMonths(board.getAutoDeleteMonths());

        board.getClassifications().stream()
                .filter(classification -> CONCLUIDOS_NAME.equals(classification.getName()))
                .forEach(classification -> {
                    var filteredList = classification.getPostIts().stream()
                            .filter(p -> p.getCreatedAt() != null && p.getCreatedAt().isAfter(cutoffDate))
                            .collect(Collectors.toList());
                    classification.setPostIts(filteredList);
                });
    }
}
