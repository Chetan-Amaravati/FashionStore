package com.fashionstore.model;

public class Color {

    private int colorId;
    private String colorName;
    private String hexCode = "#1C1C1C";

    public Color() {
    }

    public Color(int colorId, String colorName) {
        this.colorId = colorId;
        this.colorName = colorName;
    }

    public Color(int colorId, String colorName, String hexCode) {
        this.colorId = colorId;
        this.colorName = colorName;
        this.hexCode = hexCode;
    }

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

    public String getHexCode() {
        return hexCode;
    }

    public void setHexCode(String hexCode) {
        this.hexCode = hexCode;
    }
}
