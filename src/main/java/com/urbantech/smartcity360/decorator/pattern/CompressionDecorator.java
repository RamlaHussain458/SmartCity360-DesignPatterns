package com.urbantech.smartcity360.decorator.pattern;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/// GZIP compression, Base64 encoded so the packet stays text
public class CompressionDecorator extends StreamDecorator {

    public CompressionDecorator(DataStream inner) {
        super(inner);
    }

    @Override
    protected String layerName() {
        return "Compression";
    }

    @Override
    protected StreamPacket applyOutbound(StreamPacket packet) {
        byte[] raw = packet.getPayload().getBytes(StandardCharsets.UTF_8);
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
            gzip.write(raw);
            gzip.finish();
            String encoded = Base64.getEncoder().encodeToString(bos.toByteArray());
            packet.log("COMPRESSION: GZIP " + raw.length + " -> " + encoded.length() + " bytes");
            packet.setPayload(encoded);
            return packet;
        } catch (IOException e) {
            throw new StreamSecurityException("Compression failed", e);
        }
    }

    @Override
    protected StreamPacket applyInbound(StreamPacket packet) {
        try (GZIPInputStream gzip = new GZIPInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(packet.getPayload())))) {
            String plain = new String(gzip.readAllBytes(), StandardCharsets.UTF_8);
            packet.log("COMPRESSION: inflated to " + plain.length() + " characters");
            packet.setPayload(plain);
            return packet;
        } catch (IOException | IllegalArgumentException e) {
            throw new StreamSecurityException("Decompression failed: data is corrupted", e);
        }
    }
}
