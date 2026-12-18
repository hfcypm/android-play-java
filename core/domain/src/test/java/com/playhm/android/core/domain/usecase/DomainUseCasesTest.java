package com.playhm.android.core.domain.usecase;

import static org.junit.Assert.*;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.domain.repository.HistoryRepository;
import com.playhm.android.core.domain.repository.MineRepository;
import com.playhm.android.core.model.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class DomainUseCasesTest {
    private static final class LocalAuthRepository implements AuthRepository {
        private final com.playhm.android.core.common.session.SessionFence fence = new com.playhm.android.core.common.session.SessionFence();
        @Override public com.playhm.android.core.common.session.SessionFence sessionFence() { return fence; }
        private final MutableStateHolder<AuthSessionState> session = new MutableStateHolder<>(AuthSessionState.Unauthenticated.INSTANCE);
        private final User demo = new User(1L, "alice", "Alice", "", "", 100, 1, 1);
        @NonNull @Override public StateHolder<AuthSessionState> getSessionState() { return session; }
        @NonNull @Override public StateHolder<Boolean> getHasSessionCookie() { return session.map(s -> s instanceof AuthSessionState.Authenticated); }
        @NonNull @Override public AppResult<User> refreshUserInfo() { return AppResult.success(null); }
        @NonNull @Override public AppResult<User> login(@NonNull String u, @NonNull String p) { return AppResult.success(demo); }
        @NonNull @Override public AppResult<User> register(@NonNull String u, @NonNull String p, @NonNull String r) { return AppResult.success(demo); }
        @Override public long logout() { return fence.advance(ignored -> session.setValue(AuthSessionState.Unauthenticated.INSTANCE)); }
        @Override public long expireSession() { return logout(); }
    }

    private static final class LocalHistoryRepository implements HistoryRepository {
        private final MutableStateHolder<List<HistoryEntry>> state = new MutableStateHolder<>(Collections.emptyList());
        @NonNull @Override public StateHolder<List<HistoryEntry>> getHistoryEntries() { return state; }
        @Override public void recordVisit(@NonNull String link, @NonNull String title) {
            String clean = UrlPolicy.normalizeHttpLink(link);
            if (clean == null) return;
            List<HistoryEntry> next = new ArrayList<>();
            next.add(new HistoryEntry(clean, title, 1L));
            for (HistoryEntry e : state.getValue()) if (!e.link.equals(clean)) next.add(e);
            state.setValue(next);
        }
        @Override public void removeVisit(@NonNull String link) {
            List<HistoryEntry> next = new ArrayList<>(state.getValue());
            next.removeIf(e -> e.link.equals(link));
            state.setValue(next);
        }
        @Override public void clearAllVisits() { state.setValue(Collections.emptyList()); }
    }

    private static final class LocalMineRepository implements MineRepository {
        final List<Pair<String, String>> addedShares = new ArrayList<>();
        @NonNull @Override public AppResult<PageData<CoinRecord>> getCoinRecords(int p) { return AppResult.success(new PageData<>(Collections.emptyList(), true)); }
        @NonNull @Override public AppResult<PageData<CoinRankEntry>> getCoinRank(int p, boolean f) { return AppResult.success(new PageData<>(Collections.emptyList(), true)); }
        @NonNull @Override public AppResult<PageData<CollectArticle>> getCollectedArticles(int p) { return AppResult.success(new PageData<>(Collections.emptyList(), true)); }
        @NonNull @Override public AppResult<Unit> collectArticle(long id) { return AppResult.success(Unit.INSTANCE); }
        @NonNull @Override public AppResult<Unit> uncollectFromFeed(long id) { return AppResult.success(Unit.INSTANCE); }
        @NonNull @Override public AppResult<Unit> uncollect(long id, long oid) { return AppResult.success(Unit.INSTANCE); }
        @NonNull @Override public AppResult<PageData<Article>> getMyShares(int p) { return AppResult.success(new PageData<>(Collections.emptyList(), true)); }
        @NonNull @Override public AppResult<Unit> addShare(@NonNull String t, @NonNull String l) { addedShares.add(Pair.of(t, l)); return AppResult.success(Unit.INSTANCE); }
        @NonNull @Override public AppResult<Unit> deleteShare(long id) { return AppResult.success(Unit.INSTANCE); }
    }

    @Test
    public void loginUseCaseValidatesUsernameAndPasswordLengths() {
        LoginUseCase uc = new LoginUseCase(new LocalAuthRepository());
        assertEquals(CredentialValidationError.USERNAME_TOO_SHORT, uc.validate("ab", "123456"));
        assertEquals(CredentialValidationError.PASSWORD_TOO_SHORT, uc.validate("alice", "12345"));
        assertNull(uc.validate("alice", "123456"));
        assertTrue(uc.invoke("ab", "123456").isError());
        assertTrue(uc.invoke("alice", "123456").isSuccess());
    }

    @Test
    public void registerUseCaseRejectsMismatchedConfirmationPassword() {
        RegisterUseCase uc = new RegisterUseCase(new LocalAuthRepository());
        assertEquals(CredentialValidationError.PASSWORD_MISMATCH, uc.validate("alice", "123456", "654321"));
        assertTrue(uc.invoke("alice", "123456", "654321").isError());
    }

    @Test
    public void addShareUseCaseValidatesTitleAndHttpLink() {
        LocalMineRepository mine = new LocalMineRepository();
        AddShareUseCase uc = new AddShareUseCase(mine);
        assertTrue(uc.validate("", "ftp://example.com") instanceof ShareValidationResult.Invalid);
        assertTrue(uc.invoke("Java Guide", "https://www.wanandroid.com/blog/show/2").isSuccess());
        assertEquals(1, mine.addedShares.size());
    }

    @Test
    public void recordArticleVisitUseCaseDeduplicatesByLink() {
        LocalHistoryRepository repo = new LocalHistoryRepository();
        RecordArticleVisitUseCase uc = new RecordArticleVisitUseCase(repo);
        uc.invoke("https://wanandroid.com/1", "First");
        uc.invoke("https://wanandroid.com/2", "Second");
        uc.invoke("https://wanandroid.com/1", "First Updated");
        List<HistoryEntry> list = repo.getHistoryEntries().getValue();
        assertEquals(2, list.size());
        assertEquals("https://wanandroid.com/1", list.get(0).link);
        assertEquals("First Updated", list.get(0).title);
    }
}
