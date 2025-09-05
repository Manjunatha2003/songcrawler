package com.example.songcrawler.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SongController {

    // Serve the home page (index.html)
    @GetMapping("/")
    public String index() {
        return "index"; // looks inside src/main/resources/templates/index.html
    }
}
