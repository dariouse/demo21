package com.okestro.demo21.test.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequiredArgsConstructor
public class VideoController {

    private static final Path VIDEO_PATH = Paths.get("/Users/dariouse/Movies/20200716_151945.mp4");

    @GetMapping("/video")
    public ResponseEntity<InputStreamResource> streamVideo(@RequestParam(value = "Range", required = false) String httpRangeList)
            throws IOException {

        System.out.println("httpRangeList = " + httpRangeList);
        long fileSize = Files.size(VIDEO_PATH);
        long rangeStart = 0;
        long rangeEnd = fileSize - 1;

        if (httpRangeList != null && httpRangeList.startsWith("bytes=")) {
            String[] ranges = httpRangeList.substring(6).split("-");
            rangeStart = Long.parseLong(ranges[0]);
            if (ranges.length > 1 && !ranges[1].isEmpty()) {
                rangeEnd = Long.parseLong(ranges[1]);
            }
        }

        long contentLength = rangeEnd - rangeStart + 1;
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", Files.probeContentType(VIDEO_PATH));
        headers.set("Accept-Ranges", "bytes");
        headers.set("Content-Length", String.valueOf(contentLength));
        headers.set("Content-Range", String.format("bytes %d-%d/%d", rangeStart, rangeEnd, fileSize));

        InputStream inputStream = Files.newInputStream(VIDEO_PATH);
        inputStream.skip(rangeStart); // skip to start of requested range

        InputStreamResource resource = new InputStreamResource(new LimitedInputStream(inputStream, contentLength));

        return new ResponseEntity<>(resource, headers, HttpStatus.PARTIAL_CONTENT);
    }

    /**
     * InputStream wrapper that only reads up to a given number of bytes.
     */
    public static class LimitedInputStream extends InputStream {
        private final InputStream in;
        private long remaining;

        public LimitedInputStream(InputStream in, long limit) {
            this.in = in;
            this.remaining = limit;
        }

        @Override
        public int read() throws IOException {
            if (remaining <= 0) return -1;
            int data = in.read();
            if (data != -1) remaining--;
            return data;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            if (remaining <= 0) return -1;
            len = (int) Math.min(len, remaining);
            int read = in.read(b, off, len);
            if (read != -1) remaining -= read;
            return read;
        }

        @Override
        public void close() throws IOException {
            in.close();
        }
    }
}
