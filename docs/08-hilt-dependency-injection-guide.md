# Hilt 依赖注入完全指南：从入门到进阶实战（Java 17 / Android）

> 本文档面向 `android-play-java`（以及计划引入 Hilt 的 Android 团队项目），以 **Java 17 + Groovy Gradle + Hilt 2.56** 为主线，从零基础概念讲到多模块架构、高级特性与自动化测试。
>
> - 凡标注 **【本仓库实码】** 的代码均来自当前仓库真实文件，并附准确路径。
> - 凡标注 **【扩展示例】** 的代码为本仓库当前未使用的 Hilt 进阶能力演示片段，可直接按需参考接入。

---

## 目录

1. [为什么需要 Hilt（DI 核心概念）](#1-为什么需要-hiltdi-核心概念)
2. [环境接入与 Gradle 配置](#2-环境接入与-gradle-配置)
3. [入门篇：5 步跑通最小闭环](#3-入门篇5-步跑通最小闭环)
4. [核心篇：Module、绑定与限定符](#4-核心篇module绑定与限定符)
5. [组件层级与作用域（Component & Scope）](#5-组件层级与作用域component--scope)
6. [进阶篇：多模块架构实战](#6-进阶篇多模块架构实战)
7. [进阶篇：高级特性与典型场景](#7-进阶篇高级特性与典型场景)
8. [测试篇：三层测试策略与替换技巧](#8-测试篇三层测试策略与替换技巧)
9. [底层原理速览](#9-底层原理速览)
10. [老项目渐进式迁移指南与最佳实践](#10-老项目渐进式迁移指南与最佳实践)
11. [常见报错排查速查表](#11-常见报错排查速查表)

---

## 1. 为什么需要 Hilt（DI 核心概念）

### 1.1 什么是依赖注入（Dependency Injection）

如果类 `A` 需要调用类 `B` 的能力，就称 `A` **依赖** `B`。常见写法有三种：

```java
// 方式 1：强耦合（内部直接 new 或拉取全局单例）
public class LoginViewModel {
    private final AuthRepository repo = DefaultAuthRepository.getInstance();
}

// 方式 2：手动依赖注入（外部通过构造函数传入依赖）
public class LoginViewModel {
    private final AuthRepository repo;
    public LoginViewModel(AuthRepository repo) {
        this.repo = repo;
    }
}

// 方式 3：使用 Hilt（声明依赖即可，由编译期生成的容器自动装配）
@HiltViewModel
public class LoginViewModel extends ViewModel {
    private final AuthRepository repo;
    @Inject
    public LoginViewModel(AuthRepository repo) {
        this.repo = repo;
    }
}
```

### 1.2 常见方案对比

| 方案 | 校验时机 | 运行期性能 | 样板代码量 | Android 生命周期集成 | 适用场景 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 静态单例 / `getInstance()` | 运行期 | 高 | 少（但难以测试） | 无，易内存泄漏 | 极小工具/原型 |
| 手写 `AppContainer` + `Factory` | 编译期 | 高 | 多（随页面线性增长） | 需手动维护 | 小型项目（< 10 页） |
| Koin（Service Locator） | 默认运行期 | 中（Map 查找/反射少） | 少 | 一般 | 偏向 Kotlin 轻量项目 |
| 原生 Dagger 2 | 编译期 | 极高（无反射） | 很多（手写 Component） | 需手动维护 | 高度定制的非标准容器 |
| **Hilt（基于 Dagger 2）** | **编译期** | **极高（无反射）** | **少** | **内置完整组件树与 `ViewModel` 支持** | **中大型 / 多模块 / 注重可测试性的 Android 项目** |

### 1.3 本仓库中的 Hilt 全景

`android-play-java`（21 个 Gradle 模块 + `build-logic`）当前使用 **Hilt `2.56`**（AGP `8.9.0`、Gradle `8.13`、Java `17`），共包含：

- **`@HiltAndroidApp`（1 个）**：`app/.../PlayHmApplication.java`
- **`@AndroidEntryPoint`（18 个）**：涵盖 `MainActivity`、各 Feature Activity 与 Fragment
- **`@HiltViewModel`（15 个）**：覆盖全部业务页面的 `ViewModel`
- **`@Module`（8 个，含 6 个生产 + 2 个测试）**：
  - `core/network/.../di/NetworkModule.java`
  - `core/network/.../di/ExecutorsModule.java`
  - `core/database/.../DatabaseModule.java`
  - `core/datastore/.../DataStoreModule.java`
  - `core/reader/.../ReaderModule.java`
  - `core/data/.../di/DataModule.java`
  - `app/src/test/.../smoke/SmokeTestDataModule.java`
  - `app/src/androidTest/.../smoke/InstrumentedSmokeTestModule.java`
- **`@Singleton`（30 个文件）**、**`@Inject`（56 个文件）**、**`@HiltAndroidTest`（2 个）**

---

## 2. 环境接入与 Gradle 配置

### 2.1 单模块快速接入（扩展示例）

**【扩展示例】** 如果你的项目只有一个 `:app` 模块，只需在根 `build.gradle` 与 `app/build.gradle` 中添加 3 处配置：

```groovy
// 根目录 build.gradle
plugins {
    id 'com.android.application' version '8.9.0' apply false
    id 'com.google.dagger.hilt.android' version '2.56' apply false
}
```

```groovy
// app/build.gradle
plugins {
    id 'com.android.application'
    id 'com.google.dagger.hilt.android'
}

android {
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'com.google.dagger:hilt-android:2.56'
    annotationProcessor 'com.google.dagger:hilt-compiler:2.56'

    // 如需在 Robolectric 单测中使用 Hilt
    testImplementation 'com.google.dagger:hilt-android-testing:2.56'
    testAnnotationProcessor 'com.google.dagger:hilt-compiler:2.56'

    // 如需在 Espresso 插桩测试中使用 Hilt
    androidTestImplementation 'com.google.dagger:hilt-android-testing:2.56'
    androidTestAnnotationProcessor 'com.google.dagger:hilt-compiler:2.56'
}
```

### 2.2 多模块接入：Version Catalog + 约定插件

**【本仓库实码】** 在 `gradle/libs.versions.toml` 集中声明版本与依赖：

```toml
[versions]
androidGradlePlugin = "8.9.0"
hilt = "2.56"

[libraries]
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-android-testing = { group = "com.google.dagger", name = "hilt-android-testing", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
hilt-core = { group = "com.google.dagger", name = "hilt-core", version.ref = "hilt" }
javax-inject = { module = "javax.inject:javax.inject", version = "1" }

[plugins]
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
playhm-hilt = { id = "playhm.hilt" }
```

在 `build-logic/convention/src/main/java/com/playhm/android/buildlogic/HiltConventionPlugin.java` 中统一封装，避免每个模块重复写 4 行依赖：

```java
package com.playhm.android.buildlogic;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;

public class HiltConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        VersionCatalog libs = ProjectExtensions.libs(target);
        target.getPluginManager().withPlugin("java-library", p -> {
            target.getDependencies().add("implementation", libs.findLibrary("hilt.core").orElseThrow());
            target.getDependencies().add("annotationProcessor", libs.findLibrary("hilt.compiler").orElseThrow());
        });
        target.getPluginManager().withPlugin("com.android.base", p -> {
            target.getPluginManager().apply("com.google.dagger.hilt.android");
            target.getDependencies().add("implementation", libs.findLibrary("hilt.android").orElseThrow());
            target.getDependencies().add("annotationProcessor", libs.findLibrary("hilt.compiler").orElseThrow());
        });
    }
}
```

> **提示**：子模块只要应用 `alias(libs.plugins.playhm.hilt)`（或间接应用 `playhm.android.feature`）即可自动获得 Hilt 插件和 `annotationProcessor`。根 `build.gradle` 仍需保留 `alias(libs.plugins.hilt) apply false`。

### 2.3 纯 JVM 模块只需 `javax.inject`

**【本仓库实码】** 如果一个模块是纯 Java/JVM 库，且里面**只有 `@Inject` 构造函数、没有 `@Module` / `@InstallIn`**（例如 `core:domain` 的 UseCase），**无需**引入 Hilt 插件或 `hilt-compiler`，只引入 `javax.inject:javax.inject:1` 即可（`core/domain/build.gradle`）：

```groovy
plugins {
    alias(libs.plugins.playhm.jvm.library)
}

dependencies {
    api project(":core:common")
    api project(":core:model")
    implementation libs.javax.inject
}
```

当需要 `@Module`、`@InstallIn`、`@EntryPoint` 的纯 JVM 模块，再引入 `hilt-core` + `hilt-compiler`（即上面 `HiltConventionPlugin` 中的 `java-library` 分支）。

### 2.4 与 Kotlin 项目的差异速览

- **注解处理器**：Java 用 `annotationProcessor`；Kotlin 推荐 `ksp`（次选 `kapt`）。
- **ViewModel 获取**：Java 用 `new ViewModelProvider(this).get(XxxViewModel.class)`；Kotlin 可用 `private val vm: XxxViewModel by viewModels()`。
- **字段注入**：Java 用 `@Inject SettingsRepository settingsRepository;`（包级/public）；Kotlin 用 `@Inject lateinit var settingsRepository: SettingsRepository`。
- **Module 写法**：Java 中混用 `@Binds` 与 `@Provides` 时 `@Provides` 必须为 `static`；Kotlin 用 `object` 放 `@Provides`，或 `abstract class` + `companion object` + `@JvmStatic`。

### 2.5 R8 / ProGuard 混淆说明

Hilt 的 AAR 已内置 `consumer-proguard-rules.pro`，通常**不需要**在 `app/proguard-rules.pro` 中为 Hilt 单独添加 `-keep` 规则。但需保留注解与泛型签名（本仓库 `app/proguard-rules.pro` 已包含 `-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod`）。

---

## 3. 入门篇：5 步跑通最小闭环

### 第 1 步：在 `Application` 上标记 `@HiltAndroidApp`

每个使用 Hilt 的应用都**必须**有一个标记了 `@HiltAndroidApp` 的 `Application` 子类，它负责触发 Hilt 顶层依赖容器（`SingletonComponent`）的生成。

**【本仓库实码】** `app/src/main/java/com/playhm/android/PlayHmApplication.java`：

```java
@HiltAndroidApp
public class PlayHmApplication extends Application {
    @Inject SettingsRepository settingsRepository;

    @Override
    public void onCreate() {
        super.onCreate(); // 关键：字段注入在 super.onCreate() 内部执行！
        UserSettings saved = settingsRepository.getUserSettings().getValue();
        PlayHmThemeManager.applyThemeMode(saved.themeMode);
        PlayHmThemeManager.applyLanguageMode(saved.languageMode);
        // ... 其余初始化
    }
}
```

并在 `app/src/main/AndroidManifest.xml` 中注册：

```xml
<application
    android:name=".PlayHmApplication"
    ...>
```

> **常见坑**：在 `super.onCreate()` 之前访问 `settingsRepository` 会抛 `NullPointerException`。

### 第 2 步：用 `@Inject` 声明构造函数注入

对于**你自己编写的具体类**（非接口、非第三方库），直接给构造函数加 `@Inject` 是最推荐的方式——无需写任何 `@Module`。

**【本仓库实码】** `core/domain/src/main/java/com/playhm/android/core/domain/usecase/LoginUseCase.java`：

```java
public final class LoginUseCase {
    private final AuthRepository authRepository;

    @Inject
    public LoginUseCase(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    @NonNull
    public AppResult<User> invoke(@NonNull String username, @NonNull String password) {
        // 校验并调用 authRepository.login(...)
    }
}
```

> **说明**：只要 `LoginUseCase` 的构造函数标了 `@Inject`，Hilt 就同时知道了两件事：① 如何创建 `LoginUseCase`；② 创建它前需要先解析 `AuthRepository`。一个类最多只能有一个 `@Inject` 构造函数。

### 第 3 步：在 Activity / Fragment 上标记 `@AndroidEntryPoint`

Android 系统负责创建 Activity/Fragment，我们无法给它们写自定义构造函数，因此需要在类上加 `@AndroidEntryPoint`，使用**字段注入**。

**【本仓库实码】** `app/src/main/java/com/playhm/android/MainActivity.java`（节选）：

```java
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity implements PlayHmNavigator {
    @Inject SettingsRepository settingsRepository; // 不能是 private 或 final！

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState); // 注入在此完成
        UserSettings init = settingsRepository.getUserSettings().getValue();
        // ...
    }
}
```

**重要规则**：
1. 被 `@Inject` 标记的字段**不能是 `private` 或 `final`**（Hilt 生成的注入器在同包下赋值，推荐包级可见或 `protected`/`public`）。
2. 如果某个 `Fragment` 标了 `@AndroidEntryPoint`，**它的宿主 `Activity`（以及所有嵌套父 `Fragment`）也必须标 `@AndroidEntryPoint`**。
3. 即使 `Fragment` 里没有直接 `@Inject` 字段，只要它需要通过 `ViewModelProvider` 获取 `@HiltViewModel`，也**必须**标 `@AndroidEntryPoint`（见下例 `HomeFragment`）。
4. Hilt 当前仅支持继承自 `androidx.activity.ComponentActivity`（含 `AppCompatActivity`）的 Activity，以及 `androidx.fragment.app.Fragment`（不支持已废弃的 `android.app.Fragment` 或 `setRetainInstance(true)`）。

### 第 4 步：用 `@HiltViewModel` 注入 `ViewModel`

**【本仓库实码】** `feature/home/src/main/java/com/playhm/android/feature/home/HomeViewModel.java`（节选）：

```java
@HiltViewModel
public class HomeViewModel extends ViewModel {
    private final HomeRepository homeRepository;
    private final MineRepository mineRepository;
    private final AuthRepository authRepository;
    private final RecordArticleVisitUseCase recordArticleVisitUseCase;
    private final PlayHmExecutors executors;

    @Inject
    public HomeViewModel(
        HomeRepository homeRepository,
        MineRepository mineRepository,
        AuthRepository authRepository,
        RecordArticleVisitUseCase recordArticleVisitUseCase,
        PlayHmExecutors executors
    ) {
        this.homeRepository = homeRepository;
        this.mineRepository = mineRepository;
        this.authRepository = authRepository;
        this.recordArticleVisitUseCase = recordArticleVisitUseCase;
        this.executors = executors;
        loadInitial(false);
    }
}
```

在 `feature/home/src/main/java/com/playhm/android/feature/home/HomeFragment.java` 中直接获取，无需 `ViewModelProvider.Factory`：

```java
@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private HomeViewModel viewModel;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        // 若需在多个 Fragment 间共享同一份 Activity 级 ViewModel：
        // sharedVm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
    }
}
```

#### 自动接收 `Intent` / `Bundle` 参数：`SavedStateHandle`

**【本仓库实码】** `feature/market/src/main/java/com/playhm/android/feature/market/detail/QuoteDetailViewModel.java`：

```java
@HiltViewModel
public class QuoteDetailViewModel extends ViewModel {
    @Inject
    public QuoteDetailViewModel(
        MarketRepository repo,
        SavedStateHandle sh, // Hilt 自动绑定并填入 Intent extras / Fragment arguments
        PlayHmExecutors executors
    ) {
        String id = sh.get(MarketExtras.EXTRA_SEC_ID);
        String name = sh.get(MarketExtras.EXTRA_SEC_NAME);
        // ...
    }
}
```

### 第 5 步：使用内置限定符 `@ApplicationContext` / `@ActivityContext`

需要 `Context` 时，务必用限定符明确作用域，避免误把 `Activity` 传入单例造成内存泄漏：

- `@ApplicationContext Context`：在任意组件中都可用。
- `@ActivityContext Context`：仅在 `ActivityComponent` 及其子组件（`Fragment`、`View`）中可用，**不能**注入 `@Singleton` 或 `@HiltViewModel`。

---

## 4. 核心篇：Module、绑定与限定符

以下 3 种情况**无法**使用 `@Inject` 构造函数，必须通过 `@Module` 告诉 Hilt 如何提供实例：
1. **接口 / 抽象类**（如 `HomeRepository`、`ArticleReaderExtractor`）。
2. **第三方库或系统类**（如 `OkHttpClient`、`Gson`、`RoomDatabase`、`SharedPreferences`）。
3. **需要 Builder / 工厂方法 / 运行时逻辑构造的对象**（如 `PlayHmExecutors`）。

每个 `@Module` 必须配合 `@InstallIn(XxxComponent.class)` 指定该绑定安装在哪个组件（决定它的生命周期上限与可见范围）。

### 4.1 `@Provides`：提供第三方库或工厂构造实例

**【本仓库实码】** `core/database/src/main/java/com/playhm/android/core/database/DatabaseModule.java`：

```java
@Module
@InstallIn(SingletonComponent.class)
public final class DatabaseModule {
    @Provides
    @Singleton
    @NonNull
    public static PlayHmDatabase providePlayHmDatabase(@ApplicationContext @NonNull Context context) {
        return Room.databaseBuilder(context, PlayHmDatabase.class, "playhm.db")
            .addMigrations(PlayHmDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build();
    }

    @Provides
    @NonNull
    public static HistoryDao provideHistoryDao(@NonNull PlayHmDatabase db) {
        return db.historyDao();
    }
    // ApiCacheDao、WatchlistStockDao 同理
}
```

> **Java 优化建议**：将 `@Provides` 方法写成 `static`，Dagger 在生成代码时就不需要先 `new DatabaseModule()` 实例，能减少生成代码和运行期开销。

### 4.2 `@Binds`：绑定接口与实现类

当实现类本身已经有 `@Inject` 构造函数时，用 `@Binds` 告诉 Hilt“遇到接口就给这个实现类”。

**【本仓库实码】** `core/data/src/main/java/com/playhm/android/core/data/di/DataModule.java`：

```java
@Module
@InstallIn(SingletonComponent.class)
public abstract class DataModule {
    @Binds @Singleton public abstract HomeRepository bindHomeRepository(DefaultHomeRepository impl);
    @Binds @Singleton public abstract ProjectRepository bindProjectRepository(DefaultProjectRepository impl);
    @Binds @Singleton public abstract OfficialRepository bindOfficialRepository(DefaultOfficialRepository impl);
    // ... 共 11 个 Repository 绑定
    @Binds @Singleton public abstract MarketRepository bindMarketRepository(DefaultMarketRepository impl);
}
```

**注意**：`@Binds` 方法必须是 `abstract`、**仅接收 1 个参数**（实现类），返回类型是其父接口/父类。

### 4.3 在同一 Module 中混用 `@Binds` 与 `@Provides`

**【本仓库实码】** `core/datastore/src/main/java/com/playhm/android/core/datastore/DataStoreModule.java`：

```java
@Module
@InstallIn(SingletonComponent.class)
public abstract class DataStoreModule {
    @Binds
    @Singleton
    public abstract PlayHmPreferencesDataSource bindPreferencesDataSource(
        DefaultPlayHmPreferencesDataSource impl
    );

    @Provides
    @Singleton
    @NonNull
    public static SharedPreferences provideSharedPreferences(@ApplicationContext @NonNull Context context) {
        return context.getSharedPreferences(
            DefaultPlayHmPreferencesDataSource.PREFS_NAME,
            Context.MODE_PRIVATE
        );
    }
}
```

> **注意**：在 `abstract class` 中混用时，`@Provides` 方法**必须**是 `static`，否则编译期报错。

### 4.4 `@Binds` vs `@Provides` 选型速查

| 维度 | `@Binds` | `@Provides` |
| :--- | :--- | :--- |
| 适用场景 | 接口 → 已有 `@Inject` 构造的实现类 | 第三方库、Builder、条件分支、工厂方法 |
| 方法修饰 | `abstract`（无方法体），所在类为 `abstract class` 或 `interface` | 有方法体，Java 中推荐 `static` |
| 参数数量 | 严格 1 个（实现类型） | 0 个或多个（任意依赖） |
| 生成代码开销 | 更小（不生成额外 Factory 类） | 略大（每个方法生成一个 Factory 类） |

> **作用域一致性提示**：若 `DefaultHomeRepository` 已标 `@Singleton`，`@Binds` 方法上再标 `@Singleton` 是允许的，但**只要在一处标即可**（重复标注会在 `DoubleCheck` 外再包一层引用；若实现类需要支持不同作用域绑定，通常只把 `@Singleton` 写在 `@Binds` 或只写在实现类上）。

### 4.5 `@Qualifier`：区分同类型多实例

当应用中需要**两套不同配置的 `OkHttpClient`** 时，直接写两个 `@Provides OkHttpClient` 会触发 `DuplicateBindings` 编译错误。本仓库定义了两个限定符注解：

**【本仓库实码】** `core/network/src/main/java/com/playhm/android/core/network/di/WanApiOkHttp.java` & `PlainExternalOkHttp.java`：

```java
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
public @interface WanApiOkHttp { }

@Qualifier
@Retention(RetentionPolicy.RUNTIME)
public @interface PlainExternalOkHttp { }
```

在 `NetworkModule.java` 中分别提供：

```java
@Provides @Singleton @WanApiOkHttp @NonNull
public static OkHttpClient provideWanOkHttpClient(
    @NonNull RequestTraceInterceptor traceInterceptor,
    @NonNull WanSessionCookieInterceptor cookieInterceptor
) {
    return new OkHttpClient.Builder()
        .addInterceptor(traceInterceptor)
        .addInterceptor(cookieInterceptor)
        .build();
}

@Provides @Singleton @PlainExternalOkHttp @NonNull
public static OkHttpClient providePlainExternalOkHttpClient() {
    return new OkHttpClient.Builder()
        .followRedirects(false)    // 禁用自动重定向，配合阅读器 SSRF 逐跳校验
        .followSslRedirects(false)
        .build();
}
```

在消费端通过限定符精确声明（`core/reader/src/main/java/com/playhm/android/core/reader/DefaultArticleReaderExtractor.java`）：

```java
@Inject
public DefaultArticleReaderExtractor(
    @PlainExternalOkHttp @NonNull OkHttpClient okHttpClient, // 绝不会误把 WanAndroid Cookie 发往第三方博客
    @NonNull ApiCacheDao apiCacheDao,
    @NonNull Gson gson,
    @NonNull Clock clock
) { ... }
```

---

## 5. 组件层级与作用域（Component & Scope）

### 5.1 内置组件层级图

子组件可以访问所有祖先组件中的绑定；反之**不行**。

```text
SingletonComponent (@Singleton)
├── ServiceComponent (@ServiceScoped)
└── ActivityRetainedComponent (@ActivityRetainedScoped)
    ├── ViewModelComponent (@ViewModelScoped)
    └── ActivityComponent (@ActivityScoped)
        ├── FragmentComponent (@FragmentScoped)
        │   └── ViewWithFragmentComponent (@ViewScoped)
        └── ViewComponent (@ViewScoped)
```

### 5.2 组件生命周期与作用域对照表

| Component | 创建时机 | 销毁时机 | 对应 Scope | 支持 `@AndroidEntryPoint` | 默认绑定 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SingletonComponent` | `Application.onCreate()` | `Application` 销毁 | `@Singleton` | `Application`（用 `@HiltAndroidApp`） | `Application`、`@ApplicationContext` |
| `ActivityRetainedComponent` | `Activity` 首次 `onCreate()` | `Activity` 真正 `finish()`（**跨旋转保留**） | `@ActivityRetainedScoped` | — | — |
| `ViewModelComponent` | `ViewModel` 创建 | `ViewModel.onCleared()` | `@ViewModelScoped` | `@HiltViewModel` | `SavedStateHandle`、`ViewModelLifecycle` |
| `ActivityComponent` | `Activity.onCreate()` | `Activity.onDestroy()` | `@ActivityScoped` | `Activity` | `Activity`、`FragmentActivity`、`@ActivityContext` |
| `FragmentComponent` | `Fragment.onAttach()` | `Fragment.onDestroy()` | `@FragmentScoped` | `Fragment` | `Fragment` |
| `ViewComponent` | `View` 构造 | `View` 销毁 | `@ViewScoped` | `View` | `View` |
| `ViewWithFragmentComponent` | `View` 构造 | `View` 销毁 | `@ViewScoped` | 标了 `@WithFragmentBindings` 的 `View` | `View` |
| `ServiceComponent` | `Service.onCreate()` | `Service.onDestroy()` | `@ServiceScoped` | `Service` | `Service` |

> **注意**：`BroadcastReceiver` 直接从 `SingletonComponent` 获取注入，没有独立 Component 和 Scope。

### 5.3 作用域使用原则

1. **默认不加 Scope**：无 Scope 的绑定（例如无状态的 `LoginUseCase`）每次注入都会新建实例，开销极小且用完即被 GC 回收。
2. **谨慎使用 `@Singleton`**：仅用于确实需要全局共享状态或创建成本高的对象（数据库、连接池、缓存、内存 `StateHolder` 仓库、线程池）。
3. **Component 与 Scope 必须一一匹配**：例如 `@InstallIn(ActivityComponent.class)` 中的方法只能标 `@ActivityScoped`（或不标），标 `@Singleton` 会触发 `IncompatibleScope` 编译错误。
4. **切勿让长生命周期对象持有短生命周期依赖**：例如 `@Singleton` 注入 `@ActivityContext`、`@HiltViewModel` 注入 `Activity`，都会被 Hilt 在编译期拦截。
5. **`@ActivityRetainedScoped` vs `@ViewModelScoped`**：前者在同一个 `Activity` 下的所有 `ViewModel` 之间共享（跨旋转存活）；后者仅在**单个 `ViewModel` 实例**内部共享。

---

## 6. 进阶篇：多模块架构实战

### 6.1 依赖倒置与模块边界

**【本仓库实码】** `android-play-java` 的核心模块依赖方向如下（箭头表示 Gradle `implementation` / `api` 依赖）：

```text
          ┌────────────── :app (装配所有模块 + @HiltAndroidApp) ──────────────┐
          │                                                                   │
          ▼                                                                   ▼
   :feature:home / :feature:market / ...                                  :core:data
          │                                                            (@Binds 绑定实现)
          ▼                                                               │       │
    :core:domain (仅接口 + UseCase，只依赖 javax.inject) ◄────────────────┘       │
                                                                                  ▼
                                                            :core:network / :core:database / :core:datastore
```

- `:feature:market` **完全不依赖** `:core:data`、`:core:network`、`:core:database`。
- 修改 `EastMoneySource` 或 `DefaultMarketRepository` 的实现时，无需重新编译任何 `:feature:*` 模块。
- `:app` 作为最终聚合壳层，同时依赖 `:feature:*` 和 `:core:data`，Hilt 在 `:app` 编译阶段自动发现并拼接整张依赖图。

### 6.2 按“测试替换粒度”拆分 Module

**【本仓库实码】** 最初 `PlayHmExecutors` 在 `NetworkModule` 中提供，但 Robolectric 冒烟测试希望把线程池替换为同步的 `PlayHmExecutors.direct()`，同时又不想被迫重新提供 `Gson`、`Clock`、`OkHttpClient`、`WanHttpClient`。

因此本仓库将其单独拆分为 `core/network/src/main/java/com/playhm/android/core/network/di/ExecutorsModule.java`：

```java
@Module
@InstallIn(SingletonComponent.class)
public final class ExecutorsModule {
    @Provides
    @Singleton
    @NonNull
    public static PlayHmExecutors provideExecutors() {
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper == null) {
            return PlayHmExecutors.createDefault(Runnable::run, () -> true);
        }
        Handler mainHandler = new Handler(mainLooper);
        return PlayHmExecutors.createDefault(
            mainHandler::post,
            () -> Looper.myLooper() == mainLooper
        );
    }
}
```

> **经验法则**：设计 `@Module` 时按“**变化原因与测试替换边界**”拆分，而不是把一个模块里所有东西都塞进一个巨大的 `AppModule`。

### 6.3 跨 Feature 导航与解耦

当两个同级 Feature（如 `:feature:lab` 与 `:feature:market`）不能互相依赖时，常见两种做法：
- **接口下沉**：把导航接口放在 `:core:ui` 或 `:core:domain`（如本仓库的 `PlayHmNavigator`），由 `MainActivity` 实现或由 `:app` 提供 `@Binds` 绑定。
- **应用壳层注入/注册**：本仓库在 `PlayHmApplication.onCreate()` 中将 `DefaultMarketEntry::openHub` 等回调注册到 Feature 暴露的钩子字段（轻量、无需额外模块）。如果跨 Feature 跳转入口很多，也可以把 `MarketEntry` 接口下沉到公共 API 模块，并用 `@Binds` 在 `:feature:market` 绑定 `DefaultMarketEntry`。

---

## 7. 进阶篇：高级特性与典型场景

> 本节代码均为 **【扩展示例】**，展示在复杂业务中常用的 Hilt / Dagger 能力。

### 7.1 `Lazy<T>` 与 `Provider<T>`

- **`dagger.Lazy<T>`**：延迟到第一次调用 `.get()` 时才初始化，后续调用返回同一实例（适合启动期不一定要用的重对象，如加密引擎、大正则解析器）。注意不要误导成 Kotlin 的 `kotlin.Lazy`。
- **`javax.inject.Provider<T>`**：每次调用 `.get()` 都会向容器请求一次（如果该绑定无 Scope，则每次创建新实例；若带 `@Singleton`，则仍返回同一个单例）。也可用于**打破循环依赖**或按需生成一次性对象（如 `RequestId`）。

```java
// 【扩展示例】
public class ReportExporter {
    private final dagger.Lazy<HeavyPdfEngine> pdfEngine;
    private final javax.inject.Provider<ExportSession> sessionProvider;

    @Inject
    public ReportExporter(
        dagger.Lazy<HeavyPdfEngine> pdfEngine,
        javax.inject.Provider<ExportSession> sessionProvider
    ) {
        this.pdfEngine = pdfEngine;
        this.sessionProvider = sessionProvider;
    }

    public void exportPdf() {
        ExportSession session = sessionProvider.get(); // 每次导出新建会话
        pdfEngine.get().render(session);               // 首次导出才初始化 PDF 引擎
    }
}
```

### 7.2 `@EntryPoint`：在非 Hilt 管理的类中获取依赖

`ContentProvider`、非 `@AndroidEntryPoint` 的自定义 `View`、第三方 SDK 回调或旧代码静态方法中无法直接 `@Inject`，可以定义一个 `@EntryPoint` 接口并用 `EntryPointAccessors` 访问：

```java
// 【扩展示例】
@EntryPoint
@InstallIn(SingletonComponent.class)
public interface PrefsEntryPoint {
    SettingsRepository settingsRepository();
}

public class LegacyContentProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        Context appContext = getContext().getApplicationContext();
        PrefsEntryPoint ep = EntryPointAccessors.fromApplication(appContext, PrefsEntryPoint.class);
        SettingsRepository repo = ep.settingsRepository();
        // ...
        return true;
    }
}
```

对应的静态入口方法还有 `fromActivity(activity, ...)`、`fromFragment(fragment, ...)`、`fromView(view, ...)`。

### 7.3 `@BindsOptionalOf`：可选依赖

当某些绑定只在特定 build flavor（如 `debug` 有 `Flipper` / `LeakCanary`，`release` 没有）或可选模块中存在时，用 `@BindsOptionalOf` 注入 `java.util.Optional<T>`（也支持 Guava `Optional`）：

```java
// 【扩展示例】
@Module
@InstallIn(SingletonComponent.class)
public abstract class DiagnosticsModule {
    @BindsOptionalOf
    public abstract DebugInspector optionalDebugInspector();
}

@HiltAndroidApp
public class MyApp extends Application {
    @Inject Optional<DebugInspector> inspector;

    @Override
    public void onCreate() {
        super.onCreate();
        inspector.ifPresent(DebugInspector::install);
    }
}
```

### 7.4 多重绑定（Multibindings：`@IntoSet` / `@IntoMap`）

多个模块可以各自向同一个 `Set<T>` 或 `Map<K, V>` 注册实现，实现类似 SPI 的插件化架构（无需在 `:app` 集中硬编码列表）：

```java
// 【扩展示例】1. 公共接口
public interface AppInitializer {
    void init(Application app);
}

// 2. 各业务/基础模块各自注册
@Module
@InstallIn(SingletonComponent.class)
public abstract class CrashInitModule {
    @Binds @IntoSet
    public abstract AppInitializer bindCrash(CrashInitializer impl);
}

@Module
@InstallIn(SingletonComponent.class)
public abstract class AnalyticsInitModule {
    @Binds @IntoSet
    public abstract AppInitializer bindAnalytics(AnalyticsInitializer impl);
}

// 3. 如需按名称路由，可用 @IntoMap + @StringKey
@Module
@InstallIn(SingletonComponent.class)
public abstract class ParserModule {
    @Binds @IntoMap @StringKey("eastmoney")
    public abstract QuoteParser bindEastMoney(EastMoneyParser impl);

    @Binds @IntoMap @StringKey("tencent")
    public abstract QuoteParser bindTencent(TencentParser impl);
}

// 4. 消费端直接注入 Set / Map（若需要空集合保底，可额外声明 @Multibinds）
@Inject Set<AppInitializer> initializers;
@Inject Map<String, QuoteParser> parsers; // 或 Map<String, Provider<QuoteParser>> 实现按需实例化
```

### 7.5 辅助注入 `@AssistedInject`（动态运行时参数）

当对象既需要 Hilt 提供的依赖，又需要调用方在**运行时传入参数**（且该参数不适合塞进 `Intent`/`SavedStateHandle`，例如一个回调或复杂对象）时，使用 `@AssistedInject`：

```java
// 【扩展示例】Hilt 2.49+ 原生支持 ViewModel 辅助注入
@HiltViewModel(assistedFactory = OrderViewModel.Factory.class)
public class OrderViewModel extends ViewModel {
    private final OrderRepository repo;
    private final String orderId;

    @AssistedInject
    public OrderViewModel(OrderRepository repo, @Assisted String orderId) {
        this.repo = repo;
        this.orderId = orderId;
    }

    @AssistedFactory
    public interface Factory {
        OrderViewModel create(String orderId);
    }
}
```

在 Activity / Fragment 中配合 `HiltViewModelExtensions.withCreationCallback` 创建：

```java
// 【扩展示例】需要：import dagger.hilt.android.lifecycle.HiltViewModelExtensions;
CreationExtras extras = HiltViewModelExtensions.withCreationCallback(
    getDefaultViewModelCreationExtras(),
    (OrderViewModel.Factory factory) -> factory.create("ORD-202601")
);
OrderViewModel vm = new ViewModelProvider(
    getViewModelStore(),
    getDefaultViewModelProviderFactory(),
    extras
).get(OrderViewModel.class);
```

> **与 `SavedStateHandle` 如何选**：如果参数本身来自页面跳转 `Intent`/`Bundle` 且可序列化（且希望进程被杀后自动恢复），**优先用 `SavedStateHandle`**；只有参数是临时内存对象或强类型构造校验需求时再用 `@AssistedInject`。

### 7.6 集成 WorkManager（`@HiltWorker`）

1. 添加 Jetpack Hilt 扩展依赖：
   ```groovy
   // 【扩展示例】
   implementation 'androidx.hilt:hilt-work:1.2.0'
   annotationProcessor 'androidx.hilt:hilt-compiler:1.2.0' // 注意 group 是 androidx.hilt，不是 com.google.dagger！
   ```
2. 编写 Worker：
   ```java
   // 【扩展示例】
   @HiltWorker
   public class SyncWorker extends Worker {
       private final HomeRepository homeRepository;

       @AssistedInject
       public SyncWorker(
           @Assisted @NonNull Context context,
           @Assisted @NonNull WorkerParameters params,
           @NonNull HomeRepository homeRepository
       ) {
           super(context, params);
           this.homeRepository = homeRepository;
       }

       @NonNull @Override
       public Result doWork() {
           return Result.success();
       }
   }
   ```
3. 在 `Application` 实现 `Configuration.Provider` 返回注入的 `HiltWorkerFactory`，并在 `AndroidManifest.xml` 中移除 `WorkManagerInitializer`（用 `tools:node="remove"`）。

### 7.7 `Service`、`BroadcastReceiver` 与自定义 `View`

- `Service`：标 `@AndroidEntryPoint`，在 `super.onCreate()` 之后访问注入字段。
- `BroadcastReceiver`：直接继承 `android.content.BroadcastReceiver` 时标 `@AndroidEntryPoint` 即可，注入会在 `onReceive()` 开始前由 Hilt 生成代码完成（注意 `BroadcastReceiver.onReceive` 是抽象方法，**不要**直接写 `super.onReceive()`，否则 `javac` 报错；只有在继承了**另一个具体/已标 `@AndroidEntryPoint` 的子类**时才需要调用 `super.onReceive(context, intent)`）。
- 自定义 `View`：标 `@AndroidEntryPoint`；若只用在某个 `Fragment` 内且需要注入 `FragmentScoped` 依赖，额外加 `@WithFragmentBindings`。

---

## 8. 测试篇：三层测试策略与替换技巧

| 测试层级 | 运行环境 | 是否需要 Hilt | 替换方式 | 速度 |
| :--- | :--- | :--- | :--- | :--- |
| **L1：纯 JVM 单元测试** | 本地 JVM | **否** | 直接 `new` 传入 Fake/Mock | 毫秒级 |
| **L2：Robolectric UI 冒烟** | 本地 JVM（模拟 Android） | 是 | `@TestInstallIn` + `HiltTestApplication` | 秒级 |
| **L3：Espresso 插桩测试** | 真机 / 模拟器 | 是 | `@TestInstallIn` + 自定义 `HiltTestRunner` | 分钟级 |

### 8.1 L1：纯 JVM 单元测试（不启动 Hilt）

**【本仓库实码】** `feature/home/src/test/java/com/playhm/android/feature/home/HomeViewModelTest.java`：

```java
public class HomeViewModelTest {
    @Test
    public void initialLoadAndLoadMoreMergeWithDedup() {
        HomeViewModel vm = new HomeViewModel(
            new FakeContentRepositories.FakeHomeRepository(),
            new FakeMineRepository(),
            new FakeAuthRepository(),
            new RecordArticleVisitUseCase(new FakeHistoryRepository()),
            PlayHmExecutors.direct()
        );
        assertFalse(vm.uiState.getValue().isInitialLoading);
        assertEquals(1, vm.uiState.getValue().articles.size());
        vm.loadMore();
        assertEquals(2, vm.uiState.getValue().articles.size());
    }
}
```

### 8.2 L2：Robolectric 全应用冒烟测试（`@TestInstallIn` 全局替换）

**【本仓库实码】** `app/src/test/java/com/playhm/android/smoke/SmokeTestDataModule.java`（节选）：

```java
@Module
@TestInstallIn(
    components = SingletonComponent.class,
    replaces = { DataModule.class, ReaderModule.class, ExecutorsModule.class }
)
public final class SmokeTestDataModule {
    @Provides @Singleton public static PlayHmExecutors executors() { return PlayHmExecutors.direct(); }
    @Provides @Singleton public static HomeRepository home() { return new FakeContentRepositories.FakeHomeRepository(); }
    // ... 其余 Repository 均返回 Fake，ArticleReaderExtractor 返回固定 AST
}
```

测试类 `app/src/test/java/com/playhm/android/smoke/PlayHmAppSmokeTest.java`：

```java
@HiltAndroidTest
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class, sdk = {34})
@LooperMode(LooperMode.Mode.PAUSED)
public class PlayHmAppSmokeTest {
    @Rule public final HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    @Inject SettingsRepository settingsRepository;
    @Inject AuthRepository authRepository;

    @Before
    public void setUp() {
        hiltRule.inject(); // 触发测试类自身的字段注入
    }
}
```

### 8.3 L3：Espresso 插桩测试（自定义 `HiltTestRunner`）

**【本仓库实码】** `app/src/androidTest/java/com/playhm/android/HiltTestRunner.java`：

```java
public final class HiltTestRunner extends AndroidJUnitRunner {
    @Override
    public Application newApplication(ClassLoader cl, String name, Context ctx)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException {
        return super.newApplication(cl, HiltTestApplication.class.getName(), ctx);
    }
}
```

在 `app/build.gradle` 中配置：

```groovy
defaultConfig {
    testInstrumentationRunner = "com.playhm.android.HiltTestRunner"
}
```

再在 `app/src/androidTest/java/com/playhm/android/smoke/InstrumentedSmokeTestModule.java` 中通过 `@TestInstallIn` 替换 `DataModule` 和 `ReaderModule`（注意：插桩测试保留了真实的 `ExecutorsModule` 以贴近真机多线程行为）。

### 8.4 单测局部替换：`@UninstallModules` + `@BindValue`

**【扩展示例】** 如果只想在**某一个**测试类里替换单个依赖，而不影响同 sourceSet 下的其他测试（不需要全局 `@TestInstallIn`）：

```java
@HiltAndroidTest
@UninstallModules(ReaderModule.class)
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class)
public class CustomReaderErrorTest {
    @Rule public final HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    @BindValue
    ArticleReaderExtractor fakeExtractor = (url, force) -> new ReaderExtractResult.Fallback("forced-error");

    @Test
    public void showsFallbackCard() {
        hiltRule.inject();
        // ...
    }
}
```

> **性能提示**：每个使用了 `@UninstallModules` 或 `@BindValue` 的测试类都会让 Hilt 单独生成一份 Component，过多会拖慢测试编译速度；全局共享的 Fake 建议优先使用 `@TestInstallIn`。

### 8.5 测试常见坑

1. **漏配 `testAnnotationProcessor` / `androidTestAnnotationProcessor`**：仅加 `hilt-android-testing` 会导致运行时找不到生成的 `HiltComponents`。
2. **`@TestInstallIn` 放顶层类**：不要把 `@TestInstallIn` 模块嵌套在 `@HiltAndroidTest` 测试类内部，请像本仓库的 `InstrumentedSmokeTestModule.java` 一样放在独立顶层文件中。
3. **`@Rule` 执行顺序**：当测试类同时使用 `HiltAndroidRule` 和 `ActivityScenarioRule`（或 `ComposeTestRule`）时，用 `@Rule(order = 0)` 确保 `HiltAndroidRule` 先于启动 Activity 的规则执行。
4. **Java 通配符导入 `R` 冲突**：`import dagger.hilt.android.testing.*;` 会引入 `dagger.hilt.android.testing.R`，测试类里若用裸 `R.id.xxx`，需要显式添加 `import com.playhm.android.R;`（本仓库 `PlayHmAppSmokeTest.java` 与 `MainInstrumentedSmokeTest.java` 已按此处理）。

---

## 9. 底层原理速览

1. **编译期代码生成（Annotation Processing）**：
   - `hilt-compiler` 扫描所有 `@Module`、`@InstallIn`、`@Inject`、`@HiltViewModel`、`@AndroidEntryPoint`，在各子模块生成轻量级聚合元数据（`hilt_aggregated_deps`）。
   - 在 `:app` 模块汇总所有元数据，生成完整的 `DaggerPlayHmApplication_HiltComponents_SingletonC` 及其子组件，全部依赖查找都在编译期静态展开为普通 Java `new` / 方法调用，**零反射**。
   - 为每个 `@AndroidEntryPoint` 类生成对应的抽象基类（如 `Hilt_MainActivity`、`Hilt_HomeFragment`），在其 `onCreate()` / `onAttach()` 中执行注入。
2. **Gradle 插件字节码插桩（ASM Transform）**：
   - 源码里写的是 `MainActivity extends AppCompatActivity`；Hilt Gradle 插件会在编译期通过字节码改写把它改为 `MainActivity extends Hilt_MainActivity`，因此你无需手写丑陋的 `extends Hilt_MainActivity`。
3. **增量与聚合编译**：
   - `:feature:*` 与 `:core:*` 的元数据独立生成；只有 `:app` 的 `hiltAggregateDeps` / `compileDebugJavaWithJavac` 负责全局依赖图拼装。

---

## 10. 老项目渐进式迁移指南与最佳实践

### 10.1 四阶段渐进式迁移（避免一次性大重构）

1. **阶段 1（基础设施接入）**：在 `build.gradle` 引入 Hilt，在 `Application` 加 `@HiltAndroidApp`。用 `@Module` 包装现有的 `OkHttpClient`、`RoomDatabase`、`SharedPreferences` 等底层单例，**暂时保留旧的 `getInstance()`** 让老代码继续运行。
2. **阶段 2（增量开发规范）**：约定所有**新需求**的 `Activity`/`Fragment` 标 `@AndroidEntryPoint`，`ViewModel` 用 `@HiltViewModel`，业务逻辑优先用 `@Inject` 构造函数。
3. **阶段 3（Repository 接口化与老页翻新）**：趁修改老页面时顺手把直接调单例改为构造函数注入接口，用 `@Binds` 绑定实现；在多模块项目中逐步切断 `:feature` 对 `:core:data` 的直接依赖。
4. **阶段 4（测试与清理）**：引入 `@TestInstallIn` 替代全局静态 Mock，删除过渡期遗留的 `getInstance()` 与 `if (isTest)` 分支。

### 10.2 团队最佳实践 Checklist

- [ ] 优先使用 **构造函数注入**（`@Inject`），不要给自己的类写无意义的 `@Provides`。
- [ ] 接口绑定优先用 **`@Binds`**，第三方库或工厂构造用 **`@Provides`**（Java 中尽量加 `static`）。
- [ ] 默认**不加 Scope**，确认需要共享或昂贵初始化时再加最小合适的作用域。
- [ ] 需要 `Context` 时始终标注 `@ApplicationContext` 或 `@ActivityContext`。
- [ ] 同类型多实例**必用 `@Qualifier`**，并给限定符起清晰语义名（如 `@WanApiOkHttp` / `@PlainExternalOkHttp`）。
- [ ] `@Module` 按职责与测试替换边界拆分（如将 `ExecutorsModule` 独立于 `NetworkModule`）。
- [ ] 纯 JVM 领域/公共模块（如 `:core:domain`）只依赖 `javax.inject`，不引入 Hilt Android 依赖。
- [ ] `ViewModel` 尽量保持可直接在 JVM 上 `new`，单测不启动 Hilt。
- [ ] 避免在 `Application`/`Activity` 的 `super.onCreate()` 之前读取 `@Inject` 字段。
- [ ] `Fragment` 使用 `@HiltViewModel` 或 `@Inject` 时，记得把 `Fragment` 和其宿主 `Activity` 都标上 `@AndroidEntryPoint`。

---

## 11. 常见报错排查速查表

| 报错关键词 / 现象 | 常见原因 | 解决方法 |
| :--- | :--- | :--- |
| `[Dagger/MissingBinding] Foo cannot be provided without an @Provides-annotated method` | `Foo` 是接口未写 `@Binds`；或是类漏写 `@Inject` 构造；或 `@Module` 漏加 `@InstallIn`；或 `:app` 未依赖提供该实现的模块；或限定符 `@Qualifier` 不匹配 | 补齐 `@Inject` / `@Binds` / `@Provides`，检查 `:app` 依赖与 `@Qualifier` 是否一致 |
| `[Dagger/DuplicateBindings] Foo is bound multiple times` | 同一类型提供了两次且未用 `@Qualifier` 区分；或测试 `@TestInstallIn` 漏写了 `replaces` | 添加 `@Qualifier` 区分，或在 `@TestInstallIn(replaces = ...)` 中声明被替换模块 |
| `[Dagger/IncompatibleScope]` | `@Provides` / `@Binds` 的 Scope 与 `@InstallIn` 的 Component 不匹配（如 `ActivityComponent` 里标了 `@Singleton`） | 对照第 5.2 节修改 Scope 或 Component |
| `[Dagger/DependencyCycle]` | `A -> B -> A` 循环依赖 | 优先拆出公共类 `C` 消除循环；确实无法拆分时，在其中一方改为注入 `Provider<T>` 或 `Lazy<T>` |
| `Dagger does not support injection into private fields` | `@Inject` 字段声明为了 `private` 或 `final` | 去掉 `private` / `final`（Java 推荐包级可见） |
| `Hilt Fragments must be attached to an @AndroidEntryPoint Activity` | `Fragment` 标了 `@AndroidEntryPoint`，但宿主 `Activity` 没标 | 给宿主 `Activity`（及父 `Fragment`）加上 `@AndroidEntryPoint` |
| `Cannot create an instance of class XxxViewModel` | 漏加 `@HiltViewModel`；或 `ViewModel` 构造函数漏加 `@Inject`；或调用方 Activity/Fragment 漏加 `@AndroidEntryPoint` | 补齐三处注解 |
| `A @Module may not contain both non-static and abstract binding methods` | 同一 Java `abstract class` 模块里 `@Binds` 与非 `static` `@Provides` 混用 | 将 `@Provides` 方法改为 `static` |
| 运行时 `@Inject` 字段 `NullPointerException` | 在 `super.onCreate()` / `super.onAttach()` / `hiltRule.inject()` 之前访问了字段 | 移至 `super.*` 或 `hiltRule.inject()` 之后 |
| `Hilt test, Xxx, cannot use a @HiltAndroidApp application` | Robolectric 测试未指定 `@Config(application = HiltTestApplication.class)`，或插桩测试未配置 `HiltTestRunner` | 按第 8.2 / 8.3 节配置测试 Application / Runner |
