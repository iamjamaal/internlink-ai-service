package com.internlink.internlink_ai_service.security.crypto;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class ContactInfoEncryptionServiceTest {

    private final ContactInfoEncryptionService service =
            new ContactInfoEncryptionService(Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void encryptThenDecryptRoundTripsToTheOriginalValue() {
        String plaintext = "student@university.test";

        String ciphertext = service.encrypt(plaintext);

        assertThat(ciphertext).isNotEqualTo(plaintext);
        assertThat(service.decrypt(ciphertext)).isEqualTo(plaintext);
    }

    @Test
    void encryptingTheSameValueTwiceProducesTheSameCiphertext() {
        String plaintext = "repeat@university.test";

        assertThat(service.encrypt(plaintext)).isEqualTo(service.encrypt(plaintext));
    }

    @Test
    void differentPlaintextsProduceDifferentCiphertext() {
        assertThat(service.encrypt("a@university.test")).isNotEqualTo(service.encrypt("b@university.test"));
    }

    @Test
    void nullIsPassedThroughUnencrypted() {
        assertThat(service.encrypt(null)).isNull();
        assertThat(service.decrypt(null)).isNull();
    }
}
