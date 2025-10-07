package com.example.model;

import java.time.LocalDateTime;

public class SongMetadata {
    private String title;
    private String movie;
    private String artist;
    private String downloadUrl;
    private String fileSize;
    private String duration;
    private LocalDateTime crawledAt;
    private DownloadStatus status;
    private String localPath;

    public enum DownloadStatus {
        PENDING, IN_PROGRESS, COMPLETED, FAILED
    }

    public SongMetadata() {
        this.crawledAt = LocalDateTime.now();
        this.status = DownloadStatus.PENDING;
    }

    public SongMetadata(String title, String movie, String downloadUrl) {
        this();
        this.title = title;
        this.movie = movie;
        this.downloadUrl = downloadUrl;
    }

    // Getters and Setters
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMovie() {
        return movie;
    }

    public void setMovie(String movie) {
        this.movie = movie;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public String getFileSize() {
        return fileSize;
    }

    public void setFileSize(String fileSize) {
        this.fileSize = fileSize;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public LocalDateTime getCrawledAt() {
        return crawledAt;
    }

    public void setCrawledAt(LocalDateTime crawledAt) {
        this.crawledAt = crawledAt;
    }

    public DownloadStatus getStatus() {
        return status;
    }

    public void setStatus(DownloadStatus status) {
        this.status = status;
    }

    public String getLocalPath() {
        return localPath;
    }

    public void setLocalPath(String localPath) {
        this.localPath = localPath;
    }

    @Override
    public String toString() {
        return "SongMetadata{" +
                "title='" + title + '\'' +
                ", movie='" + movie + '\'' +
                ", artist='" + artist + '\'' +
                ", status=" + status +
                '}';
    }
}