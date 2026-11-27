package com.penstone.qa.base;

import java.util.Set;

/** TestNG group names. */
public final class Groups {

    public static final String SMOKE = "smoke";
    public static final String REGRESSION = "regression";
    /** Needs a phone-sized viewport. */
    public static final String MOBILE = "mobile";
    /** Completes the contact form. Excluded by default; runs only with -Plive. */
    public static final String SUBMITS_DATA = "submits-data";
    /** Sends a real, paid message to the AI chat. Excluded by default; runs only with -Plive. */
    public static final String CHAT_LIVE = "chat-live";

    public static final Set<String> LIVE = Set.of(SUBMITS_DATA, CHAT_LIVE);

    private Groups() {
    }
}
