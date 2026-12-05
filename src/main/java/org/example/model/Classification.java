package org.example.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Classification {
    private String id;
    private String name;
    private String colorHex;
    private List<PostIt> postIts;
    private boolean selected;

    public Classification() {
        this.id = UUID.randomUUID().toString();
        this.postIts = new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public List<PostIt> getPostIts() { return postIts; }
    public void setPostIts(List<PostIt> postIts) { this.postIts = postIts; }

    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
}
