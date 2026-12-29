package dev.nagi.carpet;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

public final class NagiTranslations {
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private NagiTranslations() {
    }

    public static Map<String, String> getTranslations(String lang) {
        if (lang == null || lang.isEmpty()) {
            return Collections.emptyMap();
        }
        String normalized = lang.toLowerCase(Locale.ROOT);
        String resourcePath = "assets/nagi-carpet-addition/lang/" + normalized + ".json";
        InputStream stream = NagiTranslations.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            return Collections.emptyMap();
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, String> parsed = GSON.fromJson(reader, MAP_TYPE);
            return parsed != null ? parsed : Collections.emptyMap();
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }
}
