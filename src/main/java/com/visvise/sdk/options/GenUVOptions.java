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

    public static GenUVOptions create() {
        return new GenUVOptions();
    }
}
