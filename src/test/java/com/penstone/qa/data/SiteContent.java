package com.penstone.qa.data;

import java.util.List;

import com.penstone.qa.utils.JsonData;

/**
 * Expected site content, from {@code testdata/site-content.json}. When the site's copy changes, update the
 * JSON, not the tests.
 */
public record SiteContent(
        String title,
        String heroHeadline,
        List<String> heroNotifications,
        List<Link> nav,
        Link headerCta,
        List<Business> businesses,
        List<ServicePart> serviceParts,
        List<String> serviceCatalogue,
        List<Step> steps,
        List<String> team,
        List<String> faq,
        Contact contact,
        WhatsApp whatsapp,
        Chat chat) {

    private static final SiteContent INSTANCE = JsonData.read("testdata/site-content.json", SiteContent.class);

    public static SiteContent get() {
        return INSTANCE;
    }

    public record Link(String text, String target) {
    }

    public record Business(String key, String label, List<Moment> moments) {
        @Override
        public String toString() {
            return label;
        }
    }

    public record Moment(String time, String kind, String heading) {
    }

    public record ServicePart(String id, String indexText, String heading, int bulletCount) {
    }

    public record Step(String number, String heading) {
    }

    public record Contact(List<NeedOption> needOptions, Errors errors, List<String> invalidPhones,
                          List<String> validPhones) {
    }

    public record NeedOption(String value, String label) {
    }

    public record Errors(String name, String business, String phoneEmpty, String phoneFormat, String need) {
    }

    public record WhatsApp(String number, String display) {
    }

    public record Chat(String panelLabel, String placeholder, int maxLength, int chipCount) {
    }
}
