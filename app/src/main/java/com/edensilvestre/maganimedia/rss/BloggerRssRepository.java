package com.edensilvestre.maganimedia.rss;

import android.os.Handler;
import android.os.Looper;

import com.edensilvestre.maganimedia.utils.Config;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BloggerRssRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final int TIMEOUT_MS = 12000;

    // Simple in-memory cache of the latest full feed for sidebar categories & popular posts
    private static List<Post> cachedAllPosts = null;

    public static List<Post> getCachedAllPosts() {
        return cachedAllPosts;
    }

    public static Map<String, Integer> computeCategoryCounts(List<Post> posts) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (posts == null) return counts;
        for (Post post : posts) {
            for (String cat : post.getCategories()) {
                if (cat.equalsIgnoreCase("Maganimedia") || cat.equalsIgnoreCase("Online")) {
                    continue;
                }
                Integer prev = counts.get(cat);
                counts.put(cat, prev == null ? 1 : prev + 1);
            }
        }
        return counts;
    }

    public static void fetchPosts(String label, String searchQuery, int startIndex, int maxResults,
                                  Callback<List<Post>> callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String urlString = buildPostsFeedUrl(label, searchQuery, startIndex, maxResults, "rss");
                conn = openConnection(urlString);
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new Exception("HTTP " + code);
                }
                try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                    List<Post> posts = BloggerRssParser.parsePosts(is);
                    boolean isFullHome = (label == null || label.trim().isEmpty())
                            && (searchQuery == null || searchQuery.trim().isEmpty())
                            && startIndex <= 1;
                    if (isFullHome) {
                        cachedAllPosts = posts;
                    }
                    MAIN_HANDLER.post(() -> callback.onSuccess(posts));
                }
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Error de red";
                MAIN_HANDLER.post(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    /**
     * Fetches related posts using Blogger's RSS/Atom tag endpoint:
     *   /feeds/posts/default/-/{TAG}?alt=rss  (with Atom fallback if RSS fails)
     * Prioritizes specific tags (e.g. NARUTO, Manga, Peliculas) over generic ones (Maganimedia, Online),
     * removes duplicates and excludes the current post.
     */
    public static void fetchRelatedPosts(Post currentPost, int maxResults, Callback<List<Post>> callback) {
        EXECUTOR.execute(() -> {
            List<Post> related = new ArrayList<>();
            Set<String> seenIds = new LinkedHashSet<>();
            if (currentPost == null) {
                MAIN_HANDLER.post(() -> callback.onSuccess(related));
                return;
            }
            if (!currentPost.getId().isEmpty()) seenIds.add(currentPost.getId());
            if (!currentPost.getLink().isEmpty()) seenIds.add(currentPost.getLink());

            // Prioritize specific tags first (reverse-sorted / non-generic first)
            List<String> tags = getOrderedSpecificTags(currentPost.getCategories());

            for (String tag : tags) {
                if (related.size() >= maxResults) break;
                List<Post> fetched = fetchPostsByTagSync(tag, maxResults + 3, "rss");
                if (fetched.isEmpty()) {
                    // Fallback to Atom feed format if RSS returned nothing
                    fetched = fetchPostsByTagSync(tag, maxResults + 3, "atom");
                }
                for (Post candidate : fetched) {
                    if (related.size() >= maxResults) break;
                    String keyId = !candidate.getId().isEmpty() ? candidate.getId() : candidate.getLink();
                    String keyLink = candidate.getLink();
                    if (seenIds.contains(keyId) || (!keyLink.isEmpty() && seenIds.contains(keyLink))) {
                        continue;
                    }
                    seenIds.add(keyId);
                    if (!keyLink.isEmpty()) seenIds.add(keyLink);
                    related.add(candidate);
                }
            }

            // Fill remaining slots from in-memory cache if tags matched too few items
            if (related.isEmpty() && cachedAllPosts != null) {
                for (Post cached : cachedAllPosts) {
                    if (related.size() >= maxResults) break;
                    String keyId = !cached.getId().isEmpty() ? cached.getId() : cached.getLink();
                    String keyLink = cached.getLink();
                    if (seenIds.contains(keyId) || (!keyLink.isEmpty() && seenIds.contains(keyLink))) {
                        continue;
                    }
                    seenIds.add(keyId);
                    related.add(cached);
                }
            }

            MAIN_HANDLER.post(() -> callback.onSuccess(related));
        });
    }

    private static List<String> getOrderedSpecificTags(List<String> rawTags) {
        List<String> specific = new ArrayList<>();
        List<String> broad = new ArrayList<>();
        if (rawTags == null) return specific;
        for (String tag : rawTags) {
            if (tag == null) continue;
            String t = tag.trim();
            if (t.isEmpty() || t.equalsIgnoreCase("Maganimedia") || t.equalsIgnoreCase("Online")) {
                continue;
            }
            if (t.equalsIgnoreCase("ANIME") || t.equalsIgnoreCase("Destacados")) {
                broad.add(t);
            } else {
                specific.add(t);
            }
        }
        specific.addAll(broad);
        return specific;
    }

    private static List<Post> fetchPostsByTagSync(String tag, int maxResults, String format) {
        HttpURLConnection conn = null;
        try {
            String urlString = buildPostsFeedUrl(tag, "", 1, maxResults, format);
            conn = openConnection(urlString);
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return new ArrayList<>();
            }
            try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                return BloggerRssParser.parsePosts(is);
            }
        } catch (Exception ignored) {
            return new ArrayList<>();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static void fetchComments(Callback<List<Comment>> callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = openConnection(Config.RSS_COMMENTS_URL);
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new Exception("HTTP " + code);
                }
                try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                    List<Comment> comments = BloggerRssParser.parseComments(is);
                    MAIN_HANDLER.post(() -> callback.onSuccess(comments));
                }
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Error de red";
                MAIN_HANDLER.post(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private static String buildPostsFeedUrl(String label, String searchQuery, int startIndex, int maxResults, String format)
            throws Exception {
        StringBuilder sb = new StringBuilder(Config.RSS_POSTS_URL);
        if (label != null && !label.trim().isEmpty()) {
            sb.append("/-/").append(URLEncoder.encode(label.trim(), "UTF-8").replace("+", "%20"));
        }
        sb.append("?alt=").append(format != null && !format.isEmpty() ? format : "rss");
        if (maxResults > 0) {
            sb.append("&max-results=").append(maxResults);
        }
        if (startIndex > 1) {
            sb.append("&start-index=").append(startIndex);
        }
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            sb.append("&q=").append(URLEncoder.encode(searchQuery.trim(), "UTF-8"));
        }
        return sb.toString();
    }

    private static HttpURLConnection openConnection(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", "MaganimediaApp/1.0 (Android RSS Reader)");
        conn.setInstanceFollowRedirects(true);
        conn.connect();
        return conn;
    }
}
