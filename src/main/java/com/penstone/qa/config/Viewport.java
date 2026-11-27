package com.penstone.qa.config;

import java.util.Locale;

/** Browser viewport. {@code desktop} = 1440x900, {@code mobile} = 390x844 (iPhone 12-15), or any {@code WxH}. */
public record Viewport(String name, int width, int height) {

    public static final Viewport DESKTOP = new Viewport("desktop", 1440, 900);
    public static final Viewport MOBILE = new Viewport("mobile", 390, 844);

    /** Below this width the site swaps the header links for the menu button (see its CSS). */
    public static final int SITE_MENU_BREAKPOINT = 1000;

    public static Viewport parse(String value) {
        String v = value.trim().toLowerCase(Locale.ROOT);
        return switch (v) {
            case "desktop" -> DESKTOP;
            case "mobile" -> MOBILE;
            default -> {
                String[] parts = v.split("x");
                if (parts.length != 2) {
                    throw new IllegalArgumentException("viewport must be desktop, mobile or WxH, got: " + value);
                }
                yield new Viewport(v, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            }
        };
    }

    public boolean isMobile() {
        return width < SITE_MENU_BREAKPOINT;
    }

    @Override
    public String toString() {
        return name + " (" + width + "x" + height + ")";
    }
}
