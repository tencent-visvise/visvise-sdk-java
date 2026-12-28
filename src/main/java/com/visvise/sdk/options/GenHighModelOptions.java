package com.visvise.sdk.options;

import com.visvise.sdk.enums.FaceType;
import com.visvise.sdk.enums.ModelFormat;

/**
 * GenHighModelOptions defines optional parameters for GenHighModel
 */
public class GenHighModelOptions {
    /** optional, task name (auto-generated if empty) */
    private String name = "gen_high_model";
    /** optional, algorithm model name; auto-selected if empty */
    private String algorithmModel;
    /** optional, output format (default fbx) */
    private ModelFormat modelFormat = ModelFormat.FBX;
    /** optional, face type (default triangle) */
    private FaceType faceType = FaceType.TRIANGLE;
    /** optional, target face count (1000-1500000) */
    private Integer faceNum;
    /** optional, enable PBR material (default false) */
    private Boolean enablePbr = false;
    /** optional, whether to force target face count; if false, adjusts by geometry error (default false) */
    private Boolean strictMode = false;
    /** optional, 2D segmentation asset ID to generate high model from */
    private String segmentModelId;
    /** optional, single component label of the 2D segmentation asset (used with segment_model_id) */
    private Integer componentLabel;
    /** optional, 图生高模- vv模型：输入 pkg */
    private String inputPkg;
    /** optional, 图生高模- vv模型：随机种子 */
    private Integer seed;
    /** optional, 图生高模- vv模型：是否输出详细日志 */
    private Boolean verbose;
    /** optional, 图生高模- vv模型：输入模型 */
    private String inputModel;
    /** optional, 图生高模- vv模型：输出分辨率 */
    private String resolution;
    /** optional, 图生高模- vv模型：预处理方式 */
    private String preparation;
    /** optional, 图生高模- vv模型：后处理模式 */
    private String postprocessMode;
    /** optional, 图生高模- vv模型：雕刻方式 */
    private String sculptMethod;

    /** optional, back view to improve quality */
    private Object backView;
    /** optional, left view */
    private Object leftView;
    /** optional, right view */
    private Object rightView;

    public GenHighModelOptions() {
    }

    public String getName() {
        return name;
    }

    public GenHighModelOptions setName(String name) {
        this.name = name;
        return this;
    }

    public String getAlgorithmModel() {
        return algorithmModel;
    }

    public GenHighModelOptions setAlgorithmModel(String algorithmModel) {
        this.algorithmModel = algorithmModel;
        return this;
    }

    public ModelFormat getOutputModelFormat() {
        return modelFormat;
    }

    public GenHighModelOptions setOutputModelFormat(ModelFormat modelFormat) {
        this.modelFormat = modelFormat;
        return this;
    }

    public FaceType getFaceType() {
        return faceType;
    }

    public GenHighModelOptions setFaceType(FaceType faceType) {
        this.faceType = faceType;
        return this;
    }

    public Integer getFaceNum() {
        return faceNum;
    }

    public GenHighModelOptions setFaceNum(Integer faceNum) {
        this.faceNum = faceNum;
        return this;
    }

    public Boolean getEnablePbr() {
        return enablePbr;
    }

    public GenHighModelOptions setEnablePbr(Boolean enablePbr) {
        this.enablePbr = enablePbr;
        return this;
    }

    public Boolean getStrictMode() {
        return strictMode;
    }

    public GenHighModelOptions setStrictMode(Boolean strictMode) {
        this.strictMode = strictMode;
        return this;
    }

    public String getSegmentModelId() {
        return segmentModelId;
    }

    public GenHighModelOptions setSegmentModelId(String segmentModelId) {
        this.segmentModelId = segmentModelId;
        return this;
    }

    public Integer getComponentLabel() {
        return componentLabel;
    }

    public GenHighModelOptions setComponentLabel(Integer componentLabel) {
        this.componentLabel = componentLabel;
        return this;
    }

    public String getInputPkg() {
        return inputPkg;
    }

    public GenHighModelOptions setInputPkg(String inputPkg) {
        this.inputPkg = inputPkg;
        return this;
    }

    public Integer getSeed() {
        return seed;
    }

    public GenHighModelOptions setSeed(Integer seed) {
        this.seed = seed;
        return this;
    }

    public Boolean getVerbose() {
        return verbose;
    }

    public GenHighModelOptions setVerbose(Boolean verbose) {
        this.verbose = verbose;
        return this;
    }

    public String getInputModel() {
        return inputModel;
    }

    public GenHighModelOptions setInputModel(String inputModel) {
        this.inputModel = inputModel;
        return this;
    }

    public String getResolution() {
        return resolution;
    }

    public GenHighModelOptions setResolution(String resolution) {
        this.resolution = resolution;
        return this;
    }

    public String getPreparation() {
        return preparation;
    }

    public GenHighModelOptions setPreparation(String preparation) {
        this.preparation = preparation;
        return this;
    }

    public String getPostprocessMode() {
        return postprocessMode;
    }

    public GenHighModelOptions setPostprocessMode(String postprocessMode) {
        this.postprocessMode = postprocessMode;
        return this;
    }

    public String getSculptMethod() {
        return sculptMethod;
    }

    public GenHighModelOptions setSculptMethod(String sculptMethod) {
        this.sculptMethod = sculptMethod;
        return this;
    }


    public Object getBackView() {
        return backView;
    }

    public GenHighModelOptions setBackView(Object backView) {
        this.backView = backView;
        return this;
    }

    public Object getLeftView() {
        return leftView;
    }

    public GenHighModelOptions setLeftView(Object leftView) {
        this.leftView = leftView;
        return this;
    }

    public Object getRightView() {
        return rightView;
    }

    public GenHighModelOptions setRightView(Object rightView) {
        this.rightView = rightView;
        return this;
    }

    public static GenHighModelOptions create() {
        return new GenHighModelOptions();
    }
}
