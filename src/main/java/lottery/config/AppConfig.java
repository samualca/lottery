package lottery.config;

public record AppConfig(int port, String dbUrl, String dbUser, String dbPassword) {
    public static AppConfig fromEnvironment() {
        return new AppConfig(
                intEnv("PORT", 8080),
                env("DB_URL", "jdbc:postgresql://localhost:5432/lottery"),
                env("DB_USER", "lottery"),
                env("DB_PASSWORD", "lottery")
        );
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int intEnv(String name, int fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
