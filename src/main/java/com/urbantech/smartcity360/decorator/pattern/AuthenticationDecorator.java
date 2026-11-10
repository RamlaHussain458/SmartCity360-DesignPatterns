package com.urbantech.smartcity360.decorator.pattern;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Message authentication: appends an HMAC-SHA256 signature and verifies it on receipt. */
public class AuthenticationDecorator extends StreamDecorator {

    private final SecretKeySpec key;

    public AuthenticationDecorator(DataStream inner, String secret) {
        super(inner);
        this.key = new SecretKeySpec(EncryptionDecorator.sha256("auth:" + secret), "HmacSHA256");
    }

    @Override
    protected String layerName() {
        return "Authentication";
    }

    @Override
    protected StreamPacket applyOutbound(StreamPacket packet) {
        String signature = sign(packet.getPayload());
        packet.log("AUTHENTICATION: signed with HMAC-SHA256");
        packet.setPayload(packet.getPayload() + "." + signature);
        return packet;
    }

    @Override
    protected StreamPacket applyInbound(StreamPacket packet) {
        String value = packet.getPayload();
        int dot = value.lastIndexOf('.');
        if (dot < 0) {
            throw new StreamSecurityException("Authentication failed: signature missing");
        }
        String body = value.substring(0, dot);
        byte[] expected = sign(body).getBytes(StandardCharsets.UTF_8);
        byte[] actual = value.substring(dot + 1).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new StreamSecurityException("Authentication failed: signature does not match (message altered)");
        }
        packet.log("AUTHENTICATION: signature verified");
        packet.setPayload(body);
        return packet;
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new StreamSecurityException("Signing failed", e);
        }
    }
}
