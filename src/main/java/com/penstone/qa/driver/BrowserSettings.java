package com.penstone.qa.driver;

import com.penstone.qa.config.Config;
import com.penstone.qa.config.Viewport;

/** Everything needed to start one browser. */
public record BrowserSettings(BrowserType browser, boolean headless, Viewport viewport,
                              boolean reducedMotion, boolean blockLiveChat) {

    /** Settings from {@link Config}, with optional per-suite overrides (null = use config). */
    public static BrowserSettings from(String browserOverride, String viewportOverride) {
        String browser = browserOverride != null ? browserOverride : Config.browser();
        String viewport = viewportOverride != null ? viewportOverride : Config.viewport();
        return new BrowserSettings(BrowserType.from(browser), Config.headless(), Viewport.parse(viewport),
                Config.reducedMotion(), !Config.allowLive());
    }
}
