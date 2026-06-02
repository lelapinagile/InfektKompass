package com.salk.aris_backend.authentication.internal.service;

import com.salk.aris_backend.authentication.internal.config.MfaProperties;
import dev.samstevens.totp.code.*;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * TotpService verwaltet TOTP (Time-based One-Time Password) Authentifizierung.
 *
 * Dieser Service bietet folgende Funktionen:
 * - TOTP-Secret Generierung
 * - AES-256-GCM Verschlüsselung/Entschlüsselung für Datenbankspeicherung
 * - QR-Code Generierung für Authenticator-App Setup
 * - Code-Verifizierung mit 30-sekündigen Zeit-Fenster und Clock-Drift-Toleranz
 *
 * Verschlüsselung: AES-256-GCM. Format des gespeicherten Wertes:
 * {@code Base64(iv [12 bytes] || ciphertext)}.
 */
@Service
public class TotpService {

    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int IV_LEN    = 12;  // 96-bit IV for GCM
    private static final int TAG_LEN   = 128; // authentication tag bits

    private final SecretKey aesKey;
    private final String issuer;
    private final CodeVerifier codeVerifier;
    private final SecureRandom secureRandom = new SecureRandom();

    public TotpService(MfaProperties mfaProperties) {
        String encodedKey = mfaProperties.getTotp().getEncryptionKey()
                .replace('-', '+').replace('_', '/');
        byte[] keyBytes = Base64.getDecoder().decode(encodedKey);
        if (keyBytes.length != 32) {
            throw new IllegalArgumentException(
                    "mfa.totp.encryption-key must be a Base64-encoded 32-byte (256-bit) AES key, " +
                    "got " + keyBytes.length + " bytes.");
        }
        this.aesKey  = new SecretKeySpec(keyBytes, "AES");
        this.issuer  = mfaProperties.getTotp().getIssuer();

        TimeProvider    timeProvider    = new SystemTimeProvider();
        CodeGenerator   codeGenerator  = new DefaultCodeGenerator();
        this.codeVerifier = new DefaultCodeVerifier(codeGenerator, timeProvider);
        // Allow 1-step window in each direction (±30 seconds) for clock drift
        ((DefaultCodeVerifier) this.codeVerifier).setTimePeriod(30);
        ((DefaultCodeVerifier) this.codeVerifier).setAllowedTimePeriodDiscrepancy(1);
    }

    // ---------------------------------------------------------------- Public API

    /**
     * Generiert ein neues zufälliges TOTP-Secret.
     *
     * @return Das Plain-Text TOTP-Secret (32 Byte)
     */
    public String generateSecret() {
        return new DefaultSecretGenerator(32).generate();
    }

    /**
     * Verschlüsselt ein Plain-Text TOTP-Secret mit AES-256-GCM.
     *
     * Das Verschlüsselte Secret wird als Base64url-codierter String gespeichert,
     * der IV (Initialization Vector) und Ciphertext kombiniert.
     *
     * @param plainSecret Das unverschlüsselte TOTP-Secret
     * @return Base64url-kodierter String: {@code iv || ciphertext}
     */
    public String encrypt(String plainSecret) {
        try {
            byte[] iv = new byte[IV_LEN];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(TAG_LEN, iv));
            byte[] ciphertext = cipher.doFinal(plainSecret.getBytes());

            byte[] combined = new byte[IV_LEN + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, IV_LEN);
            System.arraycopy(ciphertext, 0, combined, IV_LEN, ciphertext.length);

            return Base64.getUrlEncoder().withoutPadding().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("TOTP secret encryption failed", e);
        }
    }

    /**
     * Entschlüsselt ein in der Datenbank gespeichertes TOTP-Secret.
     *
     * @param encrypted Base64url-kodierter String: {@code iv || ciphertext}
     * @return Das entschlüsselte Plain-Text TOTP-Secret
     * @throws RuntimeException wenn die Entschlüsselung fehlschlägt
     */
    public String decrypt(String encrypted) {
        try {
            byte[] combined = Base64.getUrlDecoder().decode(encrypted);
            byte[] iv         = new byte[IV_LEN];
            byte[] ciphertext = new byte[combined.length - IV_LEN];
            System.arraycopy(combined, 0,      iv,         0, IV_LEN);
            System.arraycopy(combined, IV_LEN, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(TAG_LEN, iv));
            return new String(cipher.doFinal(ciphertext));
        } catch (Exception e) {
            throw new RuntimeException("TOTP secret decryption failed", e);
        }
    }

    /**
     * Erstellt die {@code otpauth://} URI für QR-Code Anzeige.
     *
     * Diese URI kann direkt in einen QR-Code konvertiert werden, den der Benutzer
     * mit seiner Authenticator-App scannen kann.
     *
     * @param email Die E-Mail-Adresse des Benutzers (wird als Account-Label verwendet)
     * @param plainSecret Das unverschlüsselte TOTP-Secret
     * @return Die otpauth:// URI
     */
    public String buildQrCodeUri(String email, String plainSecret) {
        QrData data = new QrData.Builder()
                .label(email)
                .secret(plainSecret)
                .issuer(issuer)
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();
        return data.getUri();
    }

    /**
     * Rendert den QR-Code als PNG und gibt ihn Base64-kodiert zurück.
     *
     * Das Ergebnis ist als Data-URI geeignet für HTML {@code <img src="...">} Tags.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     * @param plainSecret Das unverschlüsselte TOTP-Secret
     * @return Data-URI mit PNG-Bild des QR-Codes
     * @throws QrGenerationException wenn QR-Code-Generierung fehlschlägt
     */
    public String buildQrCodeDataUri(String email, String plainSecret) throws QrGenerationException {
        QrData data = new QrData.Builder()
                .label(email)
                .secret(plainSecret)
                .issuer(issuer)
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();
        byte[] png = new ZxingPngQrGenerator().generate(data);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }

    /**
     * Verifiziert einen 6-stelligen TOTP-Code.
     *
     * Die Verifizierung erlaubt ein ±30 Sekunden Zeitfenster um Clock-Drift zu tolerieren.
     *
     * @param plainSecret Das unverschlüsselte TOTP-Secret (muss bereits entschlüsselt sein)
     * @param code Der 6-stellige Code von der Authenticator-App
     * @return true wenn der Code gültig ist, false sonst
     */
    public boolean verifyCode(String plainSecret, String code) {
        return codeVerifier.isValidCode(plainSecret, code);
    }
}

