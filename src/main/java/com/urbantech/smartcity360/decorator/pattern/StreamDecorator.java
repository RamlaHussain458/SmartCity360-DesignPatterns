package com.urbantech.smartcity360.decorator.pattern;

/**
 * Abstract decorator. Holds the wrapped stream and delegates to it; subclasses add one security concern.
 * Sending applies layers innermost first; receiving undoes them outermost first.
 */
public abstract class StreamDecorator implements DataStream {

    protected final DataStream inner;

    protected StreamDecorator(DataStream inner) {
        this.inner = inner;
    }

    @Override
    public final StreamPacket send(StreamPacket packet) {
        return applyOutbound(inner.send(packet));
    }

    @Override
    public final StreamPacket receive(StreamPacket packet) {
        return inner.receive(applyInbound(packet));
    }

    @Override
    public String describe() {
        return inner.describe() + " -> " + layerName();
    }

    protected abstract String layerName();

    protected abstract StreamPacket applyOutbound(StreamPacket packet);

    protected abstract StreamPacket applyInbound(StreamPacket packet);
}
