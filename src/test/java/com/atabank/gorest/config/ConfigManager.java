package com.atabank.gorest.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;

/**
 * Resolves configuration from real environment variables first (how CI/GitHub Actions
 * injects the token via a repo secret), falling back to a local .env file for
 * developer machines. This lets the same test code run unmodified in both contexts.
 */
public final class ConfigManager {

    private static final String TOKEN_ENV_VAR = "GOREST_API_TOKEN";
    private static final String DEFAULT_BASE_URI = "https://gorest.co.in/public/v2";

    private static final Dotenv DOTENV = loadDotenv();

    private ConfigManager() {
    }

    public static String getApiToken() {
        String token = resolve(TOKEN_ENV_VAR);
        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "GOREST_API_TOKEN is not set. Copy .env.example to .env and add your GoRest token, "
                            + "or export GOREST_API_TOKEN in your shell/CI environment.");
        }
        return token;
    }

    public static String getBaseUri() {
        String override = resolve("GOREST_BASE_URI");
        return (override == null || override.isBlank()) ? DEFAULT_BASE_URI : override;
    }

    private static String resolve(String key) {
        String fromEnv = System.getenv(key);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return DOTENV.get(key);
    }

    private static Dotenv loadDotenv() {
        try {
            return Dotenv.configure().ignoreIfMissing().load();
        } catch (DotenvException e) {
            return Dotenv.configure().ignoreIfMissing().ignoreIfMalformed().load();
        }
    }
}
