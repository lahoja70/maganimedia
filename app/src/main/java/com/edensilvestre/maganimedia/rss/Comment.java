package com.edensilvestre.maganimedia.rss;

import java.io.Serializable;

public class Comment implements Serializable {
    private static final long serialVersionUID = 1L;

    private String author = "";
    private String content = "";
    private String publishedFormatted = "";
    private String link = "";

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author != null ? author : "";
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
    }

    public String getPublishedFormatted() {
        return publishedFormatted;
    }

    public void setPublishedFormatted(String publishedFormatted) {
        this.publishedFormatted = publishedFormatted != null ? publishedFormatted : "";
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link != null ? link : "";
    }
}
