package entrada.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class JsonStorage {
    private static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT).setPrettyPrinting().create();
    private final Path file;

    public JsonStorage(Path file) {
        this.file = file.toAbsolutePath();
    }

    public void initialize() throws IOException {
        Files.createDirectories(file.getParent());
        if (Files.notExists(file)) {
            try {
                Files.writeString(file, "[]", StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException ignored) {
                // Another application instance created it first.
            }
        }
    }

    public JsonArray read() throws IOException {
        initialize();
        try {
            JsonArray array = GSON.fromJson(Files.readString(file), JsonArray.class);
            if (array == null) throw new IOException("Expected an array in " + file);
            return array;
        } catch (JsonParseException e) {
            throw new IOException("Invalid JSON in " + file, e);
        }
    }

    public void write(JsonArray array) throws IOException {
        Path temp = Files.createTempFile(file.getParent(), "entrada-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(array));
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
