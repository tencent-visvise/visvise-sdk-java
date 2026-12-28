package com.visvise.sdk.options;

import com.visvise.sdk.models.ImageCutoutBoxGroup;
import com.visvise.sdk.models.ImageCutoutPolygonGroup;

import java.util.List;

/**
 * ImageCutoutOptions 定义抠图（image_cutout）的区域配置。
 *
 * <p>两套结构彼此独立：一次请求只能使用其中一种（Boxes 与 Polygons 不能同时传入），
 * 仅在 mode=ImageCutoutMode.BOX 时需要指定；参数合法性由服务端校验。</p>
 */
public class ImageCutoutOptions {
    /** 按框抠图配置列表（每个元素对应一张图片） */
    private List<ImageCutoutBoxGroup> boxes;
    /** 按多边形抠图配置列表（每个元素对应一张图片） */
    private List<ImageCutoutPolygonGroup> polygons;

    public ImageCutoutOptions() {
    }

    public List<ImageCutoutBoxGroup> getBoxes() {
        return boxes;
    }

    public ImageCutoutOptions setBoxes(List<ImageCutoutBoxGroup> boxes) {
        this.boxes = boxes;
        return this;
    }

    public List<ImageCutoutPolygonGroup> getPolygons() {
        return polygons;
    }

    public ImageCutoutOptions setPolygons(List<ImageCutoutPolygonGroup> polygons) {
        this.polygons = polygons;
        return this;
    }

    public static ImageCutoutOptions create() {
        return new ImageCutoutOptions();
    }
}
