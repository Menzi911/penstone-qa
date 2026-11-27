package com.penstone.qa.driver;

import java.util.Arrays;
import java.util.Locale;

public enum BrowserType {
    CHROME, FIREFOX, EDGE;

    public static BrowserType from(String name) {
        return Arrays.stream(values())
                .filter(b -> b.name().equalsIgnoreCase(name.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown browser '" + name + "'. Use chrome, firefox or edge."));
    }

    public boolean isChromium() {
        return this == CHROME || this == EDGE;
    }

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
