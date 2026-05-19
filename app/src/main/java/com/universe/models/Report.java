package com.universe.models;

import java.io.Serializable;

public class Report implements Serializable {
    private String reportId;
    private String reportedBy; // userId
    private String targetId; // postId, commentId, or userId
    private String targetType; // "post", "comment", "user"
    private String reason;
    private String description;
    private long timestamp;
    private boolean resolved = false;
    private String resolvedBy;

    public Report() {}

    public Report(String reportId, String reportedBy, String targetId, String targetType, String reason, long timestamp) {
        this.reportId = reportId;
        this.reportedBy = reportedBy;
        this.targetId = targetId;
        this.targetType = targetType;
        this.reason = reason;
        this.timestamp = timestamp;
    }

    public String getReportId() { return reportId; }
    public void setReportId(String reportId) { this.reportId = reportId; }

    public String getReportedBy() { return reportedBy; }
    public void setReportedBy(String reportedBy) { this.reportedBy = reportedBy; }

    public String getTargetId() { return targetId; }
    public void setTargetId(String targetId) { this.targetId = targetId; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }

    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
}
