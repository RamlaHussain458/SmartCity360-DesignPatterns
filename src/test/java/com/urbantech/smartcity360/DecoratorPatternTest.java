package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.List;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.decorator.pattern.DataStream;
import com.urbantech.smartcity360.decorator.pattern.StreamLayer;
import com.urbantech.smartcity360.decorator.pattern.StreamPacket;
import com.urbantech.smartcity360.decorator.pattern.StreamPipelineFactory;
import com.urbantech.smartcity360.decorator.pattern.StreamSecurityException;

class DecoratorPatternTest {

    private static final String READING = "{\"meter\":\"M-1\",\"kwh\":[1.2,1.3,1.4,1.2,1.3,1.4,1.2,1.3,1.4]}";
    private final StreamPipelineFactory factory = new StreamPipelineFactory("test-secret");

    @Test
    void layersHideTheReadingAndRoundTrip() {
        DataStream stream = factory.build(List.of(StreamLayer.COMPRESSION, StreamLayer.ENCRYPTION, StreamLayer.AUTHENTICATION));
        String sent = stream.send(new StreamPacket(READING)).getPayload();
        assertFalse(sent.contains("meter"));
        assertEquals(READING, stream.receive(new StreamPacket(sent)).getPayload());
    }

    @Test
    void layersCanBeReorderedOrOmitted() {
        for (List<StreamLayer> layers : List.of(List.<StreamLayer>of(),
                List.of(StreamLayer.AUTHENTICATION, StreamLayer.COMPRESSION), List.of(StreamLayer.ENCRYPTION))) {
            DataStream stream = factory.build(layers);
            String sent = stream.send(new StreamPacket(READING)).getPayload();
            assertEquals(READING, stream.receive(new StreamPacket(sent)).getPayload());
        }
    }

    @Test
    void tamperingIsDetectedWhenAuthenticated() {
        DataStream stream = factory.build(List.of(StreamLayer.AUTHENTICATION));
        String sent = stream.send(new StreamPacket(READING)).getPayload();
        String tampered = "X" + sent.substring(1);
        assertThrows(StreamSecurityException.class, () -> stream.receive(new StreamPacket(tampered)));
    }
}
