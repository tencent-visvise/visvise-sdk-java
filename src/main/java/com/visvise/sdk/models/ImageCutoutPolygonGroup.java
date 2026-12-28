package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * ImageCutoutPolygonGroup 单张图片的多边形抠图配置
 */
public class ImageCutoutPolygonGroup {
    /** 对应 image_list 的图片下标，从 0 开始 */
    @SerializedName("index")
    private Integer index;

    /** 材质类型：opaque 不透明主体（默认）/ transparent 透明半透明发光主体 */
    @SerializedName("material_type")
    private String materialType;

    /** 单图路由模式：complex 模型精细抠图（默认）/ low_poly 多边形栅格化 */
    @SerializedName("mode")
    private String mode;

    /** 主体前景多边形列表，多个多边形取并集；传空数组时输出全透明图 */
    @SerializedName("polygons")
    private List<ImageCutoutPolygon> polygons;

    /** 全局干扰物剔除区域列表（如支架、水印），每个元素为该区域的顶点数组 */
    @SerializedName("exclude")
    private List<List<ImageCutoutPoint>> exclude;

    public ImageCutoutPolygonGroup() {
    }

    public ImageCutoutPolygonGroup(Integer index, List<ImageCutoutPolygon> polygons) {
        this.index = index;
        this.polygons = polygons;
    }

    public Integer getIndex() {
        return index;
    }

    public ImageCutoutPolygonGroup setIndex(Integer index) {
        this.index = index;
        return this;
    }

    public String getMaterialType() {
        return materialType;
    }

    public ImageCutoutPolygonGroup setMaterialType(String materialType) {
        this.materialType = materialType;
        return this;
    }

    public String getMode() {
        return mode;
    }

    public ImageCutoutPolygonGroup setMode(String mode) {
        this.mode = mode;
        return this;
    }

    public List<ImageCutoutPolygon> getPolygons() {
        return polygons;
    }

    public ImageCutoutPolygonGroup setPolygons(List<ImageCutoutPolygon> polygons) {
        this.polygons = polygons;
        return this;
    }

    public List<List<ImageCutoutPoint>> getExclude() {
        return exclude;
    }

    public ImageCutoutPolygonGroup setExclude(List<List<ImageCutoutPoint>> exclude) {
        this.exclude = exclude;
        return this;
    }
}
