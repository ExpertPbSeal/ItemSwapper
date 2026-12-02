package dev.tr7zw.transition.sentry;

public class SentryInstance {

    public SentryInstance() {
    }

    public static void initialize(SentryDataProvider provider) {
    }

    public static boolean maybeReport(String message, String category, String context, Throwable throwable) {
        return false;
    }

    public static void forceFlush() {
    }

}
