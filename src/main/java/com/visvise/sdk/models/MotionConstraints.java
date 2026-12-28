package com.visvise.sdk.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MotionConstraints represents the motion constraints of a single segment
 * (displacement / heading / pose control points), used by text-to-motion 1.5.
 */
public class MotionConstraints {
    /** 该段位移控制点 */
    private List<MotionConstraintPoint> points;
    /** 该段朝向控制点 */
    private List<MotionConstraintHeading> headings;
    /** 该段 pose 约束点 */
    private List<MotionConstraintPose> poses;

    public MotionConstraints() {
    }

    public List<MotionConstraintPoint> getPoints() {
        return points;
    }

    public MotionConstraints setPoints(List<MotionConstraintPoint> points) {
        this.points = points;
        return this;
    }

    public List<MotionConstraintHeading> getHeadings() {
        return headings;
    }

    public MotionConstraints setHeadings(List<MotionConstraintHeading> headings) {
        this.headings = headings;
        return this;
    }

    public List<MotionConstraintPose> getPoses() {
        return poses;
    }

    public MotionConstraints setPoses(List<MotionConstraintPose> poses) {
        this.poses = poses;
        return this;
    }

    /**
     * Converts MotionConstraints to Map for JSON serialization, omitting empty control point lists.
     */
    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        if (points != null && !points.isEmpty()) {
            m.put("points", points);
        }
        if (headings != null && !headings.isEmpty()) {
            m.put("headings", headings);
        }
        if (poses != null && !poses.isEmpty()) {
            m.put("poses", poses);
        }
        return m;
    }

    /**
     * Convenience builder appending a displacement control point.
     */
    public MotionConstraints addPoint(MotionConstraintPoint point) {
        if (points == null) {
            points = new ArrayList<>();
        }
        points.add(point);
        return this;
    }

    /**
     * Convenience builder appending a heading control point.
     */
    public MotionConstraints addHeading(MotionConstraintHeading heading) {
        if (headings == null) {
            headings = new ArrayList<>();
        }
        headings.add(heading);
        return this;
    }

    /**
     * Convenience builder appending a pose control point.
     */
    public MotionConstraints addPose(MotionConstraintPose pose) {
        if (poses == null) {
            poses = new ArrayList<>();
        }
        poses.add(pose);
        return this;
    }
}
