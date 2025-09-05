package com.example.songcrawler.controller;

import com.example.songcrawler.model.Song;
import com.example.songcrawler.service.CrawlerService;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/songs")
public class SongRestController {

    private final CrawlerService crawlerService;

    public SongRestController(CrawlerService crawlerService) {
        this.crawlerService = crawlerService;
    }

    // Example: GET http://localhost:8080/api/songs/crawl?url=https://example.com/song.mp3
    @GetMapping("/crawl")
    public List<Song> crawlSongs(@RequestParam String url) {
        if (url == null || url.isEmpty()) {
            return Collections.emptyList();
        }
        return crawlerService.crawl(Collections.singletonList(url));
    }
}
