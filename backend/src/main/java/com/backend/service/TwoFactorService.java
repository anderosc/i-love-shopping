package com.backend.service;

import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.backend.dto.User2FASetupDto;
import com.backend.entity.User;
import com.backend.entity.User2FA;
import com.backend.entity.User2FARecoveryCode;
import com.backend.repository.User2FARepository;
import com.backend.repository.User2FARecoveryCodeRepository;

@Service
public class TwoFactorService {
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String ISSUER = "I Love Shopping";
    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;

    private final SecureRandom secureRandom = new SecureRandom();
    private final User2FARepository user2FARepository;
    private final User2FARecoveryCodeRepository recoveryCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final TotpSecretCrypto totpSecretCrypto;

    public TwoFactorService(
            User2FARepository user2FARepository,
            User2FARecoveryCodeRepository recoveryCodeRepository,
            PasswordEncoder passwordEncoder,
            TotpSecretCrypto totpSecretCrypto) {
        this.user2FARepository = user2FARepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.totpSecretCrypto = totpSecretCrypto;
    }

    public User2FASetupDto createSetup(User user) {
        String secret = generateSecret();
        User2FA user2FA = user.getUser2FA();

        if (user2FA == null) {
            user2FA = new User2FA();
            user2FA.setUser(user);
            user2FA.setCreatedAt(LocalDateTime.now());
        }

        user2FA.setSecretEncrypted(totpSecretCrypto.encrypt(secret));
        user2FA.setEnabled(false);
        user2FA.setEnabledAt(null);
        user2FARepository.save(user2FA);

        String account = URLEncoder.encode(user.getEmail(), StandardCharsets.UTF_8);
        String issuer = URLEncoder.encode(ISSUER, StandardCharsets.UTF_8);
        String otpauthUri = "otpauth://totp/" + issuer + ":" + account
                + "?secret=" + secret
                + "&issuer=" + issuer
                + "&algorithm=SHA1&digits=6&period=30";

        return new User2FASetupDto(secret, otpauthUri);
    }

    public boolean verify(User2FA user2FA, String code) {
        if (user2FA == null || user2FA.getSecretEncrypted() == null
                || code == null || !code.matches("\\d{6}")) {
            return false;
        }

        String storedSecret = user2FA.getSecretEncrypted();
        String secret = totpSecretCrypto.decrypt(storedSecret);
        long currentWindow = Instant.now().getEpochSecond() / TIME_STEP_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            if (generateCode(secret, currentWindow + offset).equals(code)) {
                if (!totpSecretCrypto.isEncrypted(storedSecret)) {
                    user2FA.setSecretEncrypted(totpSecretCrypto.encrypt(secret));
                    user2FARepository.save(user2FA);
                }
                return true;
            }
        }

        return false;
    }

    public List<String> createRecoveryCodes(User user) {
        recoveryCodeRepository.deleteByUser_Id(user.getId());
        List<String> recoveryCodes = new ArrayList<>();
        List<User2FARecoveryCode> entities = new ArrayList<>();

        for (int index = 0; index < 8; index++) {
            String code = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
            User2FARecoveryCode entity = new User2FARecoveryCode();
            entity.setUser(user);
            entity.setCodeHash(passwordEncoder.encode(code));
            entity.setCreatedAt(LocalDateTime.now());
            entities.add(entity);
            recoveryCodes.add(code);
        }

        recoveryCodeRepository.saveAll(entities);
        return recoveryCodes;
    }

    public boolean verifyTotpOrRecoveryCode(User user, String code) {
        if (verify(user.getUser2FA(), code)) {
            return true;
        }

        if (code == null || code.isBlank()) {
            return false;
        }

        for (User2FARecoveryCode recoveryCode : recoveryCodeRepository
                .findByUser_IdAndUsedAtIsNull(user.getId())) {
            if (passwordEncoder.matches(code.trim().toUpperCase(), recoveryCode.getCodeHash())) {
                recoveryCode.setUsedAt(LocalDateTime.now());
                recoveryCodeRepository.save(recoveryCode);
                return true;
            }
        }

        return false;
    }

    private String generateSecret() {
        byte[] bytes = new byte[20];
        secureRandom.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    private String generateCode(String secret, long counter) {
        try {
            byte[] key = decodeBase32(secret);
            byte[] message = ByteBuffer.allocate(Long.BYTES).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(message);
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);
            int otp = binary % 1_000_000;
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not generate the 2FA code.", exception);
        }
    }

    private String encodeBase32(byte[] bytes) {
        StringBuilder result = new StringBuilder((bytes.length * 8 + 4) / 5);
        int buffer = 0;
        int bits = 0;

        for (byte value : bytes) {
            buffer = (buffer << 8) | (value & 0xff);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                result.append(BASE32_ALPHABET.charAt((buffer >> bits) & 0x1f));
            }
        }

        if (bits > 0) {
            result.append(BASE32_ALPHABET.charAt((buffer << (5 - bits)) & 0x1f));
        }

        return result.toString();
    }

    private byte[] decodeBase32(String value) {
        String normalized = value.replace("=", "").replace(" ", "").toUpperCase();
        byte[] output = new byte[normalized.length() * 5 / 8];
        int buffer = 0;
        int bits = 0;
        int index = 0;

        for (char character : normalized.toCharArray()) {
            int digit = BASE32_ALPHABET.indexOf(character);
            if (digit < 0) {
                throw new IllegalArgumentException("Invalid Base32 secret.");
            }

            buffer = (buffer << 5) | digit;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                output[index++] = (byte) ((buffer >> bits) & 0xff);
            }
        }

        return index == output.length ? output : Arrays.copyOf(output, index);
    }
}
