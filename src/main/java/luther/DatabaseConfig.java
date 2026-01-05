package luther;

import java.nio.file.Files;
import java.nio.file.Path;

public class DatabaseConfig {
    public static final String DB_PATH = "data/luther/2025fa.sqlite";
    public static final String DATA_DIR = "data/luther";

    public static Path path(String filename) {
        return Path.of(DATA_DIR, filename);
    }

    public static void ensureDataDir() throws Exception {
        Path dir = Path.of(DATA_DIR);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
    }
}
