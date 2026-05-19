package com.universe.models;

public class PyqModel {
    private String id;
    private String subject;
    private String branch;
    private String semester;
    private String year;
    private String description;
    private String fileURL;
    private String uploadedBy;
    private long timestamp;

    public PyqModel() {
        // Required for Firebase
    }

    public PyqModel(String id, String subject, String branch, String semester, String year, String description, String fileURL, String uploadedBy, long timestamp) {
        this.id = id;
        this.subject = subject;
        this.branch = branch;
        this.semester = semester;
        this.year = year;
        this.description = description;
        this.fileURL = fileURL;
        this.uploadedBy = uploadedBy;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
    public String getYear() { return year; }
    public void setYear(String year) { this.year = year; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getFileURL() { return fileURL; }
    public void setFileURL(String fileURL) { this.fileURL = fileURL; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
