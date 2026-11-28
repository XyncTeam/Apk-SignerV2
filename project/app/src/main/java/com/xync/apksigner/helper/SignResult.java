package com.xync.apksigner.helper;

import java.io.File;
import java.util.Collections;
import java.util.List;

public final class SignResult {

    public final boolean success;
    public final File outputApk;
    public final File v4IdsigFile;
    public final List<String> schemesUsed;
    public final String errorMessage;
    public final long durationMs;

    private SignResult(boolean ok, File out, File idsig, List<String> schemes,
                       String err, long ms) {
        this.success = ok;
        this.outputApk = out;
        this.v4IdsigFile = idsig;
        this.schemesUsed = schemes;
        this.errorMessage = err;
        this.durationMs = ms;
    }

    public static SignResult ok(File out, File idsig, List<String> schemes, long ms) {
        return new SignResult(true, out, idsig, schemes, null, ms);
    }

    public static SignResult fail(File out, String err, long ms) {
        return new SignResult(false, out, null, Collections.emptyList(), err, ms);
    }

    @Override
    public String toString() {
        return success
                ? "OK " + outputApk.getName() + " [" + schemesUsed + "] " + durationMs + "ms"
                : "FAIL " + errorMessage;
    }
}
