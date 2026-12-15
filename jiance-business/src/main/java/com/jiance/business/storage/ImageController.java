package com.jiance.business.storage;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImageController {
    private final ImageStorage images;

    public ImageController(ImageStorage images) {
        this.images = images;
    }

    @GetMapping("/profile/eos/{folder:avatar|upload}/{filename}")
    public void get(@PathVariable String folder, @PathVariable String filename, HttpServletResponse response) throws IOException {
        images.serve(folder, filename, response);
    }
}
