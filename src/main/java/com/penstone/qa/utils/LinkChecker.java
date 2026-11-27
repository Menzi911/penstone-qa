package com.penstone.qa.utils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Checks URLs over plain HTTP, one at a time (no load on the live site). HEAD first, then GET for servers
 * that don't answer HEAD properly.
 */
public final class LinkChecker {

    private static final Logger LOG = LoggerFactory.getLogger(LinkChecker.class);
    private static final String USER_AGENT = "penstone-qa-link-check/1.0";

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public record Result(String url, int status, String error) {
        public boolean ok() {
            return error == null && status >= 200 && status < 400;
        }

        @Override
        public String toString() {
            return url + " -> " + (error != null ? error : String.valueOf(status));
        }
    }

    public List<Result> check(Collection<String> urls) {
        List<Result> results = new ArrayList<>();
        for (String url : urls) {
            Result r = check(url);
            LOG.debug("{}", r);
            results.add(r);
        }
        return results;
    }

    public Result check(String url) {
        try {
            int status = send(url, "HEAD");
            if (status == 405 || status == 403 || status == 501) {
                status = send(url, "GET");
            }
            return new Result(url, status, null);
        } catch (IOException e) {
            return new Result(url, -1, e.getClass().getSimpleName() + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(url, -1, "interrupted");
        }
    }

    private int send(String url, String method) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", USER_AGENT)
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
