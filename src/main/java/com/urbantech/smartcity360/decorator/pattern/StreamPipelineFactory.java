package com.urbantech.smartcity360.decorator.pattern;

import java.util.List;

/** Assembles a decorator chain from an ordered list of layers (first layer is applied first when sending). */
public class StreamPipelineFactory {

    private final String secret;

    public StreamPipelineFactory(String secret) {
        this.secret = secret;
    }

    public DataStream build(List<StreamLayer> layers) {
        DataStream stream = new BaseMeterStream();
        for (StreamLayer layer : layers) {
            stream = switch (layer) {
                case COMPRESSION -> new CompressionDecorator(stream);
                case ENCRYPTION -> new EncryptionDecorator(stream, secret);
                case AUTHENTICATION -> new AuthenticationDecorator(stream, secret);
            };
        }
        return stream;
    }
}
