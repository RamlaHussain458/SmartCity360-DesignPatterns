package com.urbantech.smartcity360.decorator.pattern;

import java.nio.charset.StandardCharsets;

/** Concrete component: the plain, unprotected energy meter stream. */
public class BaseMeterStream implements DataStream {

    @Override
    public StreamPacket send(StreamPacket packet) {
        int bytes = packet.getPayload().getBytes(StandardCharsets.UTF_8).length;
        packet.log("METER: captured raw reading (" + bytes + " bytes)");
        return packet;
    }

    @Override
    public StreamPacket receive(StreamPacket packet) {
        packet.log("METER: delivered plain reading to the platform");
        return packet;
    }

    @Override
    public String describe() {
        return "MeterStream";
    }
}
