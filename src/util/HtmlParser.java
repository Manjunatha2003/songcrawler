package com.example.songcrawler.util;

import com.example.songcrawler.model.Song;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;

public class HtmlParser {

    public static List<Song> extractSongs(String html, String sourceUrl) {
        List<Song> songs = new ArrayList<>();
        Document doc = Jsoup.parse(html, sourceUrl);

        for (Element link : doc.select("a[href$=.mp3]")) {
            String songUrl = link.absUrl("href");
            String title = link.text().isEmpty() ? extractFileName(songUrl) : link.text();
            songs.add(new Song(title, songUrl));
        }

        return songs;
    }

    private static String extractFileName(String url) {
        int lastSlash = url.lastIndexOf('/');
        return lastSlash >= 0 ? url.substring(lastSlash + 1) : url;
    }
}
