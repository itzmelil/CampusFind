package campusfind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Local, single-computer SQLite persistence. Accounts are local credentials:
 * they are NOT verified UM university identities or connected to university SSO.
 */
final class LocalDatabase {
    private static final int ITERATIONS = 150_000;
    private final String connectionUrl;

    LocalDatabase(Path directory) throws IOException {
        Files.createDirectories(directory);
        connectionUrl = "jdbc:sqlite:" + directory.resolve("campusfind.sqlite").toAbsolutePath();
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection connection = connect(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS accounts ("
                        + "email TEXT PRIMARY KEY, role TEXT NOT NULL, salt TEXT NOT NULL, hash TEXT NOT NULL)");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS reports ("
                        + "id TEXT PRIMARY KEY, owner TEXT NOT NULL, name TEXT NOT NULL,"
                        + "category TEXT NOT NULL, kind TEXT NOT NULL, report_date TEXT NOT NULL,"
                        + "location TEXT NOT NULL, description TEXT NOT NULL, image TEXT NOT NULL,"
                        + "created_at INTEGER NOT NULL)");
            }
        } catch (Exception e) {
            throw new IOException("Could not initialize SQLite. Check the JDBC and SLF4J libraries in lib/.", e);
        }
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(connectionUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout=5000");
        }
        return connection;
    }

    boolean hasOffice() throws IOException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM accounts WHERE role='office' LIMIT 1");
             ResultSet rows = statement.executeQuery()) {
            return rows.next();
        } catch (SQLException e) { throw new IOException("Unable to check office accounts.", e); }
    }

    synchronized void register(String rawEmail, char[] password, String role) throws IOException {
        String email = normalizeEmail(rawEmail);
        if (!"student".equals(role) && !"office".equals(role)) {
            throw new IllegalArgumentException("Invalid account role.");
        }
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (password.length < 10) {
            throw new IllegalArgumentException("Use a password with at least 10 characters.");
        }
        // The first office user can be provisioned locally by the person setting up
        // this computer. This is not equivalent to a centrally approved staff identity.
        if ("office".equals(role) && hasOffice()) {
            throw new IllegalArgumentException("An office account already exists on this computer.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String hash = hash(password, salt);
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO accounts(email,role,salt,hash) VALUES(?,?,?,?)")) {
            statement.setString(1, email);
            statement.setString(2, role);
            statement.setString(3, Base64.getEncoder().encodeToString(salt));
            statement.setString(4, hash);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase(Locale.ROOT).contains("unique")) {
                throw new IllegalArgumentException("That account already exists.");
            }
            throw new IOException("Could not create your account.", e);
        }
    }

    String authenticate(String email, char[] password) throws IOException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT role,salt,hash FROM accounts WHERE email=?")) {
            statement.setString(1, normalizeEmail(email));
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) return null;
                byte[] salt = Base64.getDecoder().decode(rows.getString("salt"));
                byte[] expected = Base64.getDecoder().decode(rows.getString("hash"));
                byte[] actual = Base64.getDecoder().decode(hash(password, salt));
                return MessageDigest.isEqual(expected, actual) ? rows.getString("role") : null;
            }
        } catch (SQLException e) { throw new IOException("Unable to sign in.", e); }
    }

    CampusFind.Report save(CampusFind.Report draft, String owner) throws IOException {
        if (owner == null || owner.isBlank()) throw new IllegalArgumentException("Sign in before reporting an item.");
        String id = UUID.randomUUID().toString();
        CampusFind.Report saved = new CampusFind.Report(id, owner, draft.name(), draft.category(),
                draft.type(), draft.date(), draft.location(), draft.description(), "");
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO reports(id,owner,name,category,kind,report_date,location,description,image,created_at)"
                     + " VALUES(?,?,?,?,?,?,?,?,?,?)")) {
            statement.setString(1, saved.id());
            statement.setString(2, saved.owner());
            statement.setString(3, saved.name());
            statement.setString(4, saved.category());
            statement.setString(5, saved.type());
            statement.setString(6, saved.date());
            statement.setString(7, saved.location());
            statement.setString(8, saved.description());
            statement.setString(9, saved.image());
            statement.setLong(10, Instant.now().toEpochMilli());
            statement.executeUpdate();
            return saved;
        } catch (SQLException e) { throw new IOException("Could not save report.", e); }
    }

    List<CampusFind.Report> all() throws IOException {
        List<CampusFind.Report> rows = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id,owner,name,category,kind,report_date,location,description,image"
                     + " FROM reports ORDER BY created_at DESC, id DESC");
             ResultSet found = statement.executeQuery()) {
            while (found.next()) {
                rows.add(new CampusFind.Report(found.getString("id"), found.getString("owner"),
                        found.getString("name"), found.getString("category"), found.getString("kind"),
                        found.getString("report_date"), found.getString("location"),
                        found.getString("description"), found.getString("image")));
            }
            return rows;
        } catch (SQLException e) { throw new IOException("Could not load reports.", e); }
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }

    private static String hash(char[] password, byte[] salt) throws IOException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            byte[] data = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(data);
        } catch (Exception e) {
            throw new IOException("Password hashing unavailable.", e);
        } finally { spec.clearPassword(); }
    }
}
