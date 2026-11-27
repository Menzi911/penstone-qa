package com.penstone.qa.driver;

import org.openqa.selenium.bidi.log.LogLevel;

/** A browser console entry or an uncaught JavaScript exception. */
public record ConsoleMessage(String source, Level level, String text) {

    public enum Level {
        DEBUG, INFO, WARNING, SEVERE;

        static Level from(LogLevel bidi) {
            if (bidi == null) {
                return INFO;
            }
            return switch (bidi) {
                case ERROR -> SEVERE;
                case WARNING -> WARNING;
                case DEBUG -> DEBUG;
                default -> INFO;
            };
        }
    }

    public boolean isSevere() {
        return level == Level.SEVERE;
    }

    @Override
    public String toString() {
        return "[" + level + "] " + source + ": " + text;
    }
}
