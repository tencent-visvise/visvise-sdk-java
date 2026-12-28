package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

/**
 * MotionConstraintPoint represents a displacement control point of a segment.
 * frame and duration cannot both be empty; frame takes precedence when both are set.
 */
public class MotionConstraintPoint {
    /** 帧号，须小于该段的 num_frames */
    @SerializedName("frame")
    private Integer frame;

    /** 时长(s)，须小于该段的 duration */
    @SerializedName("duration")
    private Double duration;

    /** X 位移 */
    @SerializedName("x")
    private Double x;

    /** Z 位移 */
    @SerializedName("z")
    private Double z;

    public MotionConstraintPoint() {
    }

    public Integer getFrame() {
        return frame;
    }

    public MotionConstraintPoint setFrame(Integer frame) {
        this.frame = frame;
        return this;
    }

    public Double getDuration() {
        return duration;
    }

    public MotionConstraintPoint setDuration(Double duration) {
        this.duration = duration;
        return this;
    }

    public Double getX() {
        return x;
    }

    public MotionConstraintPoint setX(Double x) {
        this.x = x;
        return this;
    }

    public Double getZ() {
        return z;
    }

    public MotionConstraintPoint setZ(Double z) {
        this.z = z;
        return this;
    }
}
