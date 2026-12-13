package org.libreoffice.kit;

import androidx.annotation.Keep;
import java.nio.ByteBuffer;

/** LibreOfficeKit session used by the conversion process. */
@Keep
public final class Office {
    private final ByteBuffer handle;

    public Office(ByteBuffer handle) {
        this.handle = handle;
        bindMessageCallback();
    }

    private native void bindMessageCallback();
    private native ByteBuffer documentLoadNative(String url);

    public Document open(String url) {
        ByteBuffer document = documentLoadNative(url);
        return document == null || document.capacity() == 0 ? null : new Document(document);
    }

    private void messageRetrievedLOKit(int signal, String payload) {
        // Conversion has no interactive callback features enabled.
    }
}
