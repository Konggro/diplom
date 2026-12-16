package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Файлын сан: байгууллагын баримт нийтэд хаалттай (private), лого нийтэд нээлттэй (public). */
@Service
public class StorageService {
    public enum Bucket { PRIVATE, PUBLIC }

    public static final Set<String> DOC_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");
    public static final Set<String> LOGO_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> EXT = Map.of("application/pdf", ".pdf", "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");

    private final Path root;

    public StorageService(AppProperties props) {
        this.root = Path.of(props.storageDir() == null ? "storage" : props.storageDir()).toAbsolutePath().normalize();
    }

    private Path dir(Bucket b) {
        return root.resolve(b == Bucket.PRIVATE ? "private" : "public");
    }

    /** Файлыг хадгалаад сан доторх харьцангуй замыг буцаана. */
    public String save(Bucket bucket, String folder, MultipartFile file) {
        String name = folder + "/" + UUID.randomUUID() + EXT.getOrDefault(file.getContentType(), "");
        Path target = dir(bucket).resolve(name).normalize();
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "Файл хадгалж чадсангүй.");
        }
        return name;
    }

    public Path resolve(Bucket bucket, String name) {
        Path base = dir(bucket);
        Path p = base.resolve(name).normalize();
        if (!p.startsWith(base)) throw ApiException.bad("Буруу зам.");
        return p;
    }

    public void delete(String name) {
        if (name == null) return;
        try {
            Files.deleteIfExists(resolve(Bucket.PRIVATE, name));
        } catch (IOException ignored) {
        }
    }
}
