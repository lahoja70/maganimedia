package com.edensilvestre.maganimedia.rss;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Post implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id = "";
    private String title = "";
    private String summary = "";
    private String contentHtml = "";
    private String imageUrl = "";
    private String publishedRaw = "";
    private String publishedFormatted = "";
    private String author = "";
    private String link = "";
    private int commentCount = 0;
    private List<String> categories = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title != null ? title : "";
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary != null ? summary : "";
    }

    public String getContentHtml() {
        return contentHtml;
    }

    public void setContentHtml(String contentHtml) {
        this.contentHtml = contentHtml != null ? contentHtml : "";
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl != null ? imageUrl : "";
    }

    public boolean hasImage() {
        return imageUrl != null && !imageUrl.trim().isEmpty();
    }

    public String getPublishedRaw() {
        return publishedRaw;
    }

    public void setPublishedRaw(String publishedRaw) {
        this.publishedRaw = publishedRaw != null ? publishedRaw : "";
    }

    public String getPublishedFormatted() {
        return publishedFormatted;
    }

    public void setPublishedFormatted(String publishedFormatted) {
        this.publishedFormatted = publishedFormatted != null ? publishedFormatted : "";
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author != null ? author : "";
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link != null ? link : "";
    }

    public int getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = Math.max(0, commentCount);
    }

    public List<String> getCategories() {
        return categories;
    }

    public void addCategory(String category) {
        if (category != null) {
            String trimmed = category.trim();
            if (!trimmed.isEmpty() && !categories.contains(trimmed)) {
                categories.add(trimmed);
            }
        }
    }

    public String getPrimaryCategory() {
        for (String cat : categories) {
            if (!cat.equalsIgnoreCase("Maganimedia") && !cat.equalsIgnoreCase("Online")) {
                return cat;
            }
        }
        return categories.isEmpty() ? "" : categories.get(0);
    }
}
