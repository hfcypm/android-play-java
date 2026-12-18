# PlayHM Android — Java Edition (`android-play-java`)

Production-grade **pure Java 17 + XML (Android Views & ViewBinding)** native Android client ported 1:1 in modules, features, visual design, storage schema, security posture, and data semantics from [`hfcypm/android-play`](https://github.com/hfcypm/android-play) (the Kotlin edition, commit `82375bc`). Zero `.kt` or `.kts` files are used.

---

## Key Capabilities (1:1 Feature Parity)

1. **Adaptive Liquid-Glass Shell & Navigation (`app`, `core:designsystem`)**
   - **5 Primary Tabs**: Home (`博文`), Projects (`项目`), Official Accounts (`公众号`), Knowledge System (`体系` + `TreeDetailActivity`), and Mine (`我`), preserving fragment state across switches.
   - **Phone (`< 600dp`)**: Floating translucent glass pill `SpringBottomNavBar` (extending `LiquidGlassTabBar`) with `DynamicAnimation` (`SpringForce`) sliding capsule indicator and `LiquidGlassBackdropHost`.
   - **Tablet / Foldable (`sw600dp+`)**: Persistent Material `NavigationRailView` with edge-to-edge window insets handling.

2. **7 Holiday Skins + Light / Dark / System Palettes**
   - **18 semantic `pal*` theme attributes** resolved dynamically across Light & Dark themes.
   - **7 Skins**: Classic Red (`none`), Spring Festival (`spring-festival`), Christmas (`christmas`), Halloween (`halloween`), Mid-Autumn (`mid-autumn`), Qixi (`qixi`), and Dragon Boat (`duanwu`).
   - **Canvas `SkinDecorBackgroundView`**: Renders ambient 3-stop gradients, holiday ornaments, and foreground particles strictly beneath content while respecting reduced motion.

3. **Content Feeds & Multi-Tier SWR Caching (`feature:home/project/official/system`, `core:data`)**
   - **Home**: Auto-advancing `BannerCarouselView` + 0-indexed infinite-scroll article feed + long-press collect/uncollect.
   - **Projects**: Horizontal pill tabs (`/project/tree/json`) + 1-indexed cover-card feed (`/project/list/{p}/json?cid=`).
   - **Official Accounts**: Horizontal pill tabs (`/wxarticle/chapters/json`) + 1-indexed official account feed (`/wxarticle/list/{id}/{p}/json`).
   - **Knowledge System**: 2/3-column glass `SystemCard` grid (`/tree/json`) -> `TreeDetailActivity` with horizontal sub-section `PillTabs` and per-`cid` paginated feed cache.
   - **Room SWR Cache**: Public GET responses cached in Room (`api_cache`) with offline fallback on transient network failures.

4. **SSRF-Hardened Clean Article Reader + Sandboxed WebView Fallback (`core:reader`, `feature:reader`)**
   - **7-Gate Extractor (`DefaultArticleReaderExtractor`)**: Validates `http/https` scheme, enforces `DEFAULT_READER_ALLOWED_HOSTS`, resolves DNS and rejects private/loopback/link-local/CGNAT/ULA IPs on every redirect hop (`<= 5` manual redirects), verifies `text/html`, caps body size, and sanitizes via Jsoup into a typed `ReaderNode` AST cached in Room.
   - **Fallback & Controls**: Automatically degrades to a sandboxed `WebView` with instant Reader/Web toggle, font scaling (`90% / 100% / 120%`), Glide image loading, custom `ScrollBarIndicatorView`, reload, and external browser launch.

5. **3-State Auth Session & Mine Dashboard (`feature:auth`, `feature:mine`)**
   - **Auth (`AuthActivity`)**: Login & Register (`username.trim >= 3`, `password >= 6`, confirm password match) with RFC-compliant `WanCookieMerger`.
   - **3-State Profile**: Preserves cached user profile with inline retry on transient refresh errors; only business code `-1001` clears session state.
   - **7-Day Analytics (`Asia/Shanghai`)**: Coin 7-day trend, collapsible Coin History & Leaderboard panels, Reading Activity trend (`TrendBarsView`).
   - **Segmented Content Tabs**: Favorites (search + uncollect), My Shares (inline add/delete), and local Reading History (`browsing_history`, deduplicated by URL, capped at `100` entries).
   - **Runtime Localization & Theme**: Per-app language (`System` / `中文` / `English`, applied in-place without recreating `MainActivity`) and DayNight mode (`System` / `Light` / `Dark`) with bitmap crossfade transitions.

6. **Feature Lab (`feature:lab` — 9 Reorderable Tools + StockFlash News)**
   - Drag-to-reorder 9 interactive tools (order persisted in `lab_tool_order`): Calculator (`BigDecimal`), Pixel Unit Converter (`px` / `vp·dp` / `fp·sp` / `lpx`), Province-City Selector, 9-Grid Lucky Draw, Todo List, Goal Progress Manager, Swiper Gallery, Navigation Stack Simulator, and `httpbin` Network Diagnostics.
   - **A-Share News / StockFlash (`StockFlashListActivity`, `StockFlashDetailActivity`)**: Categorized financial news feed with pagination and detail reader.

7. **A-Share Market Quotes & Watchlist (`feature:market`)**
   - **Market Hub (`MarketHubActivity`)**: Dual-tab overview (`MarketTabBar`) with major indices, market breadth (`BreadthBarView`), sector leaders, and embedded `WatchlistPaneView`.
   - **Market Boards (`MarketBoardActivity`)**: CSI All (split SH/SZ/BJ segments), ChiNext, STAR, BSE, limit pools, and sector boards with `SectorTreemapView`, sorting, and independent pagination.
   - **Stock Quote & Detail (`StockQuoteDetailActivity`, `StockDetailActivity`)**: Custom Canvas `MinuteLineView`, `KLineView`, `StockInteractiveChartView` (1D/5D intraday + QFQ K-line with MA5/10/20 & touch crosshair), `FundFlowBarView`, 5-level bid/ask order book, ticks, margin, billboard/block-trade depth, and red-up/green-up palette toggle.
   - **Search & Watchlist (`MarketSearchActivity`, `MarketWatchlistActivity`)**: Debounced stock search with live quote enrichment and Room-backed watchlist (`watchlist_stocks`).
   - **Multi-Source Routing (`core:data/market`)**: EastMoney primary + Tencent fallback with rate limiting and cooldown routing (`MarketSourceRouter`).

---

## Multi-Module Architecture (21 Modules + `build-logic`)

```text
android-play-java/
├── build-logic/convention/   # 7 Java Gradle convention plugins (AGP 8.9, Java 17, Hilt, Room)
├── app/                      # PlayHmApplication, MainActivity, DI wiring, ProGuard, smoke tests
├── core/
│   ├── common/               # AppResult, WanError, Clock, UrlPolicy, PlayHmExecutors, StateHolder/EventHolder, TaskScope
│   ├── model/                # Immutable Java 17 domain models (35 root + 34 market/), TrendAnalytics
│   ├── datastore/            # SharedPreferences + StateHolder (playhm_preferences)
│   ├── database/             # Room v2 (playhm.db: api_cache, browsing_history, watchlist_stocks, MIGRATION_1_2)
│   ├── network/              # OkHttp + Gson WanHttpClient, StockFlash/StockMarket data sources, WanCookieMerger, ExecutorsModule
│   ├── reader/               # Jsoup ReaderSanitizer AST + 7-gate SSRF DefaultArticleReaderExtractor
│   ├── domain/               # Repository interfaces & validation/history UseCases
│   ├── data/                 # Offline-first SWR repositories, MarketSourceRouter, EastMoney/Tencent sources
│   ├── designsystem/         # 18 pal* attrs, 7 skin overlays, SkinDecorBackgroundView, LiquidGlassTabBar, SpringBottomNavBar
│   ├── ui/                   # Shared XML adapters/views & market charts (QuoteColors, MinuteLineView, KLineView, SectorTreemapView)
│   └── testing/              # FakeRepositories & PlayHmTestFixtures
└── feature/
    ├── home/                 # HomeFragment + HomeViewModel
    ├── project/              # ProjectFragment + ProjectViewModel
    ├── official/             # OfficialFragment + OfficialViewModel
    ├── system/               # SystemFragment + TreeDetailActivity
    ├── mine/                 # MineFragment + MineViewModel
    ├── auth/                 # AuthActivity + AuthViewModel
    ├── reader/               # WebDetailActivity + WebDetailViewModel
    ├── lab/                  # LabActivity (9 tools) + StockFlashList/DetailActivity
    └── market/               # MarketHub, MarketBoard, StockQuoteDetail, StockDetail, MarketSearch, MarketWatchlist
```

### Java 17 Porting Notes (vs. Kotlin `android-play`)
| Kotlin (`android-play`) | Java 17 (`android-play-java`) |
| --- | --- |
| Kotlin Gradle DSL (`.kts`) | Groovy Gradle DSL (`.gradle`) + Java convention plugins |
| KSP | `annotationProcessor` (Hilt, Room) |
| Coroutines / `StateFlow` / `Channel` | `PlayHmExecutors` + `TaskScope` + `StateHolder<T>` / `EventHolder<T>` |
| Kotlinx Serialization | Gson 2.11.0 |
| Coil 3 | Glide 4.16.0 |
| Preferences DataStore | `SharedPreferences` (`playhm_preferences`) backed by `MutableStateHolder` |
| `data class` | Immutable `public final` classes with `equals`/`hashCode`/`toString` |
| `MainDispatcherRule` | `PlayHmExecutors.direct()` (and replaceable `ExecutorsModule`) |

---

### Java architecture guardrails

- `./gradlew verifyArchitecture` checks declared Gradle project dependencies before CI runs tests. Features cannot depend on other features or on data/network/database/datastore implementation modules. The reader feature's direct dependency on `core:reader` is explicit; `core:testing` is only allowed in test configurations.
- `core:ui` contains `TabbedFeed`, the shared pagination state machine used by Projects and Official Accounts. Calls to repositories run on the IO executor; only the active request generation may apply a result on the main thread. Features keep their own UI state, repository contracts, and navigation.

## Documentation (`docs/`)

Technical design & architecture docs imported from upstream are in [`docs/README.md`](./docs/README.md) (note: chapters `01`–`05` document the shared architecture and feature specifications; Java-specific paths and toolchain differences are summarized above). For a full Java 17 Hilt guide from basics to advanced usage, see [`docs/08-hilt-dependency-injection-guide.md`](./docs/08-hilt-dependency-injection-guide.md).

---

## Build & Verification

### Requirements
- **JDK 17** (Temurin 17 recommended)
- **Android SDK 35** (`minSdk = 26`, `targetSdk = 35`)

### Common Gradle Commands
```bash
# Run all JVM unit tests + Robolectric UI smoke tests + MockWebServer protocol smoke tests
./gradlew testDebugUnitTest :core:common:test :core:model:test :core:domain:test

# Compile on-device Espresso smoke test APK
./gradlew :app:assembleDebugAndroidTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Build debug APK (signed with the checked-in shared keystore)
./gradlew :app:assembleDebug
```

### Install & Package ID
`com.playhm.android` (`versionCode = 2`, `versionName = 1.0.1`) is preserved for 1:1 parity with `android-play`, and builds are signed with the checked-in `app/keystore/playhm-shared-debug.p12`. If you want to install this Java edition **side-by-side** with the Kotlin edition on the same device, change `applicationId` in `app/build.gradle` (e.g., `com.playhm.android.java`). Replace the shared keystore with your own private upload key before publishing to an app store.
