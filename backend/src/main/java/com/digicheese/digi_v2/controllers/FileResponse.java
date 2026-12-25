package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Builds the responses downloading a generated file.
 */
final class FileResponse {

    private FileResponse() {}

    /**
     * Answers with a file saved by the browser instead of being displayed.
     *
     * @param document generated file
     * @return the response to send
     */
    static ResponseEntity<byte[]> of(DocumentDTO document) {
        ContentDisposition disposition =
                ContentDisposition.attachment().filename(document.filename()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(document.content());
    }
}
