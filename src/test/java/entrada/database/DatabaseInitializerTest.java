package entrada.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseInitializerTest {
    @Test
    void createsEmptyArrayAndPreservesExistingData(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("data/users.json");
        new JsonStorage(file).read();
        assertEquals("[]", Files.readString(file));
        Files.writeString(file, "[1]");
        new JsonStorage(file).read();
        assertEquals("[1]", Files.readString(file));
    }
}
