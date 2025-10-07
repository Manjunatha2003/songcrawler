package com.example.controller;

import com.example.model.SongMetadata;
import com.example.service.DownloadService;
import com.example.service.WebCrawlerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/songs")
@CrossOrigin(origins = "*")
public class SongController {

    @Autowired
    private WebCrawlerService crawlerService;

    @Autowired
    private DownloadService downloadService;

    private List<SongMetadata> cachedSongs;

    @PostMapping("/crawl")
    public ResponseEntity<Map<String, Object>> crawlSongs(@RequestBody Map<String, List<String>> request) {
        List<String> urls = request.get("urls");
        
        if (urls == null || urls.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "URLs list is required and cannot be empty"));
        }

        long startTime = System.currentTimeMillis();
        cachedSongs = crawlerService.crawlSongsFromUrls(urls);
        long endTime = System.currentTimeMillis();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Crawling completed successfully");
        response.put("songsFound", cachedSongs.size());
        response.put("timeTaken", (endTime - startTime) + " ms");
        response.put("songs", cachedSongs);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/download")
    public ResponseEntity<Map<String, Object>> downloadSongs() {
        if (cachedSongs == null || cachedSongs.isEmpty()) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "No songs to download. Please crawl first.");
            errorResponse.put("message", "No songs available");
            errorResponse.put("totalSongs", 0);
            errorResponse.put("successfulDownloads", 0);
            errorResponse.put("failedDownloads", 0);
            return ResponseEntity.badRequest().body(errorResponse);
        }

        long startTime = System.currentTimeMillis();
        downloadService.downloadSongsMultithreaded(cachedSongs);
        long endTime = System.currentTimeMillis();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Download completed");
        response.put("totalSongs", cachedSongs.size());
        response.put("successfulDownloads", downloadService.getSuccessCount());
        response.put("failedDownloads", downloadService.getFailureCount());
        response.put("successRate", String.format("%.2f%%", 
                (downloadService.getSuccessCount() * 100.0) / cachedSongs.size()));
        response.put("timeTaken", (endTime - startTime) + " ms");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/crawl-and-download")
    public ResponseEntity<Map<String, Object>> crawlAndDownload(@RequestBody Map<String, List<String>> request) {
        List<String> urls = request.get("urls");
        
        if (urls == null || urls.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "URLs list is required and cannot be empty"));
        }

        long totalStartTime = System.currentTimeMillis();
        
        // Crawl
        long crawlStart = System.currentTimeMillis();
        cachedSongs = crawlerService.crawlSongsFromUrls(urls);
        long crawlEnd = System.currentTimeMillis();

        // Download
        long downloadStart = System.currentTimeMillis();
        downloadService.downloadSongsMultithreaded(cachedSongs);
        long downloadEnd = System.currentTimeMillis();

        long totalEndTime = System.currentTimeMillis();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Crawl and Download completed");
        response.put("songsFound", cachedSongs.size());
        response.put("successfulDownloads", downloadService.getSuccessCount());
        response.put("failedDownloads", downloadService.getFailureCount());
        response.put("successRate", String.format("%.2f%%", 
                (downloadService.getSuccessCount() * 100.0) / cachedSongs.size()));
        response.put("crawlTime", (crawlEnd - crawlStart) + " ms");
        response.put("downloadTime", (downloadEnd - downloadStart) + " ms");
        response.put("totalTime", (totalEndTime - totalStartTime) + " ms");

        return ResponseEntity.ok(response);
    }

    @GetMapping("/list")
    public ResponseEntity<List<SongMetadata>> listSongs() {
        if (cachedSongs == null || cachedSongs.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(cachedSongs);
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        
        if (cachedSongs != null) {
            long completed = cachedSongs.stream()
                    .filter(s -> s.getStatus() == SongMetadata.DownloadStatus.COMPLETED)
                    .count();
            long failed = cachedSongs.stream()
                    .filter(s -> s.getStatus() == SongMetadata.DownloadStatus.FAILED)
                    .count();
            long pending = cachedSongs.stream()
                    .filter(s -> s.getStatus() == SongMetadata.DownloadStatus.PENDING)
                    .count();

            stats.put("totalSongs", cachedSongs.size());
            stats.put("completed", completed);
            stats.put("failed", failed);
            stats.put("pending", pending);
        } else {
            stats.put("totalSongs", 0);
            stats.put("completed", 0);
            stats.put("failed", 0);
            stats.put("pending", 0);
        }

        return ResponseEntity.ok(stats);
    }
}