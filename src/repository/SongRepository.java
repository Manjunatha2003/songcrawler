package com.example.songcrawler.repository;

import com.example.songcrawler.model.Song;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SongRepository extends JpaRepository<Song, Long> {
    List<Song> findByTitleContainingIgnoreCase(String keyword);
    List<Song> findBySingerContainingIgnoreCase(String singer);
}
