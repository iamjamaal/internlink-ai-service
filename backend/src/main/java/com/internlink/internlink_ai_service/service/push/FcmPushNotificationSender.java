package com.internlink.internlink_ai_service.service.push;

import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

@Component
public class FcmPushNotificationSender implements PushNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(FcmPushNotificationSender.class);
    private static final String FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final String DEFAULT_TOKEN_URI = "https://oauth2.googleapis.com/token";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String serviceAccountJson;
    private final String projectId;

    public FcmPushNotificationSender(@Value("${app.fcm.service-account-json:}") String serviceAccountJson,
                                      @Value("${app.fcm.project-id:}") String projectId,
                                      @Value("${app.fcm.connect-timeout-ms:3000}") long connectTimeoutMs,
                                      @Value("${app.fcm.read-timeout-ms:8000}") long readTimeoutMs,
                                      ObjectMapper objectMapper) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.objectMapper = objectMapper;
        this.serviceAccountJson = serviceAccountJson;
        this.projectId = projectId;
    }

    @Override
    public void send(Student student, NotificationType type, String message) {
        if (!StringUtils.hasText(serviceAccountJson) || !StringUtils.hasText(projectId)) {
            log.debug("Push notifications are not configured; skipping FCM send for student {}", student.getId());
            return;
        }
        if (!StringUtils.hasText(student.getFcmToken())) {
            log.debug("Student {} has no registered device token; skipping FCM send", student.getId());
            return;
        }

        try {
            JsonNode serviceAccount = objectMapper.readTree(serviceAccountJson);
            String clientEmail = serviceAccount.path("client_email").asString();
            String tokenUriValue = serviceAccount.path("token_uri").asString();
            String tokenUri = StringUtils.hasText(tokenUriValue) ? tokenUriValue : DEFAULT_TOKEN_URI;
            PrivateKey privateKey = parsePrivateKey(serviceAccount.path("private_key").asString());

            String accessToken = fetchAccessToken(clientEmail, tokenUri, privateKey);
            sendMessage(student.getFcmToken(), type, message, accessToken);
        } catch (RuntimeException ex) {
            log.warn("Failed to deliver push notification to student {}", student.getId(), ex);
        }
    }

    private PrivateKey parsePrivateKey(String pem) {
        try {
            String base64 = pem
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] keyBytes = Base64.getDecoder().decode(base64);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to parse FCM service account private key", ex);
        }
    }

    private String fetchAccessToken(String clientEmail, String tokenUri, PrivateKey privateKey) {
        Instant now = Instant.now();
        String assertion = Jwts.builder()
                .issuer(clientEmail)
                .audience().add(tokenUri).and()
                .claim("scope", FCM_SCOPE)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(privateKey)
                .compact();

        String form = "grant_type=" + java.net.URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", java.nio.charset.StandardCharsets.UTF_8)
                + "&assertion=" + java.net.URLEncoder.encode(assertion, java.nio.charset.StandardCharsets.UTF_8);

        Map<?, ?> response = restClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        Object accessToken = response != null ? response.get("access_token") : null;
        if (accessToken == null) {
            throw new IllegalStateException("FCM token exchange returned no access_token");
        }
        return accessToken.toString();
    }

    private void sendMessage(String deviceToken, NotificationType type, String message, String accessToken) {
        Map<String, Object> notification = Map.of("title", "InternLink", "body", message);
        Map<String, Object> payload = Map.of("message", Map.of(
                "token", deviceToken,
                "notification", notification,
                "data", Map.of("type", type.name())));

        restClient.post()
                .uri("https://fcm.googleapis.com/v1/projects/{projectId}/messages:send", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
