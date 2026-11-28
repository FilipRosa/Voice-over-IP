package asterisk.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    private static final Properties P = new Properties();

    static {
        try (InputStream inputStream = Config.class.getResourceAsStream("/application.properties")) {
            if (inputStream == null) {
                throw new IllegalStateException("application.properties not found");
            }

            P.load(inputStream);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Config() {}

    public static String dbUrl() {
        return P.getProperty("db.url");
    }

    public static String dbUser() {
        return P.getProperty("db.user");
    }

    public static String dbPassword() {
        return P.getProperty("db.password");
    }
}
