package com.visvise.sdk.options;

import com.visvise.sdk.enums.ModelFormat;

/**
 * GenUVOptions defines optional parameters for GenUV
 */
public class GenUVOptions {
    /** optional, task name (auto-generated if empty) */
    private String name = "gen_uv";
    /** optional, algorithm model name */
    private String algorithmModel;
    /** optional, enable auto-smoothing */
    private Boolean enableAutoSmoothing;

   /** optional, output format */
    private ModelFormat modelFormat;
    /** optional, lightmap 分辨率（默认 1024） */
    private Integer lightmapResolution;
    /** optional, uv island 间距（默认 16） */
    private Integer uvIslandPadding;
    /** optional, 是否将所有 uv island 打包到同一 uv 空间 */
    private Boolean packIntoSameUvSpace;
    /** optional, 是否允许 uv 重叠 */
    private Boolean uvOverlap;


    public GenUVOptions() {
    }

    public String getName() {
        return name;
    }

    public GenUVOptions setName(String name) {
        this.name = name;
        return this;
    }

    public String getAlgorithmModel() {
        return algorithmModel;
    }

    public GenUVOptions setAlgorithmModel(String algorithmModel) {
        this.algorithmModel = algorithmModel;
        return this;
    }

    public Boolean getEnableAutoSmoothing() {
        return enableAutoSmoothing;
    }

    public GenUVOptions setEnableAutoSmoothing(Boolean enableAutoSmoothing) {
        this.enableAutoSmoothing = enableAutoSmoothing;
        return this;
    }

    public ModelFormat getOutputModelFormat() {
        return modelFormat;
    }

    public GenUVOptions setOutputModelFormat(ModelFormat modelFormat) {
        this.modelFormat = modelFormat;
        return this;
    }

    public Integer getLightmapResolution() {
        return lightmapResolution;
    }

    public GenUVOptions setLightmapResolution(Integer lightmapResolution) {
        this.lightmapResolution = lightmapResolution;
        return this;
    }

    public Integer getUvIslandPadding() {
        return uvIslandPadding;
    }

    public GenUVOptions setUvIslandPadding(Integer uvIslandPadding) {
        this.uvIslandPadding = uvIslandPadding;
        return this;
    }

    public Boolean getPackIntoSameUvSpace() {
        return packIntoSameUvSpace;
    }

    public GenUVOptions setPackIntoSameUvSpace(Boolean packIntoSameUvSpace) {
        this.packIntoSameUvSpace = packIntoSameUvSpace;
        return this;
    }

    public Boolean getUvOverlap() {
        return uvOverlap;
    }

    public GenUVOptions setUvOverlap(Boolean uvOverlap) {
        this.uvOverlap = uvOverlap;
        return this;
    }


    public static GenUVOptions create() {
        return new GenUVOptions();
    }
}
