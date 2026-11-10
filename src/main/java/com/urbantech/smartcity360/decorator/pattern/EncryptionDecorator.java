package com.urbantech.smartcity360.decorator.pattern;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/// AES-256-GCM authenticated encryption. Output is Base64(iv || ciphertext+tag)
public class EncryptionDecorator extends StreamDecorator {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec key;

    public EncryptionDecorator(DataStream inner, String secret) {
        super(inner);
        this.key = new SecretKeySpec(sha256(secret), "AES");
    }

    @Override
    protected String layerName() {
        return "Encryption";
    }

    @Override
    protected StreamPacket applyOutbound(StreamPacket packet) {
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = cipher.doFinal(packet.getPayload().getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + ct.length).put(iv).put(ct).array();
            packet.log("ENCRYPTION: AES-256-GCM, random 96-bit IV, " + out.length + " bytes of ciphertext");
            packet.setPayload(Base64.getEncoder().encodeToString(out));
            return packet;
        } catch (GeneralSecurityException e) {
            throw new StreamSecurityException("Encryption failed", e);
        }
    }

    @Override
    protected StreamPacket applyInbound(StreamPacket packet) {
        try {
            byte[] in = Base64.getDecoder().decode(packet.getPayload());
            if (in.length <= IV_BYTES) {
                throw new StreamSecurityException("Encrypted packet is too short");
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, in, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
            packet.log("ENCRYPTION: decrypted and integrity tag verified");
            packet.setPayload(new String(plain, StandardCharsets.UTF_8));
            return packet;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new StreamSecurityException("Decryption failed: data was corrupted or tampered with", e);
        }
    }

    static byte[] sha256(String secret) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
