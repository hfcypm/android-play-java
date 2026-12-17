package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class Article {
    public final long id;
    @NonNull public final String title;
    @NonNull public final String author;
    @NonNull public final String chapter;
    @NonNull public final String time;
    @NonNull public final String desc;
    @NonNull public final String link;
    public final boolean collect;

    public Article(
        long id,
        @NonNull String title,
        @NonNull String author,
        @NonNull String chapter,
        @NonNull String time,
        @NonNull String desc,
        @NonNull String link,
        boolean collect
    ) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.chapter = chapter;
        this.time = time;
        this.desc = desc;
        this.link = link;
        this.collect = collect;
    }

    public Article(long id, @NonNull String title, @NonNull String author, @NonNull String chapter,
                   @NonNull String time, @NonNull String desc, @NonNull String link) {
        this(id, title, author, chapter, time, desc, link, false);
    }

    @NonNull public Article withCollect(boolean collect) {
        return new Article(id, title, author, chapter, time, desc, link, collect);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Article that)) return false;
        return id == that.id && Objects.equals(title, that.title) && Objects.equals(author, that.author) && Objects.equals(chapter, that.chapter) && Objects.equals(time, that.time) && Objects.equals(desc, that.desc) && Objects.equals(link, that.link) && collect == that.collect;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, author, chapter, time, desc, link, collect);
    }

    @NonNull
    @Override
    public String toString() {
        return "Article(" + "id=" + id + ", " + "title=" + title + ", " + "author=" + author + ", " + "chapter=" + chapter + ", " + "time=" + time + ", " + "desc=" + desc + ", " + "link=" + link + ", " + "collect=" + collect + ")";
    }
}
