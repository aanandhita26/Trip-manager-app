package com.tripmanager.model;

public class Image {
    private Long id;
    private String fileName;
    private String filePath;
    private String description;
    private String uploadDate;
    private Long fileSize;

    public Image() {}

    public Image(Long id, String fileName, String filePath, String description, String uploadDate, Long fileSize) {
        this.id = id;
        this.fileName = fileName;
        this.filePath = filePath;
        this.description = description;
        this.uploadDate = uploadDate;
        this.fileSize = fileSize;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUploadDate() { return uploadDate; }
    public void setUploadDate(String uploadDate) { this.uploadDate = uploadDate; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
}