package com.edensilvestre.maganimedia.rss;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure native Android XML parser for Blogger RSS 2.0 (?alt=rss) and Atom feeds.
 * Requires no Blogger API v3 key.
 */
public class BloggerRssParser {

    private static final int MAX_SUMMARY_LENGTH = 140;

    public static List<Post> parsePosts(InputStream inputStream) throws XmlPullParserException, IOException {
        List<Post> posts = new ArrayList<>();
        XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XmlPullParser parser = factory.newPullParser();
        parser.setInput(inputStream, "UTF-8");

        Post currentPost = null;
        boolean insideAuthorTag = false;
        String currentText = "";

        int eventType = parser.getEventType();
        while (eventType != XmlPullParser.END_DOCUMENT) {
            String tagName = parser.getName() != null ? parser.getName() : "";

            switch (eventType) {
                case XmlPullParser.START_TAG:
                    currentText = "";
                    if ("item".equalsIgnoreCase(tagName) || "entry".equalsIgnoreCase(tagName)) {
                        currentPost = new Post();
                    } else if (currentPost != null) {
                        if ("author".equalsIgnoreCase(tagName)) {
                            insideAuthorTag = true;
                        } else if ("thumbnail".equalsIgnoreCase(tagName)) {
                            String url = parser.getAttributeValue(null, "url");
                            if (isValidImageUrl(url) && !currentPost.hasImage()) {
                                currentPost.setImageUrl(normalizeImageUrl(url));
                            }
                        } else if ("enclosure".equalsIgnoreCase(tagName)) {
                            String type = parser.getAttributeValue(null, "type");
                            String url = parser.getAttributeValue(null, "url");
                            if ((type == null || type.startsWith("image")) && isValidImageUrl(url) && !currentPost.hasImage()) {
                                currentPost.setImageUrl(normalizeImageUrl(url));
                            }
                        } else if ("category".equalsIgnoreCase(tagName)) {
                            // Atom style: <category term="ANIME" />
                            String term = parser.getAttributeValue(null, "term");
                            if (term != null && !term.trim().isEmpty()) {
                                currentPost.addCategory(term.trim());
                            }
                        } else if ("link".equalsIgnoreCase(tagName)) {
                            // Atom style: <link rel="alternate" type="text/html" href="..." />
                            String rel = parser.getAttributeValue(null, "rel");
                            String href = parser.getAttributeValue(null, "href");
                            if (href != null && ("alternate".equalsIgnoreCase(rel) || rel == null)) {
                                currentPost.setLink(href.trim());
                            }
                        }
                    }
                    break;

                case XmlPullParser.TEXT:
                    currentText += parser.getText();
                    break;

                case XmlPullParser.END_TAG:
                    String trimmed = currentText != null ? currentText.trim() : "";
                    if (currentPost != null) {
                        if ("item".equalsIgnoreCase(tagName) || "entry".equalsIgnoreCase(tagName)) {
                            finalizePost(currentPost);
                            posts.add(currentPost);
                            currentPost = null;
                        } else if ("guid".equalsIgnoreCase(tagName) || "id".equalsIgnoreCase(tagName)) {
                            if (currentPost.getId().isEmpty()) {
                                currentPost.setId(trimmed);
                            }
                        } else if ("title".equalsIgnoreCase(tagName)) {
                            if (currentPost.getTitle().isEmpty()) {
                                currentPost.setTitle(Jsoup.parse(trimmed).text());
                            }
                        } else if ("description".equalsIgnoreCase(tagName) || "content".equalsIgnoreCase(tagName)) {
                            currentPost.setContentHtml(currentText);
                        } else if ("summary".equalsIgnoreCase(tagName)) {
                            if (currentPost.getContentHtml().isEmpty()) {
                                currentPost.setContentHtml(currentText);
                            }
                        } else if ("link".equalsIgnoreCase(tagName)) {
                            if (!trimmed.isEmpty()) {
                                currentPost.setLink(trimmed);
                            }
                        } else if ("category".equalsIgnoreCase(tagName)) {
                            // RSS style: <category>ANIME</category>
                            if (!trimmed.isEmpty()) {
                                currentPost.addCategory(trimmed);
                            }
                        } else if ("pubDate".equalsIgnoreCase(tagName) || "published".equalsIgnoreCase(tagName)) {
                            currentPost.setPublishedRaw(trimmed);
                            currentPost.setPublishedFormatted(formatDate(trimmed));
                        } else if ("updated".equalsIgnoreCase(tagName)) {
                            if (currentPost.getPublishedRaw().isEmpty()) {
                                currentPost.setPublishedRaw(trimmed);
                                currentPost.setPublishedFormatted(formatDate(trimmed));
                            }
                        } else if ("total".equalsIgnoreCase(tagName)) {
                            try {
                                currentPost.setCommentCount(Integer.parseInt(trimmed));
                            } catch (NumberFormatException ignored) {
                            }
                        } else if ("name".equalsIgnoreCase(tagName) && insideAuthorTag) {
                            if (!trimmed.isEmpty()) {
                                currentPost.setAuthor(cleanAuthor(trimmed));
                            }
                        } else if ("author".equalsIgnoreCase(tagName)) {
                            if (!trimmed.isEmpty() && currentPost.getAuthor().isEmpty()) {
                                currentPost.setAuthor(cleanAuthor(trimmed));
                            }
                            insideAuthorTag = false;
                        }
                    }
                    currentText = "";
                    break;
            }

            eventType = parser.next();
        }

        return posts;
    }

    public static List<Comment> parseComments(InputStream inputStream) throws XmlPullParserException, IOException {
        List<Comment> comments = new ArrayList<>();
        XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XmlPullParser parser = factory.newPullParser();
        parser.setInput(inputStream, "UTF-8");

        Comment current = null;
        boolean insideAuthorTag = false;
        String currentText = "";

        int eventType = parser.getEventType();
        while (eventType != XmlPullParser.END_DOCUMENT) {
            String tagName = parser.getName() != null ? parser.getName() : "";

            switch (eventType) {
                case XmlPullParser.START_TAG:
                    currentText = "";
                    if ("item".equalsIgnoreCase(tagName) || "entry".equalsIgnoreCase(tagName)) {
                        current = new Comment();
                    } else if (current != null && "author".equalsIgnoreCase(tagName)) {
                        insideAuthorTag = true;
                    } else if (current != null && "link".equalsIgnoreCase(tagName)) {
                        String rel = parser.getAttributeValue(null, "rel");
                        String href = parser.getAttributeValue(null, "href");
                        if (href != null && ("alternate".equalsIgnoreCase(rel) || rel == null)) {
                            current.setLink(href.trim());
                        }
                    }
                    break;

                case XmlPullParser.TEXT:
                    currentText += parser.getText();
                    break;

                case XmlPullParser.END_TAG:
                    String trimmed = currentText != null ? currentText.trim() : "";
                    if (current != null) {
                        if ("item".equalsIgnoreCase(tagName) || "entry".equalsIgnoreCase(tagName)) {
                            if (!current.getContent().isEmpty()) {
                                comments.add(current);
                            }
                            current = null;
                        } else if ("description".equalsIgnoreCase(tagName) || "content".equalsIgnoreCase(tagName)) {
                            String clean = Jsoup.parse(currentText).text().trim();
                            current.setContent(truncate(clean, 180));
                        } else if ("pubDate".equalsIgnoreCase(tagName) || "published".equalsIgnoreCase(tagName)) {
                            current.setPublishedFormatted(formatDate(trimmed));
                        } else if ("link".equalsIgnoreCase(tagName) && !trimmed.isEmpty()) {
                            current.setLink(trimmed);
                        } else if ("name".equalsIgnoreCase(tagName) && insideAuthorTag) {
                            current.setAuthor(cleanAuthor(trimmed));
                        } else if ("author".equalsIgnoreCase(tagName)) {
                            if (!trimmed.isEmpty() && current.getAuthor().isEmpty()) {
                                current.setAuthor(cleanAuthor(trimmed));
                            }
                            insideAuthorTag = false;
                        }
                    }
                    currentText = "";
                    break;
            }

            eventType = parser.next();
        }
        return comments;
    }

    private static void finalizePost(Post post) {
        String html = post.getContentHtml();
        if (html != null && !html.isEmpty()) {
            Document doc = Jsoup.parse(html);

            if (!post.hasImage()) {
                for (Element img : doc.select("img")) {
                    String src = img.attr("src");
                    if (isValidImageUrl(src)) {
                        post.setImageUrl(normalizeImageUrl(src));
                        break;
                    }
                }
            }

            String text = doc.text().replace('\u00A0', ' ').trim();
            if (text.isEmpty()) {
                text = post.getTitle();
            }
            post.setSummary(truncate(text, MAX_SUMMARY_LENGTH));
        } else {
            post.setSummary(post.getTitle());
        }

        if (post.getAuthor().isEmpty()) {
            post.setAuthor("Maganimedia");
        }
    }

    private static boolean isValidImageUrl(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase(Locale.ROOT);
        if (u.isEmpty() || u.startsWith("data:")) return false;
        // Skip tiny Blogger tracking pixels
        if (u.contains("blogger.com/img/b16-") || u.contains("1x1")) return false;
        return u.startsWith("http://") || u.startsWith("https://") || u.startsWith("//");
    }

    public static String normalizeImageUrl(String rawUrl) {
        String url = rawUrl.trim();
        if (url.startsWith("//")) {
            url = "https:" + url;
        }
        if (url.startsWith("http://")) {
            url = "https://" + url.substring(7);
        }
        // Upgrade tiny Blogger thumbnails so cards look sharp on mobile
        if (url.contains("bp.blogspot.com") || url.contains("blogger.googleusercontent.com")) {
            url = url.replaceAll("/s72-c/", "/s640/")
                    .replaceAll("/s72-w\\d+-h\\d+-c/", "/s640/")
                    .replaceAll("/s160-c/", "/s640/")
                    .replaceAll("/s220/", "/s640/")
                    .replaceAll("/s320/", "/s640/");
        }
        return url;
    }

    private static String cleanAuthor(String raw) {
        // Blogger RSS formats author as: "noreply@blogger.com (EAlbertoSilvestre)"
        int start = raw.indexOf('(');
        int end = raw.lastIndexOf(')');
        if (start >= 0 && end > start) {
            return raw.substring(start + 1, end).trim();
        }
        return raw.trim();
    }

    private static String formatDate(String rawDate) {
        if (rawDate == null || rawDate.isEmpty()) return "";
        String[] patterns = {
                "EEE, dd MMM yyyy HH:mm:ss Z",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
        };
        SimpleDateFormat outFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        for (String pattern : patterns) {
            try {
                SimpleDateFormat inFormat = new SimpleDateFormat(pattern, Locale.ENGLISH);
                Date parsed = inFormat.parse(rawDate);
                if (parsed != null) {
                    return outFormat.format(parsed);
                }
            } catch (ParseException ignored) {
            }
        }
        return rawDate;
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) return "";
        String cleaned = text.replaceAll("\\s+", " ").trim();
        if (cleaned.length() <= maxLen) return cleaned;
        int cut = cleaned.lastIndexOf(' ', maxLen);
        if (cut <= maxLen / 2) cut = maxLen;
        return cleaned.substring(0, cut).trim() + "...";
    }
}
