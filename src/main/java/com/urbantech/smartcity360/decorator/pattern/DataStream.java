package com.urbantech.smartcity360.decorator.pattern;

/** Component interface: the contract shared by the core stream and every decorator. */
public interface DataStream {
    /** Prepares a packet for transmission from the meter. */
    StreamPacket send(StreamPacket packet);

    /** Reverses {@link #send} at the receiving end (layers are undone outermost first). */
    StreamPacket receive(StreamPacket packet);

    String describe();
}
