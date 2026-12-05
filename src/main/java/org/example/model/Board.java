package org.example.model;

import java.util.ArrayList;
import java.util.List;

public class Board {
    // Configurações de Cores (Hexadecimal)
    private String backgroundColor;
    private String defaultPostItColor;
    private String defaultClassificationColor;
    private double defaultFontSize;

    // Regras de Negócio
    private int maxPostIts;
    private int autoDeleteMonths;

    // Dados
    private List<Classification> classifications;

    public Board() {
        // Valores padrão iniciais
        this.backgroundColor = "#F4F4F4";
        this.defaultPostItColor = "#FFFF88";
        this.defaultClassificationColor = "#E0E0E0";
        this.maxPostIts = 100;
        this.autoDeleteMonths = 6;
        this.classifications = new ArrayList<>();
        this.defaultFontSize = 12.0;
    }

    // Getters e Setters
    public String getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

    public String getDefaultPostItColor() { return defaultPostItColor; }
    public void setDefaultPostItColor(String defaultPostItColor) { this.defaultPostItColor = defaultPostItColor; }

    public String getDefaultClassificationColor() { return defaultClassificationColor; }
    public void setDefaultClassificationColor(String defaultClassificationColor) { this.defaultClassificationColor = defaultClassificationColor; }

    public int getMaxPostIts() { return maxPostIts; }
    public void setMaxPostIts(int maxPostIts) { this.maxPostIts = maxPostIts; }

    public int getAutoDeleteMonths() { return autoDeleteMonths; }
    public void setAutoDeleteMonths(int autoDeleteMonths) { this.autoDeleteMonths = autoDeleteMonths; }

    public List<Classification> getClassifications() { return classifications; }
    public void setClassifications(List<Classification> classifications) { this.classifications = classifications; }

    public double getDefaultFontSize() { return defaultFontSize; }
    public void setDefaultFontSize(double defaultFontSize) { this.defaultFontSize = defaultFontSize; }
}
