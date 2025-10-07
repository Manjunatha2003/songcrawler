package com.example.service;

import com.example.model.SongMetadata;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.logging.Logger;

@Service
public class WebCrawlerService {
    
    private static final Logger logger = Logger.getLogger(WebCrawlerService.class.getName());
    private static final int THREAD_POOL_SIZE = 20;
    private final ExecutorService executorService;

    public WebCrawlerService() {
        this.executorService = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
    }

    public List<SongMetadata> crawlSongsFromUrls(List<String> urls) {
        List<Future<List<SongMetadata>>> futures = new ArrayList<>();
        
        for (String url : urls) {
            Future<List<SongMetadata>> future = executorService.submit(() -> crawlSingleUrl(url));
            futures.add(future);
        }

        List<SongMetadata> allSongs = new ArrayList<>();
        for (Future<List<SongMetadata>> future : futures) {
            try {
                allSongs.addAll(future.get(30, TimeUnit.SECONDS));
            } catch (Exception e) {
                logger.severe("Error crawling URL: " + e.getMessage());
            }
        }

        return allSongs;
    }

    private List<SongMetadata> crawlSingleUrl(String url) {
        List<SongMetadata> songs = new ArrayList<>();
        
        try {
            logger.info("Crawling URL: " + url);
            
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(15000)
                    .followRedirects(true)
                    .get();

            logger.info("Page title: " + doc.title());

            // Try multiple selector patterns
            Elements songElements = new Elements();
            
            // Common selector patterns for music websites
            String[] selectors = {
                ".song-item", ".track", ".music-row", ".song", ".track-item",
                "tr.song", "div.song", "li.track", ".download-item",
                "[class*=song]", "[class*=track]", "[class*=music]",
                "a[href*=.mp3]", "a[href*=download]"
            };
            
            for (String selector : selectors) {
                Elements found = doc.select(selector);
                if (!found.isEmpty()) {
                    logger.info("Found " + found.size() + " elements with selector: " + selector);
                    songElements.addAll(found);
                }
            }
            
            // If no specific song elements found, try finding all links
            if (songElements.isEmpty()) {
                logger.warning("No song elements found with standard selectors. Searching all links...");
                songElements = doc.select("a[href]");
                logger.info("Found " + songElements.size() + " total links");
            }
            
            for (Element element : songElements) {
                try {
                    String downloadUrl = extractDownloadUrl(element);
                    
                    // Only process if it looks like a music file
                    if (downloadUrl != null && (
                            downloadUrl.contains(".mp3") || 
                            downloadUrl.contains(".m4a") || 
                            downloadUrl.contains("download") ||
                            downloadUrl.contains("song"))) {
                        
                        String title = extractTitle(element);
                        String movie = extractMovie(element);
                        
                        if (title == null || title.isEmpty()) {
                            title = "Unknown - " + System.currentTimeMillis();
                        }
                        
                        SongMetadata song = new SongMetadata(title, movie, downloadUrl);
                        song.setArtist(extractArtist(element));
                        song.setDuration(extractDuration(element));
                        songs.add(song);
                        
                        logger.info("Found song: " + title + " | URL: " + downloadUrl);
                    }
                } catch (Exception e) {
                    logger.warning("Error extracting song metadata: " + e.getMessage());
                }
            }
            
            logger.info("Total songs extracted from " + url + ": " + songs.size());
            
            // If still no songs found, log the page structure for debugging
            if (songs.isEmpty()) {
                logger.warning("No songs found! Page structure:");
                Elements allElements = doc.select("*[class]");
                for (int i = 0; i < Math.min(20, allElements.size()); i++) {
                    Element el = allElements.get(i);
                    logger.info("  - " + el.tagName() + "." + el.className());
                }
            }
            
        } catch (Exception e) {
            logger.severe("Failed to crawl URL " + url + ": " + e.getMessage());
            e.printStackTrace();
        }
        
        return songs;
    }

    private String extractTitle(Element element) {
        // Try multiple ways to extract title
        String[] titleSelectors = {
            ".song-title", ".title", ".track-name", ".name",
            "h3", "h4", "h5", ".heading", "span.title"
        };
        
        for (String selector : titleSelectors) {
            Element titleElem = element.selectFirst(selector);
            if (titleElem != null && !titleElem.text().trim().isEmpty()) {
                return titleElem.text().trim();
            }
        }
        
        // Try getting text from element itself
        String text = element.text().trim();
        if (!text.isEmpty() && text.length() < 200) {
            return text;
        }
        
        // Try getting from href filename
        String href = element.attr("href");
        if (href.contains("/")) {
            String filename = href.substring(href.lastIndexOf("/") + 1);
            if (filename.contains(".")) {
                return filename.substring(0, filename.lastIndexOf("."));
            }
        }
        
        return null;
    }

    private String extractMovie(Element element) {
        Element movieElem = element.selectFirst(".movie-name, .album, .movie, .album-name");
        return movieElem != null ? movieElem.text().trim() : "Unknown";
    }

    private String extractArtist(Element element) {
        Element artistElem = element.selectFirst(".artist, .singer, .artist-name");
        return artistElem != null ? artistElem.text().trim() : "Unknown";
    }

    private String extractDuration(Element element) {
        Element durationElem = element.selectFirst(".duration, .time, .length");
        return durationElem != null ? durationElem.text().trim() : "Unknown";
    }

    private String extractDownloadUrl(Element element) {
        // Try to get href from the element itself
        String href = element.attr("abs:href");
        if (!href.isEmpty()) {
            return href;
        }
        
        // Try to find link within the element
        Element linkElem = element.selectFirst("a[href]");
        if (linkElem != null) {
            return linkElem.attr("abs:href");
        }
        
        // Try data attributes
        String dataUrl = element.attr("data-url");
        if (!dataUrl.isEmpty()) {
            return dataUrl;
        }
        
        dataUrl = element.attr("data-src");
        if (!dataUrl.isEmpty()) {
            return dataUrl;
        }
        
        return null;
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