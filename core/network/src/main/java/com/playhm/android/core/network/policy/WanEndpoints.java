package com.playhm.android.core.network.policy;

import androidx.annotation.NonNull;

public final class WanEndpoints {
    public static final String BASE_URL = "https://www.wanandroid.com";
    public static final String HTTPBIN_BASE_URL = "https://httpbin.org";

    public static final int ARTICLE_PAGE_SIZE = 30;
    public static final int PROJECT_PAGE_SIZE = 30;
    public static final int WX_PAGE_SIZE = 30;
    public static final int TREE_PAGE_SIZE = 30;
    public static final int COLLECT_PAGE_SIZE = 30;
    public static final int SHARE_PAGE_SIZE = 30;

    private WanEndpoints() { }

    @NonNull public static String articleList(int page) { return "/article/list/" + page + "/json?page_size=" + ARTICLE_PAGE_SIZE; }
    @NonNull public static String treeArticles(long cid, int page) { return "/article/list/" + page + "/json?cid=" + cid + "&page_size=" + TREE_PAGE_SIZE; }
    @NonNull public static String banners() { return "/banner/json"; }
    @NonNull public static String projectTabs() { return "/project/tree/json"; }
    @NonNull public static String projectList(long cid, int page) { return "/project/list/" + page + "/json?cid=" + cid + "&page_size=" + PROJECT_PAGE_SIZE; }
    @NonNull public static String wxChapters() { return "/wxarticle/chapters/json"; }
    @NonNull public static String wxArticleList(long id, int page) { return "/wxarticle/list/" + id + "/" + page + "/json?page_size=" + WX_PAGE_SIZE; }
    @NonNull public static String tree() { return "/tree/json"; }
    @NonNull public static String userInfo() { return "/user/lg/userinfo/json"; }
    @NonNull public static String coinList(int page) { return "/lg/coin/list/" + page + "/json"; }
    @NonNull public static String coinRank(int page) { return "/coin/rank/" + page + "/json"; }
    @NonNull public static String collectList(int page) { return "/lg/collect/list/" + page + "/json?page_size=" + COLLECT_PAGE_SIZE; }
    @NonNull public static String uncollect(long id) { return "/lg/uncollect/" + id + "/json"; }
    @NonNull public static String collectInsideArticle(long id) { return "/lg/collect/" + id + "/json"; }
    @NonNull public static String uncollectOriginId(long id) { return "/lg/uncollect_originId/" + id + "/json"; }
    @NonNull public static String myShares(int page) { return "/user/lg/private_articles/" + page + "/json?page_size=" + SHARE_PAGE_SIZE; }
    @NonNull public static String addShare() { return "/lg/user_article/add/json"; }
    @NonNull public static String deleteShare(long id) { return "/lg/user_article/delete/" + id + "/json"; }
    @NonNull public static String login() { return "/user/login"; }
    @NonNull public static String register() { return "/user/register"; }
    @NonNull public static String logout() { return "/user/logout/json"; }
}
