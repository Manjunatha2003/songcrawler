package com.example.service;

import com.example.model.SongMetadata;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

@Service
public class DownloadService {
    
    private static final Logger logger = Logger.getLogger(DownloadService.class.getName());
    private static final int THREAD_POOL_SIZE = 50;
    private static final String DOWNLOAD_DIR = "downloads/songs/";
    private final ExecutorService executorService;
    private final HttpClient httpClient;
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger failureCount = new AtomicInteger(0);

    public DownloadService() {
        this.executorService = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
        
        createDownloadDirectory();
    }

    private void createDownloadDirectory() {
        try {
            Files.createDirectories(Paths.get(DOWNLOAD_DIR));
        } catch (IOException e) {
            logger.severe("Failed to create download directory: " + e.getMessage());
        }
    }

    public void downloadSongsMultithreaded(List<SongMetadata> songs) {
        successCount.set(0);
        failureCount.set(0);
        
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        
        for (SongMetadata song : songs) {
            CompletableFuture<Void> future = CompletableFuture.runAsync(
                    () -> downloadSong(song), executorService);
            futures.add(future);
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        
        logger.info(String.format("Download Complete - Success: %d, Failed: %d, Success Rate: %.2f%%",
                successCount.get(), failureCount.get(), 
                (successCount.get() * 100.0) / songs.size()));
    }

    private void downloadSong(SongMetadata song) {
        song.setStatus(SongMetadata.DownloadStatus.IN_PROGRESS);
        
        try {
            String fileName = sanitizeFileName(song.getTitle()) + ".mp3";
            Path filePath = Paths.get(DOWNLOAD_DIR, fileName);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(song.getDownloadUrl()))
                    .timeout(Duration.ofMinutes(5))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<InputStream> response = httpClient.send(request, 
                    HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() == 200) {
                try (InputStream in = response.body();
                     OutputStream out = Files.newOutputStream(filePath, 
                             StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                    
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    long totalBytes = 0;
                    
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        totalBytes += bytesRead;
                    }
                    
                    song.setStatus(SongMetadata.DownloadStatus.COMPLETED);
                    song.setLocalPath(filePath.toString());
                    song.setFileSize(formatFileSize(totalBytes));
                    successCount.incrementAndGet();
                    
                    logger.info("Downloaded: " + song.getTitle() + " (" + song.getFileSize() + ")");
                }
            } else {
                throw new IOException("HTTP Error: " + response.statusCode());
            }
            
        } catch (Exception e) {
            song.setStatus(SongMetadata.DownloadStatus.FAILED);
            failureCount.incrementAndGet();
            logger.warning("Failed to download " + song.getTitle() + ": " + e.getMessage());
        }
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null) return "unknown";
        return fileName.replaceAll("[^a-zA-Z0-9.-]", "_").substring(0, 
                Math.min(fileName.length(), 100));
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.2f %sB", bytes / Math.pow(1024, exp), pre);
    }

    public int getSuccessCount() {
        return successCount.get();
    }

    public int getFailureCount() {
        return failureCount.get();
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }
    }
}