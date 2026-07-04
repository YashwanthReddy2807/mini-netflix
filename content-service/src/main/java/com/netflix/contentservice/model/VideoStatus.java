package com.netflix.contentservice.model;


/**
 * TRACK THE VIDEO PROCESSING   LIFE CYCLE
 * FLOW
 * PENGING->UPLOADING->ENCODING->ENCODED->READY
 *                             ->FILED
 */
public enum VideoStatus {
    PENDING, //MOVIE ADDES BUT NOT UPLOADED
    UPLOADED, //RAW UPLADED TO S3
    ENCODING, // ffMPEG IS ENCODING THE VIDEO
    ENCODED, // eNCODING COMPLETED
    READY, // HLS playlist ready
    FAILED // encoding failed

}
