package com.example.songcrawler.service;

import com.example.songcrawler.model.Song;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SongService {
    private final CrawlerService crawlerService;

    public SongService(CrawlerService crawlerService) {
        this.crawlerService = crawlerService;
    }

    public List<Song> downloadSongs(List<String> urls) {
        return crawlerService.crawl(urls);
    }
}
