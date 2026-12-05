package org.example.service;

import org.example.model.Board;
import java.io.IOException;

public interface StorageService {
    void save(Board board) throws IOException;
    Board load() throws IOException;
}
