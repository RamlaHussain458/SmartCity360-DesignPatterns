package com.urbantech.smartcity360.decorator.pattern;


public interface DataStream {

    StreamPacket send(StreamPacket packet);

    StreamPacket receive(StreamPacket packet);

    String describe();
}
