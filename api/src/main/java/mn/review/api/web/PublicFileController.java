package mn.review.api.web;

import mn.review.api.service.StorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/** Нийтэд нээлттэй файл (байгууллагын лого). */
@RestController
public class PublicFileController {
    private final StorageService storage;

    public PublicFileController(StorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/files/public/**")
    public ResponseEntity<FileSystemResource> get(HttpServletRequest req) throws Exception {
        String path = ((String) req.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE)).substring("/files/public/".length());
        Path p = storage.resolve(StorageService.Bucket.PUBLIC, path);
        if (!Files.isRegularFile(p)) return ResponseEntity.notFound().build();
        String type = Files.probeContentType(p);
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .contentType(type == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(type))
                .body(new FileSystemResource(p));
    }
}
