package com.urbantech.smartcity360.decorator.pattern;

import java.util.ArrayList;
import java.util.List;

/** Mutable message travelling through the stream pipeline, with an audit trace of each layer. */
public class StreamPacket {
    private String payload;
    private final List<String> trace = new ArrayList<>();

    public StreamPacket(String payload) {
        this.payload = payload;
    }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public List<String> getTrace() { return trace; }
    public void log(String entry) { trace.add(entry); }
}
