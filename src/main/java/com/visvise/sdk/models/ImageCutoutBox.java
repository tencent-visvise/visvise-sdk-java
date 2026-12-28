package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * ImageCutoutBox 抠图矩形框
 */
public class ImageCutoutBox {
    /** 框类型：keep 保留 / remove 去除 */
    @SerializedName("type")
    private String type;

    /** 框名称，如 main product */
    @SerializedName("name")
    private String name;

    /** 框分类，如 subject */
    @SerializedName("category")
    private String category;

    /** 框坐标 [x1, y1, x2, y2]（左上角与右下角） */
    @SerializedName("box")
    private List<Integer> box;

    public ImageCutoutBox() {
    }

    public ImageCutoutBox(String type, List<Integer> box) {
        this.type = type;
        this.box = box;
    }

    public String getType() {
        return type;
    }

    public ImageCutoutBox setType(String type) {
        this.type = type;
        return this;
    }

    public String getName() {
        return name;
    }

    public ImageCutoutBox setName(String name) {
        this.name = name;
        return this;
    }

    public String getCategory() {
        return category;
    }

    public ImageCutoutBox setCategory(String category) {
        this.category = category;
        return this;
    }

    public List<Integer> getBox() {
        return box;
    }

    public ImageCutoutBox setBox(List<Integer> box) {
        this.box = box;
        return this;
    }
}
