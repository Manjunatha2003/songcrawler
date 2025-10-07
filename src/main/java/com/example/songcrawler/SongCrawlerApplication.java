package com.example.songcrawler;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "com.example")
public class SongcrawlerApplication {

    public static void main(String[] args) {
        SpringApplication.run(SongcrawlerApplication.class, args);
        System.out.println("===========================================");
        System.out.println("Sandalwood Song Crawler Application Started");
        System.out.println("Server running at: http://localhost:8080");
        System.out.println("===========================================");
    }
}