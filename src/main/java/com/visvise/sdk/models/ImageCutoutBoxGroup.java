package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * ImageCutoutBoxGroup 单张图片的矩形框抠图配置
 */
public class ImageCutoutBoxGroup {
    /** 对应 image_list 的图片下标，从 0 开始 */
    @SerializedName("index")
    private Integer index;

    /** 坐标类型，如 pixel */
    @SerializedName("coord_type")
    private String coordType;

    /** 材质类型，如 opaque */
    @SerializedName("material_type")
    private String materialType;

    /** 该图片的抠图框列表 */
    @SerializedName("boxes")
    private List<ImageCutoutBox> boxes;

    public ImageCutoutBoxGroup() {
    }

    public ImageCutoutBoxGroup(Integer index, List<ImageCutoutBox> boxes) {
        this.index = index;
        this.boxes = boxes;
    }

    public Integer getIndex() {
        return index;
    }

    public ImageCutoutBoxGroup setIndex(Integer index) {
        this.index = index;
        return this;
    }

    public String getCoordType() {
        return coordType;
    }

    public ImageCutoutBoxGroup setCoordType(String coordType) {
        this.coordType = coordType;
        return this;
    }

    public String getMaterialType() {
        return materialType;
    }

    public ImageCutoutBoxGroup setMaterialType(String materialType) {
        this.materialType = materialType;
        return this;
    }

    public List<ImageCutoutBox> getBoxes() {
        return boxes;
    }

    public ImageCutoutBoxGroup setBoxes(List<ImageCutoutBox> boxes) {
        this.boxes = boxes;
        return this;
    }
}
