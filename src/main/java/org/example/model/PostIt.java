package org.example.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class PostIt {
    private String id;
    private String content;
    private String colorHex; // Ex: #FFFF00
    private double x;
    private double y;
    private double width;
    private double height;
    private String fontColorHex;
    private double fontSize;
    private LocalDateTime createdAt;
    private boolean completed;

    public PostIt() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
        this.completed = false;
        this.width = 200.0;
        this.height = 150.0;
        this.fontColorHex = "#000000"; // Preto por padrão
        this.fontSize = 14.0;
    }

    // Getters e Setters seguindo o padrão JavaBean
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }

    public double getY() { return y; }
    public void setY(double y) { this.y = y; }

    public double getWidth() { return width; }
    public void setWidth(double width) { this.width = width; }

    public double getHeight() { return height; }
    public void setHeight(double height) { this.height = height; }

    public String getFontColorHex() { return fontColorHex; }
    public void setFontColorHex(String fontColorHex) { this.fontColorHex = fontColorHex; }

    public double getFontSize() { return fontSize; }
    public void setFontSize(double fontSize) { this.fontSize = fontSize; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}
