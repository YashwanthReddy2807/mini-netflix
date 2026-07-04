package com.netflix.videoservice.controller;


import com.netflix.videoservice.service.VideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/videos")
@Slf4j
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // PATCH: allow the React frontend (different origin/port, e.g. localhost:5500) to call this service
public class VideoController {

    private final VideoService videoService;

    /**
     * upload video file for movie
     * accepts multipart file upload
     *
     * POST /api/v1/upload/{movieId}
     *
     */

    @PostMapping("/upload/{movieId}")
    public ResponseEntity<String> uploadVideo(
            @PathVariable String movieId,
            @RequestParam("file")MultipartFile file) throws IOException{

        log.info("uploadVideo request for movie file size md({}.{})",movieId,file.getSize()/(1024*1024));

        if(file.isEmpty()){
            return ResponseEntity.badRequest().body("file is empty");

        }

        String videoKey=videoService.uploadVideo(movieId,file);
        return ResponseEntity.ok(
                "video uploaded seccesfully key"+videoKey+"encoding started automatically via kafka"

        );


    }


}
