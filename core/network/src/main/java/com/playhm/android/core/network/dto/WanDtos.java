package com.playhm.android.core.network.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;
import java.util.Collections;
import java.util.List;

/**
 * Defensive DTO schemas matching {@code android-play/core/network/.../WanDtos.kt}.
 */
public final class WanDtos {
    private WanDtos() { }

    @NonNull public static String s(@Nullable String v) { return v == null ? "" : v; }
    @NonNull public static <T> List<T> l(@Nullable List<T> v) { return v == null ? Collections.emptyList() : v; }

    public static final class WanEnvelopeDto {
        public final int errorCode;
        @NonNull public final String errorMsg;
        @Nullable public final JsonElement data;
        public WanEnvelopeDto(int errorCode, @NonNull String errorMsg, @Nullable JsonElement data) {
            this.errorCode = errorCode; this.errorMsg = errorMsg; this.data = data;
        }
    }

    public static final class ArticleDto {
        public Long id;
        public String title;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String author = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String shareUser = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String superChapterName = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String chapterName = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String niceDate = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String desc = "";
        public String link;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean collect = false;
        public ArticleDto() { }
        public ArticleDto(long id, String title, String author, String shareUser, String superChapterName,
                          String chapterName, String niceDate, String desc, String link, boolean collect) {
            this.id = id; this.title = title; this.author = author; this.shareUser = shareUser;
            this.superChapterName = superChapterName; this.chapterName = chapterName;
            this.niceDate = niceDate; this.desc = desc; this.link = link; this.collect = collect;
        }
    }

    public static final class ArticlePageDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int curPage = 0;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean over = false;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int pageCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int total = 0;
        public List<ArticleDto> datas = Collections.emptyList();
        public ArticlePageDto() { }
    }

    public static final class CollectArticleDto {
        public Long id;
        public String title;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String author = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String shareUser = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String superChapterName = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String chapterName = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String niceDate = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String desc = "";
        public String link;
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long originId = -1L;
        public CollectArticleDto() { }
        public CollectArticleDto(long id, String title, String author, String shareUser, String superChapterName,
                                 String chapterName, String niceDate, String desc, String link, long originId) {
            this.id = id; this.title = title; this.author = author; this.shareUser = shareUser;
            this.superChapterName = superChapterName; this.chapterName = chapterName;
            this.niceDate = niceDate; this.desc = desc; this.link = link; this.originId = originId;
        }
    }

    public static final class CollectPageDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int curPage = 0;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean over = false;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int pageCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int total = 0;
        public List<CollectArticleDto> datas = Collections.emptyList();
        public CollectPageDto() { }
    }

    public static final class MySharePageDto {
        @Nullable public ArticlePageDto shareArticles;
        public MySharePageDto() { }
    }

    public static final class BannerDto {
        public Long id;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String title = "";
        public String imagePath = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String url = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String desc = "";
        public BannerDto() { }
    }

    public static final class ProjectTabDto {
        public Long id;
        public String name;
        public ProjectTabDto() { }
    }

    public static final class ProjectDto {
        public Long id;
        public String title;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String desc = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String envelopePic = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String author = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String shareUser = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String niceDate = "";
        public String link;
        public ProjectDto() { }
    }

    public static final class ProjectPageDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int curPage = 0;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean over = false;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int total = 0;
        public List<ProjectDto> datas = Collections.emptyList();
        public ProjectPageDto() { }
    }

    public static final class TreeDto {
        public Long id;
        public String name;
        @JsonAdapter(WanJsonAdapters.SafeTreeChildrenAdapter.class) public List<TreeDto> children = Collections.emptyList();
        public TreeDto() { }
    }

    public static final class WxChapterDto {
        public Long id;
        public String name;
        public WxChapterDto() { }
    }

    public static final class UserDto {
        public Long id;
        public String username;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String nickname = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String email = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String icon = "";
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int coinCount = 0;
        public UserDto() { }
    }

    public static final class CoinInfoDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int coinCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int level = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int rank = 0;
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long userId = 0L;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String username = "";
        public CoinInfoDto() { }
    }

    public static final class UserInfoPageDto {
        @Nullable public CoinInfoDto coinInfo;
        @Nullable public UserDto userInfo;
        public UserInfoPageDto() { }
    }

    public static final class CoinRecordDto {
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long id = 0L;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int coinCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long date = 0L;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String desc = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String reason = "";
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int type = 0;
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long userId = 0L;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String userName = "";
        public CoinRecordDto() { }
    }

    public static final class CoinPageDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int curPage = 0;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean over = false;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int pageCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int total = 0;
        public List<CoinRecordDto> datas = Collections.emptyList();
        public CoinPageDto() { }
    }

    public static final class CoinRankEntryDto {
        @JsonAdapter(WanJsonAdapters.LooseLongAdapter.class) public long userId = 0L;
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String username = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String nickname = "";
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int rank = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int coinCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int level = 0;
        public CoinRankEntryDto() { }
    }

    public static final class CoinRankPageDto {
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int curPage = 0;
        @JsonAdapter(WanJsonAdapters.LooseBooleanAdapter.class) public boolean over = false;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int pageCount = 0;
        @JsonAdapter(WanJsonAdapters.LooseIntAdapter.class) public int total = 0;
        public List<CoinRankEntryDto> datas = Collections.emptyList();
        public CoinRankPageDto() { }
    }

    public static final class HttpBinEchoDto {
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String url = "";
        @JsonAdapter(WanJsonAdapters.LooseStringAdapter.class) public String origin = "";
        public HttpBinEchoDto() { }
    }
}
