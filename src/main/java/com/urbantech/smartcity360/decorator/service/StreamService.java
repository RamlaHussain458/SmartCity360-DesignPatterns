package com.urbantech.smartcity360.decorator.service;

import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.urbantech.smartcity360.decorator.pattern.DataStream;
import com.urbantech.smartcity360.decorator.pattern.StreamLayer;
import com.urbantech.smartcity360.decorator.pattern.StreamPacket;
import com.urbantech.smartcity360.decorator.pattern.StreamPipelineFactory;
import com.urbantech.smartcity360.decorator.pattern.StreamSecurityException;

@Service
public class StreamService {

    private final StreamPipelineFactory factory;
    private final MeterService meters;

    public StreamService(@Value("${smartcity.stream.secret}") String secret, MeterService meters) {
        this.factory = new StreamPipelineFactory(secret);
        this.meters = meters;
    }

    public List<LayerInfo> layers() {
        return Stream.of(StreamLayer.values()).map(l -> new LayerInfo(l.name(), l.description())).toList();
    }

    /** Runs the pipeline; when a meter is chosen the reading and its outcome are stored for that meter. */
    public StreamResult process(StreamRequest request, String user) {
        if (request.meterId() != null) {
            meters.requireOnline(request.meterId());
        }
        List<StreamLayer> layers = new ArrayList<>();
        if (request.layers() != null) {
            request.layers().forEach(name -> layers.add(StreamLayer.parse(name)));
        }
        if (layers.stream().distinct().count() != layers.size()) {
            throw new IllegalArgumentException("Each layer can only be used once");
        }

        DataStream stream = factory.build(layers);
        String original = request.payload();

        StreamPacket outbound = stream.send(new StreamPacket(original));
        String transmitted = outbound.getPayload();
        List<String> sendTrace = List.copyOf(outbound.getTrace());

        String received = request.tamper() ? tamper(transmitted) : transmitted;
        StreamPacket inbound = new StreamPacket(received);
        String recovered = null;
        String error = null;
        try {
            recovered = stream.receive(inbound).getPayload();
            if (!original.equals(recovered)) {
                error = "The reading arrived altered and no layer detected it. Add the Authentication layer to protect integrity.";
            }
        } catch (StreamSecurityException e) {
            error = e.getMessage();
        }

        int originalBytes = original.getBytes(StandardCharsets.UTF_8).length;
        int transmittedBytes = transmitted.getBytes(StandardCharsets.UTF_8).length;
        boolean verified = error == null && original.equals(recovered);
        if (request.meterId() != null) {
            meters.record(request.meterId(), original, layers.stream().map(StreamLayer::name).toList(),
                    originalBytes, transmittedBytes, verified, error, user);
        }

        return new StreamResult(stream.describe(), original, transmitted, originalBytes, transmittedBytes,
                sendTrace, List.copyOf(inbound.getTrace()), verified, recovered, error);
    }

    private static String tamper(String value) {
        int index = value.length() / 2;
        char replacement = value.charAt(index) == 'A' ? 'B' : 'A';
        return value.substring(0, index) + replacement + value.substring(index + 1);
    }

    public record LayerInfo(String name, String description) {
    }

    public record StreamRequest(@NotBlank String payload, List<String> layers, boolean tamper, Long meterId) {
    }

    public record StreamResult(String pipeline, String original, String transmitted,
                               int originalBytes, int transmittedBytes,
                               List<String> sendTrace, List<String> receiveTrace,
                               boolean verified, String recovered, String error) {
    }
}
