package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class Banner {
    public final long id;
    @NonNull public final String title;
    @NonNull public final String imageUrl;
    @NonNull public final String link;

    public Banner(
        long id,
        @NonNull String title,
        @NonNull String imageUrl,
        @NonNull String link
    ) {
        this.id = id;
        this.title = title;
        this.imageUrl = imageUrl;
        this.link = link;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Banner that)) return false;
        return id == that.id && Objects.equals(title, that.title) && Objects.equals(imageUrl, that.imageUrl) && Objects.equals(link, that.link);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, imageUrl, link);
    }

    @NonNull
    @Override
    public String toString() {
        return "Banner(" + "id=" + id + ", " + "title=" + title + ", " + "imageUrl=" + imageUrl + ", " + "link=" + link + ")";
    }
}
