package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

/**
 * ImageCutoutPoint 抠图顶点坐标（原图像素坐标，原点在图片左上角，支持整数或小数）
 */
public class ImageCutoutPoint {
    @SerializedName("x")
    private Double x;

    @SerializedName("y")
    private Double y;

    public ImageCutoutPoint() {
    }

    public ImageCutoutPoint(Double x, Double y) {
        this.x = x;
        this.y = y;
    }

    public Double getX() {
        return x;
    }

    public ImageCutoutPoint setX(Double x) {
        this.x = x;
        return this;
    }

    public Double getY() {
        return y;
    }

    public ImageCutoutPoint setY(Double y) {
        this.y = y;
        return this;
    }
}
