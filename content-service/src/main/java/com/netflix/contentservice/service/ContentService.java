package com.netflix.contentservice.service;


import com.netflix.contentservice.dto.MovieRequest;
import com.netflix.contentservice.dto.MovieResponse;
import com.netflix.contentservice.model.Genre;
import com.netflix.contentservice.model.Movie;
import com.netflix.contentservice.model.VideoStatus;
import com.netflix.contentservice.repository.MovieRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContentService {

    private  final MovieRepository movieRepository;

    /**
     * add a new movie to catalog
     * vide is not upladed at this stage
     *
     */

    public MovieResponse addMovie(MovieRequest request){
        log.info("addMovie({})",request.getTitle());
        Movie movie=new Movie();
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setGenre(request.getGenre());
        movie.setDirector(request.getDirector());
        movie.setCast(request.getCast());
        movie.setReleaseYear(request.getReleaseYear());
        movie.setRating(request.getRating());
        movie.setThumbnailUrl(request.getThumbnailUrl());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setVideoStatus(VideoStatus.PENDING);

        Movie savedMovie=movieRepository.save(movie);
        log.info("addMovie added({})",savedMovie.getId());

        return mapToResponse(savedMovie);

    }
    /**
     * get all movies in catalog
     */

    public List<MovieResponse> getAllMovies(){
        return movieRepository.findAll()
                .stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * get movie by id
     * @param movie
     * @return
     */


    public MovieResponse getMovieById(String movieId){
        Movie movie=movieRepository.findById(movieId)
                .orElseThrow(()->new RuntimeException("Movie not fount"+movieId));
        return mapToResponse(movie);
    }

    /**
     * get movies by genre
     * @param movie
     * @return
     */

    public List<MovieResponse> getAllMoviesByGenre(Genre genre){
        return movieRepository.findByGenre(genre).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * search movies by title
     * @param movie
     * @return
     */

    public List<MovieResponse> searchMovies(String title){

        return movieRepository.findByTitleContainingIgnoreCase(title)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }


    private MovieResponse mapToResponse(Movie movie){
        MovieResponse response=new MovieResponse();

        response.setId(movie.getId());
        response.setTitle(movie.getTitle());
        response.setDescription(movie.getDescription());
        response.setGenre(movie.getGenre());
        response.setDirector(movie.getDirector());
        response.setCast(movie.getCast());
        response.setReleaseYear(movie.getReleaseYear());
        response.setRating(movie.getRating());
        response.setThumbnailUrl(movie.getThumbnailUrl());
        response.setDurationMinutes(movie.getDurationMinutes());
        response.setVideoKey(movie.getVideoKey());
        response.setVideoStatus(movie.getVideoStatus());
        response.setHlsUrl(movie.getHlsUrl());
        response.setCreatedAt(movie.getCreatedAt());


        return response;

    }

    public void updateVideoKey(String movieId,String videoKey){
        log.info("updateVideoKey({})",movieId);
        Movie movie=movieRepository.findById(movieId).orElseThrow(()->new RuntimeException("Movie not fount"+movieId));
        movie.setVideoKey(videoKey);
        movie.setVideoStatus(VideoStatus.UPLOADED);
        movieRepository.save(movie);
    }

    public void updateHlsUrl(String movieId,String hlsUrl){

        log.info("updateHlsUrl({})",movieId);
        Movie movie=movieRepository.findById(movieId).orElseThrow(()->new RuntimeException("Movie not fount"+movieId));

        movie.setHlsUrl(hlsUrl);
        movie.setVideoStatus(VideoStatus.READY);
        movieRepository.save(movie);
        log.info("updateHlsUrl({}) ready for streaming",movieId);
    }

    public void updateVideoStatus(String movieId,VideoStatus videoStatus){
        Movie movie=movieRepository.findById(movieId).orElseThrow(()->new RuntimeException("Movie not fount"+movieId));

        movie.setVideoStatus(videoStatus);
        movieRepository.save(movie);
        log.info("updateVideoStatus({}) ready for streaming",movieId);
    }
}
