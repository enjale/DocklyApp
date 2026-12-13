package org.libreoffice.kit;

import androidx.annotation.Keep;
import java.nio.ByteBuffer;

/** An open native document. Its caller owns and releases the handle. */
@Keep
public final class Document implements AutoCloseable {
    private final ByteBuffer handle;

    Document(ByteBuffer handle) {
        this.handle = handle;
    }

    public native int saveAs(String url, String format, String options);
    private native void destroy();

    @Override
    public void close() {
        destroy();
    }
}
