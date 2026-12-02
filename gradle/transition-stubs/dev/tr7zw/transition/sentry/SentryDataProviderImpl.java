package dev.tr7zw.transition.sentry;

import java.util.Collection;
import java.util.List;

public class SentryDataProviderImpl implements SentryDataProvider {

    public SentryDataProviderImpl() {
    }

    @Override
    public boolean userConsentedToCrashReports() {
        return false;
    }

    @Override
    public String getMinecraftVersion() {
        return "";
    }

    @Override
    public String getModloader() {
        return "";
    }

    @Override
    public Collection<String> getLoadedMods() {
        return List.of();
    }

    @Override
    public String getModVersion() {
        return "";
    }

    @Override
    public String getLevelType() {
        return "";
    }

    @Override
    public boolean hasPlayer() {
        return false;
    }

    @Override
    public String getScreen() {
        return "";
    }

}
