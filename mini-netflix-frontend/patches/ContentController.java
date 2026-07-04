package com.netflix.contentservice.controller;


import com.netflix.contentservice.dto.MovieRequest;
import com.netflix.contentservice.dto.MovieResponse;
import com.netflix.contentservice.model.Genre;
import com.netflix.contentservice.service.ContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/v1/movies")
@Slf4j
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // PATCH: allow the React frontend (different origin/port, e.g. localhost:5500) to call this service
public class ContentController {
    private final ContentService contentService;

    // add new movie to catalog
    @PostMapping
    public ResponseEntity<MovieResponse> addMovie(
            @Valid @RequestBody MovieRequest movieRequest
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(contentService.addMovie(movieRequest));
    }

    //Get all movies
    @GetMapping
    public ResponseEntity<List<MovieResponse>> getAllMovie(){
        return ResponseEntity.ok(contentService.getAllMovies());
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<MovieResponse>> getMoviesByGenre(
            @PathVariable Genre genre
            ){
        return ResponseEntity.ok(contentService.getAllMoviesByGenre(genre));
    }
    @GetMapping("/{movieId}")
    public ResponseEntity<MovieResponse> getMoviesId(
            @PathVariable String movieId
    ){
        return ResponseEntity.ok(contentService.getMovieById(movieId));
    }

    @GetMapping("/search")
     public ResponseEntity<List<MovieResponse>> searchMovies(
             @RequestParam String title
     )
     {
         return ResponseEntity.ok(contentService.searchMovies(title));
     }




}
