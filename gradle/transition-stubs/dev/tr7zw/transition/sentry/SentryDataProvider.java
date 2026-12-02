package dev.tr7zw.transition.sentry;

import java.util.Collection;

public interface SentryDataProvider {

    boolean userConsentedToCrashReports();

    String getMinecraftVersion();

    String getModloader();

    Collection<String> getLoadedMods();

    String getModVersion();

    String getLevelType();

    boolean hasPlayer();

    String getScreen();

}
