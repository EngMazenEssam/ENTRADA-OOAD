package entrada.repository;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entrada.database.JsonStorage;
import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.*;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.function.Consumer;

public class UserRepository {
    public static final Path USERS_FILE = Path.of("data", "users.json");
    private final JsonStorage storage;
    private final Path lockFile;

    public UserRepository() {
        this(USERS_FILE);
    }

    public UserRepository(Path file) {
        storage = new JsonStorage(file);
        lockFile = file.resolveSibling(file.getFileName() + ".lock");
    }

    public User findByEmail(String email) throws IOException {
        for (JsonElement row : readUsers()) {
            User user = readUser(row.getAsJsonObject());
            if (user.getEmail().equalsIgnoreCase(email.strip())) return user;
        }
        return null;
    }

    public User findById(UUID id) throws IOException {
        for (JsonElement row : readUsers()) {
            User user = readUser(row.getAsJsonObject());
            if (user.getId().equals(id)) return user;
        }
        return null;
    }

    public void save(User user, String passwordHash) throws IOException {
        if (user.getRole() == Role.SYSTEM_ADMINISTRATOR) {
            throw new IllegalArgumentException("Cannot register administrators.");
        }
        checkHash(passwordHash);
        JsonObject row = new JsonObject();
        row.addProperty("id", user.getId().toString());
        row.addProperty("fullName", user.getFullName());
        row.addProperty("email", user.getEmail());
        row.addProperty("passwordHash", passwordHash);
        row.addProperty("role", user.getRole().name());
        row.addProperty("accountStatus", user.getAccountStatus().name());
        row.addProperty("createdAt", user.getCreatedAt().toString());
        if (user instanceof EventOrganizer organizer) {
            row.addProperty("organizationName", organizer.getOrganizationName());
        }
        change(rows -> {
            checkEmail(rows, user.getEmail(), null);
            for (JsonElement element : rows) {
                if (element.getAsJsonObject().get("id").equals(row.get("id"))) {
                    throw new IllegalArgumentException("Duplicate user ID.");
                }
            }
            rows.add(row);
        });
    }

    public void updateProfile(UUID id, String name, String email) throws IOException {
        if (name.isBlank() || email.isBlank()) throw new IllegalArgumentException("Name and email are required.");
        change(rows -> {
            JsonObject row = activeAttendee(rows, id);
            checkEmail(rows, email.strip(), id);
            row.addProperty("fullName", name.strip());
            row.addProperty("email", email.strip());
        });
    }

    public void updatePassword(UUID id, String hash) throws IOException {
        checkHash(hash);
        change(rows -> activeAttendee(rows, id).addProperty("passwordHash", hash));
    }

    private static void checkHash(String hash) {
        if (hash == null || !hash.matches("[$]2[aby][$][0-9]{2}[$][./A-Za-z0-9]{53}")) {
            throw new IllegalArgumentException("Expected a bcrypt hash.");
        }
    }

    private void checkEmail(JsonArray rows, String email, UUID except) {
        for (JsonElement element : rows) {
            User user = readUser(element.getAsJsonObject());
            if (!user.getId().equals(except) && user.getEmail().equalsIgnoreCase(email)) {
                throw new IllegalArgumentException("This email is already registered.");
            }
        }
    }

    private JsonObject activeAttendee(JsonArray rows, UUID id) {
        for (JsonElement element : rows) {
            User user = readUser(element.getAsJsonObject());
            if (user.getId().equals(id) && user instanceof Attendee
                    && user.getAccountStatus() == AccountStatus.ACTIVE) {
                return element.getAsJsonObject();
            }
        }
        throw new IllegalStateException("Profile unavailable.");
    }

    // Lock the whole read/check/write sequence across repositories and application instances.
    private void change(Consumer<JsonArray> edit) throws IOException {
        synchronized (UserRepository.class) {
            Files.createDirectories(lockFile.toAbsolutePath().getParent());
            try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 var lock = channel.lock()) {
                JsonArray rows = readUsers();
                edit.accept(rows);
                storage.write(rows);
            }
        }
    }

    private JsonArray readUsers() throws IOException {
        JsonArray rows = storage.read();
        try {
            for (JsonElement element : rows) readUser(element.getAsJsonObject());
        } catch (RuntimeException e) {
            throw new IOException("Invalid user record", e);
        }
        return rows;
    }

    private User readUser(JsonObject row) {
        UUID id = UUID.fromString(row.get("id").getAsString());
        String name = row.get("fullName").getAsString();
        String email = row.get("email").getAsString();
        String hash = row.get("passwordHash").getAsString();
        checkHash(hash);
        AccountStatus status = AccountStatus.valueOf(row.get("accountStatus").getAsString());
        LocalDateTime created = LocalDateTime.parse(row.get("createdAt").getAsString());
        return switch (Role.valueOf(row.get("role").getAsString())) {
            case ATTENDEE -> new Attendee(id, name, email, hash, status, created);
            case EVENT_ORGANIZER -> new EventOrganizer(id, name, email, hash, status, created,
                    row.get("organizationName").getAsString());
            case SYSTEM_ADMINISTRATOR -> new SystemAdministrator(id, name, email, hash, status, created);
        };
    }
}
