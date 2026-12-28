package com.visvise.sdk.models;

import com.google.gson.annotations.SerializedName;

/**
 * MotionConstraintPose represents a pose control point of a segment.
 * The pose comes from the frame at pose_idx of the pose_model_url file.
 */
public class MotionConstraintPose {
    /** 帧号，须小于该段的 num_frames */
    @SerializedName("frame")
    private Integer frame;

    /** 时长(s)，须小于该段的 duration */
    @SerializedName("duration")
    private Double duration;

    /** 使用的 pose 来自 pose_model_url 文件中的第 pose_idx 帧 */
    @SerializedName("pose_idx")
    private Integer poseIdx;

    public MotionConstraintPose() {
    }

    public Integer getFrame() {
        return frame;
    }

    public MotionConstraintPose setFrame(Integer frame) {
        this.frame = frame;
        return this;
    }

    public Double getDuration() {
        return duration;
    }

    public MotionConstraintPose setDuration(Double duration) {
        this.duration = duration;
        return this;
    }

    public Integer getPoseIdx() {
        return poseIdx;
    }

    public MotionConstraintPose setPoseIdx(Integer poseIdx) {
        this.poseIdx = poseIdx;
        return this;
    }
}
