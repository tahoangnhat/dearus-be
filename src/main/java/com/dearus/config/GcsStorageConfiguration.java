package com.dearus.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "gcs")
public class GcsStorageConfiguration {
    private static final String STORAGE_SCOPE = "https://www.googleapis.com/auth/devstorage.read_write";

    @Bean
    Storage gcsStorage(@Value("${app.storage.credentials-base64:}") String credentialsBase64) {
        try {
            GoogleCredentials credentials;
            if (credentialsBase64 == null || credentialsBase64.isBlank()) {
                credentials = GoogleCredentials.getApplicationDefault();
            } else {
                byte[] json = Base64.getDecoder().decode(credentialsBase64.trim());
                credentials = GoogleCredentials.fromStream(new ByteArrayInputStream(json));
            }
            credentials = credentials.createScoped(List.of(STORAGE_SCOPE));
            return StorageOptions.newBuilder().setCredentials(credentials).build().getService();
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("Unable to configure Google Cloud Storage credentials", exception);
        }
    }
}
