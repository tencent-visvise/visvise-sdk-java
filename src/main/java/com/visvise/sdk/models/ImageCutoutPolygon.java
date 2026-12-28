package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * ImageCutoutPolygon 抠图多边形
 */
public class ImageCutoutPolygon {
    /** 外轮廓闭合顶点列表，至少 3 个 */
    @SerializedName("outer")
    private List<ImageCutoutPoint> outer;

    /** 主体内部镂空洞（二维数组）：外层数组表示多个洞，内层数组表示单个洞的顶点列表 */
    @SerializedName("holes")
    private List<List<ImageCutoutPoint>> holes;

    public ImageCutoutPolygon() {
    }

    public ImageCutoutPolygon(List<ImageCutoutPoint> outer) {
        this.outer = outer;
    }

    public List<ImageCutoutPoint> getOuter() {
        return outer;
    }

    public ImageCutoutPolygon setOuter(List<ImageCutoutPoint> outer) {
        this.outer = outer;
        return this;
    }

    public List<List<ImageCutoutPoint>> getHoles() {
        return holes;
    }

    public ImageCutoutPolygon setHoles(List<List<ImageCutoutPoint>> holes) {
        this.holes = holes;
        return this;
    }
}
