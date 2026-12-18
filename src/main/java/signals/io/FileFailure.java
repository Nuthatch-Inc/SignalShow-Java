package signals.io;

/** Translate an allocation failure already reported by a file worker. */
public final class FileFailure {
    private static final String READ_MEMORY = "SignalShow needs more memory. Open a smaller file or close unused signals you have saved and try again.";
    private static final String WRITE_MEMORY = "SignalShow needs more memory to write this file. Close unused signals you have saved and try again.";

    private FileFailure() {}

    public static String reading(Throwable failure, String fallback) {
        return outOfMemory(failure) ? READ_MEMORY : fallback;
    }

    public static String writing(Throwable failure, String fallback) {
        return outOfMemory(failure) ? WRITE_MEMORY : fallback;
    }

    private static boolean outOfMemory(Throwable failure) {
        // Project constructors and codecs can wrap the original exception.
        for (Throwable cause=failure; cause!=null; cause=cause.getCause())
            if (cause instanceof OutOfMemoryError) return true;
        return false;
    }
}
