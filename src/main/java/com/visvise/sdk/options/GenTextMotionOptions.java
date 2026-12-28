package com.visvise.sdk.options;

import com.visvise.sdk.enums.ModelFormat;
import com.visvise.sdk.models.MotionSegment;

import java.util.List;

/**
 * GenTextMotionOptions defines optional parameters for GenTextMotion
 */
public class GenTextMotionOptions {
    /** optional, task name (auto-generated if empty) */
    private String name = "gen_text_motion";
    /** optional, algorithm model name */
    private String algorithmModel;
    /** optional, output format (default fbx) */
    private ModelFormat modelFormat = ModelFormat.FBX;
    /** optional, multi-segment timeline (takes priority over prompt) */
    private List<MotionSegment> segments;
    /** optional, single-segment prompt (ignored when segments is non-empty) */
    private String prompt;
    /** optional, enable rewrite option (default true) */
    private Boolean enableRewrite;
    /** optional, animation duration in seconds (single-segment prompt mode only) */
    private Integer duration;
    /** optional, enable loop playback */
    private Boolean enableLoop;
    /** optional, loop frames (1~20) */
    private Integer loopFrames;
    /** optional, 文生动画：位置控制点是否开启硬约束 */
    private Boolean rootPositionHardConstraint;
    /** optional, 文生动画：朝向控制点是否开启硬约束 */
    private Boolean rootHeadingHardConstraint;
    /** optional, 文生动画：姿态控制点是否开启硬约束 */
    private Boolean keyframeHardConstraint;
    /**
     * optional, 文生动画：pose 控制轨道中所有帧的 pose 按顺序排列在时间轴上的 fbx 文件，
     * 支持本地路径 / byte[] / File / InputStream / VISVISE 平台 COS URL，本地文件自动上传
     */
    private Object poseModelUrl;


    public GenTextMotionOptions() {
    }

    public String getName() {
        return name;
    }

    public GenTextMotionOptions setName(String name) {
        this.name = name;
        return this;
    }

    public String getAlgorithmModel() {
        return algorithmModel;
    }

    public GenTextMotionOptions setAlgorithmModel(String algorithmModel) {
        this.algorithmModel = algorithmModel;
        return this;
    }

    public ModelFormat getOutputModelFormat() {
        return modelFormat;
    }

    public GenTextMotionOptions setOutputModelFormat(ModelFormat modelFormat) {
        this.modelFormat = modelFormat;
        return this;
    }

    public List<MotionSegment> getSegments() {
        return segments;
    }

    public GenTextMotionOptions setSegments(List<MotionSegment> segments) {
        this.segments = segments;
        return this;
    }

    public String getPrompt() {
        return prompt;
    }

    public GenTextMotionOptions setPrompt(String prompt) {
        this.prompt = prompt;
        return this;
    }

    public Boolean getEnableRewrite() {
        return enableRewrite;
    }

    public GenTextMotionOptions setEnableRewrite(Boolean enableRewrite) {
        this.enableRewrite = enableRewrite;
        return this;
    }

    public Integer getDuration() {
        return duration;
    }

    public GenTextMotionOptions setDuration(Integer duration) {
        this.duration = duration;
        return this;
    }

    public Boolean getEnableLoop() {
        return enableLoop;
    }

    public GenTextMotionOptions setEnableLoop(Boolean enableLoop) {
        this.enableLoop = enableLoop;
        return this;
    }

    public Integer getLoopFrames() {
        return loopFrames;
    }

    public GenTextMotionOptions setLoopFrames(Integer loopFrames) {
        this.loopFrames = loopFrames;
        return this;
    }

    public Boolean getRootPositionHardConstraint() {
        return rootPositionHardConstraint;
    }

    public GenTextMotionOptions setRootPositionHardConstraint(Boolean rootPositionHardConstraint) {
        this.rootPositionHardConstraint = rootPositionHardConstraint;
        return this;
    }

    public Boolean getRootHeadingHardConstraint() {
        return rootHeadingHardConstraint;
    }

    public GenTextMotionOptions setRootHeadingHardConstraint(Boolean rootHeadingHardConstraint) {
        this.rootHeadingHardConstraint = rootHeadingHardConstraint;
        return this;
    }

    public Boolean getKeyframeHardConstraint() {
        return keyframeHardConstraint;
    }

    public GenTextMotionOptions setKeyframeHardConstraint(Boolean keyframeHardConstraint) {
        this.keyframeHardConstraint = keyframeHardConstraint;
        return this;
    }

    public Object getPoseModelUrl() {
        return poseModelUrl;
    }

    public GenTextMotionOptions setPoseModelUrl(Object poseModelUrl) {
        this.poseModelUrl = poseModelUrl;
        return this;
    }


    public static GenTextMotionOptions create() {
        return new GenTextMotionOptions();
    }
}
