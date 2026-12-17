package com.playhm.android.core.network.mapper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.dto.WanDtos;
import java.util.ArrayList;
import java.util.List;

public final class WanMappers {
    public static final String ANONYMOUS_AUTHOR = "匿名作者";
    private WanMappers() { }

    private static String resolveAuthor(String author, String shareUser) {
        String a = WanDtos.s(author);
        if (!a.isEmpty()) return a;
        String su = WanDtos.s(shareUser);
        if (!su.isEmpty()) return su;
        return ANONYMOUS_AUTHOR;
    }

    private static String resolveChapter(String superChapter, String chapter) {
        String sc = WanDtos.s(superChapter);
        String c = WanDtos.s(chapter);
        if (!sc.isEmpty() && !c.isEmpty()) return sc + "/" + c;
        return !sc.isEmpty() ? sc : c;
    }

    @NonNull public static Article toDomain(@NonNull WanDtos.ArticleDto d) {
        return new Article(
            d.id != null ? d.id : 0L,
            WanHtmlTextCleaner.clean(WanDtos.s(d.title)),
            resolveAuthor(d.author, d.shareUser),
            resolveChapter(d.superChapterName, d.chapterName),
            WanDtos.s(d.niceDate),
            WanHtmlTextCleaner.clean(WanDtos.s(d.desc)),
            WanDtos.s(d.link),
            d.collect
        );
    }

    @NonNull public static CollectArticle toDomain(@NonNull WanDtos.CollectArticleDto d) {
        return new CollectArticle(
            d.id != null ? d.id : 0L,
            WanHtmlTextCleaner.clean(WanDtos.s(d.title)),
            resolveAuthor(d.author, d.shareUser),
            resolveChapter(d.superChapterName, d.chapterName),
            WanDtos.s(d.niceDate),
            WanHtmlTextCleaner.clean(WanDtos.s(d.desc)),
            WanDtos.s(d.link),
            d.originId > 0L ? d.originId : -1L
        );
    }

    @NonNull public static Banner toDomain(@NonNull WanDtos.BannerDto d) {
        return new Banner(d.id != null ? d.id : 0L, WanHtmlTextCleaner.clean(WanDtos.s(d.title)),
            WanDtos.s(d.imagePath), WanDtos.s(d.url));
    }

    @NonNull public static ProjectTab toDomain(@NonNull WanDtos.ProjectTabDto d) {
        return new ProjectTab(d.id != null ? d.id : 0L, WanHtmlTextCleaner.clean(WanDtos.s(d.name)));
    }

    @NonNull public static ProjectItem toDomain(@NonNull WanDtos.ProjectDto d) {
        return new ProjectItem(
            d.id != null ? d.id : 0L,
            WanHtmlTextCleaner.clean(WanDtos.s(d.title)),
            WanHtmlTextCleaner.clean(WanDtos.s(d.desc)),
            WanDtos.s(d.envelopePic),
            resolveAuthor(d.author, d.shareUser),
            WanDtos.s(d.niceDate),
            WanDtos.s(d.link)
        );
    }

    @NonNull public static TreeChapter toDomain(@NonNull WanDtos.TreeDto d) {
        List<TreeSection> sections = new ArrayList<>();
        for (WanDtos.TreeDto child : WanDtos.l(d.children)) {
            sections.add(new TreeSection(child.id != null ? child.id : 0L, WanHtmlTextCleaner.clean(WanDtos.s(child.name))));
        }
        return new TreeChapter(d.id != null ? d.id : 0L, WanHtmlTextCleaner.clean(WanDtos.s(d.name)), sections);
    }

    @NonNull public static WxChapter toDomain(@NonNull WanDtos.WxChapterDto d) {
        return new WxChapter(d.id != null ? d.id : 0L, WanHtmlTextCleaner.clean(WanDtos.s(d.name)));
    }

    @NonNull public static User toDomain(@NonNull WanDtos.UserDto d, @Nullable WanDtos.CoinInfoDto coinInfo) {
        return new User(
            d.id != null ? d.id : 0L,
            WanDtos.s(d.username),
            WanDtos.s(d.nickname),
            WanDtos.s(d.email),
            WanDtos.s(d.icon),
            coinInfo != null ? coinInfo.coinCount : d.coinCount,
            coinInfo != null ? coinInfo.level : 0,
            coinInfo != null ? coinInfo.rank : 0
        );
    }

    @NonNull public static CoinRecord toDomain(@NonNull WanDtos.CoinRecordDto d) {
        return new CoinRecord(d.id, d.coinCount, d.date, WanDtos.s(d.desc), WanDtos.s(d.reason));
    }

    @NonNull public static CoinRankEntry toDomain(@NonNull WanDtos.CoinRankEntryDto d) {
        return new CoinRankEntry(d.userId, WanDtos.s(d.username), WanDtos.s(d.nickname), d.rank, d.coinCount, d.level);
    }
}
