package com.example.songcrawler.service;

import com.example.songcrawler.model.Song;
import com.example.songcrawler.util.HtmlParser;
import org.springframework.stereotype.Service;

import java.net.http.*;
import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class CrawlerService {

    private final HttpClient client;
    private final ExecutorService executor;

    public CrawlerService() {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.executor = Executors.newFixedThreadPool(8);
    }

    public List<Song> crawl(List<String> urls) {
        // Avoid lambda inference completely
        List<CompletableFuture<List<Song>>> futures = new ArrayList<>();
        for (String url : urls) {
            CompletableFuture<List<Song>> future =
                    CompletableFuture.supplyAsync(() -> fetchAndParse(url), executor);
            futures.add(future);
        }

        List<Song> results = new ArrayList<>();
        for (CompletableFuture<List<Song>> future : futures) {
            try {
                List<Song> songs = future.get();
                results.addAll(songs);
            } catch (Exception e) {
                System.err.println("Error joining future: " + e.getMessage());
            }
        }
        return results;
    }

    private List<Song> fetchAndParse(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(url))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();

            HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 400) {
                return HtmlParser.extractSongs(resp.body(), url);
            }
        } catch (Exception e) {
            System.err.println("Error fetching " + url + ": " + e.getMessage());
        }
        return Collections.emptyList();
    }
}
