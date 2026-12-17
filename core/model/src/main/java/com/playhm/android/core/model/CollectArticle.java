package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class CollectArticle {
    public final long id;
    @NonNull public final String title;
    @NonNull public final String author;
    @NonNull public final String chapter;
    @NonNull public final String time;
    @NonNull public final String desc;
    @NonNull public final String link;
    public final long originId;

    public CollectArticle(
        long id,
        @NonNull String title,
        @NonNull String author,
        @NonNull String chapter,
        @NonNull String time,
        @NonNull String desc,
        @NonNull String link,
        long originId
    ) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.chapter = chapter;
        this.time = time;
        this.desc = desc;
        this.link = link;
        this.originId = originId;
    }

    @NonNull public Article toArticle() {
        return new Article(id, title, author, chapter, time, desc, link, false);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CollectArticle that)) return false;
        return id == that.id && Objects.equals(title, that.title) && Objects.equals(author, that.author) && Objects.equals(chapter, that.chapter) && Objects.equals(time, that.time) && Objects.equals(desc, that.desc) && Objects.equals(link, that.link) && originId == that.originId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, author, chapter, time, desc, link, originId);
    }

    @NonNull
    @Override
    public String toString() {
        return "CollectArticle(" + "id=" + id + ", " + "title=" + title + ", " + "author=" + author + ", " + "chapter=" + chapter + ", " + "time=" + time + ", " + "desc=" + desc + ", " + "link=" + link + ", " + "originId=" + originId + ")";
    }
}
