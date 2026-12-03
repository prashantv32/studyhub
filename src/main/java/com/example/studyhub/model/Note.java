package com.example.studyhub.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Note {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @Column(length = 1000)
    private String description;
    @ManyToOne(optional = false)
    private Subject subject;
    private int semester;
    private String tags = "";
    private String fileName;
    private String storedName;
    private String contentType;
    private long fileSize;
    @ManyToOne(optional = false)
    private User uploader;
    private LocalDateTime createdAt = LocalDateTime.now();
    private int downloads = 0;
    private int ratingSum = 0;
    private int ratingCount = 0;
    private double avgRating = 0;
    private boolean removed = false;

    public boolean isPdf() { return "application/pdf".equals(contentType); }
    public boolean isImage() { return contentType != null && contentType.startsWith("image/"); }
    public boolean isPreviewable() { return isPdf() || isImage(); }

    /** Icon class (Bootstrap Icons) by file type. */
    public String getIcon() {
        if (isPdf()) return "bi-file-earmark-pdf";
        if (isImage()) return "bi-file-earmark-image";
        if (fileName != null && fileName.toLowerCase().matches(".*\\.pptx?$")) return "bi-file-earmark-slides";
        return "bi-file-earmark-word";
    }

    public String getSizeLabel() {
        if (fileSize < 1024 * 1024) return Math.max(1, fileSize / 1024) + " KB";
        return String.format("%.1f MB", fileSize / 1024.0 / 1024.0);
    }

    public String[] getTagList() {
        if (tags == null || tags.isBlank()) return new String[0];
        return tags.split("\\s*,\\s*");
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public User getUploader() { return uploader; }
    public void setUploader(User uploader) { this.uploader = uploader; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public int getDownloads() { return downloads; }
    public void setDownloads(int downloads) { this.downloads = downloads; }
    public int getRatingSum() { return ratingSum; }
    public void setRatingSum(int ratingSum) { this.ratingSum = ratingSum; }
    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }
    public double getAvgRating() { return avgRating; }
    public void setAvgRating(double avgRating) { this.avgRating = avgRating; }
    public boolean isRemoved() { return removed; }
    public void setRemoved(boolean removed) { this.removed = removed; }
}
