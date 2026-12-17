package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class ProjectItem {
    public final long id;
    @NonNull public final String title;
    @NonNull public final String desc;
    @NonNull public final String cover;
    @NonNull public final String author;
    @NonNull public final String time;
    @NonNull public final String link;

    public ProjectItem(
        long id,
        @NonNull String title,
        @NonNull String desc,
        @NonNull String cover,
        @NonNull String author,
        @NonNull String time,
        @NonNull String link
    ) {
        this.id = id;
        this.title = title;
        this.desc = desc;
        this.cover = cover;
        this.author = author;
        this.time = time;
        this.link = link;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProjectItem that)) return false;
        return id == that.id && Objects.equals(title, that.title) && Objects.equals(desc, that.desc) && Objects.equals(cover, that.cover) && Objects.equals(author, that.author) && Objects.equals(time, that.time) && Objects.equals(link, that.link);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, desc, cover, author, time, link);
    }

    @NonNull
    @Override
    public String toString() {
        return "ProjectItem(" + "id=" + id + ", " + "title=" + title + ", " + "desc=" + desc + ", " + "cover=" + cover + ", " + "author=" + author + ", " + "time=" + time + ", " + "link=" + link + ")";
    }
}
