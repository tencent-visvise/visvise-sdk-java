package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

/**
 * MotionConstraintHeading represents a heading control point of a segment.
 * frame and duration cannot both be empty; frame takes precedence when both are set.
 */
public class MotionConstraintHeading {
    /** 帧号，须小于该段的 num_frames */
    @SerializedName("frame")
    private Integer frame;

    /** 时长(s)，须小于该段的 duration */
    @SerializedName("duration")
    private Double duration;

    /** 朝向角(度)，0 指向 Z+，转向 X+ 为正，可为负，-180 与 180 等价 */
    @SerializedName("yaw")
    private Double yaw;

    public MotionConstraintHeading() {
    }

    public Integer getFrame() {
        return frame;
    }

    public MotionConstraintHeading setFrame(Integer frame) {
        this.frame = frame;
        return this;
    }

    public Double getDuration() {
        return duration;
    }

    public MotionConstraintHeading setDuration(Double duration) {
        this.duration = duration;
        return this;
    }

    public Double getYaw() {
        return yaw;
    }

    public MotionConstraintHeading setYaw(Double yaw) {
        this.yaw = yaw;
        return this;
    }
}
