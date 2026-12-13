package org.libreoffice.kit;

import android.content.res.AssetManager;
import androidx.annotation.Keep;
import java.nio.ByteBuffer;

/** JNI entry points exported by the pinned LibreOffice Android library. */
@Keep
public final class LibreOfficeKit {
    private static final String[] LIBRARIES = {
        "nspr4", "plds4", "plc4", "nssutil3", "freebl3", "sqlite3", "softokn3",
        "nss3", "nssckbi", "nssdbm3", "smime3", "ssl3", "c++_shared", "lo-native-code"
    };

    private LibreOfficeKit() {}

    public static void load() {
        for (String library : LIBRARIES) {
            System.loadLibrary(library);
        }
    }

    public static native boolean initializeNative(
        String dataDir, String cacheDir, String apkFile, AssetManager assets
    );

    public static native ByteBuffer getLibreOfficeKitHandle();
}
