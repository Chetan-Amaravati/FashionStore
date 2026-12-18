package com.fashionstore.model;

public class Color {

    private int colorId;
    private String colorName;

    // Default Constructor
    public Color() {
    }

    // Parameterized Constructor
    public Color(int colorId, String colorName) {
        this.colorId = colorId;
        this.colorName = colorName;
    }

    // Getters and Setters

    public int getColorId() {
        return colorId;
    }

    public void setColorId(int colorId) {
        this.colorId = colorId;
    }

    public String getColorName() {
        return colorName;
    }

    public void setColorName(String colorName) {
        this.colorName = colorName;
    }
}