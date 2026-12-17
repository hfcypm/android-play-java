package com.playhm.android.buildlogic;

import com.android.build.api.dsl.CommonExtension;
import com.android.build.api.dsl.UnitTestOptions;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.tasks.testing.Test;

final class JavaAndroid {
    private JavaAndroid() {
    }

    static void configureJavaAndroid(Project project, CommonExtension<?, ?, ?, ?, ?, ?> ext) {
        ext.setCompileSdk(AndroidBuildConfig.COMPILE_SDK);
        ext.getDefaultConfig().setMinSdk(AndroidBuildConfig.MIN_SDK);

        ext.getCompileOptions().setSourceCompatibility(JavaVersion.VERSION_17);
        ext.getCompileOptions().setTargetCompatibility(JavaVersion.VERSION_17);
        ext.getCompileOptions().setCoreLibraryDesugaringEnabled(true);

        ext.getPackaging().getResources().getExcludes().add("/META-INF/{AL2.0,LGPL2.1}");

        project.getTasks().withType(JavaCompile.class).configureEach(task -> {
            task.getOptions().setEncoding("UTF-8");
        });

        VersionCatalog libs = ProjectExtensions.libs(project);
        project.getDependencies().add(
            "coreLibraryDesugaring",
            libs.findLibrary("android.desugarJdkLibs").orElseThrow()
        );
        project.getDependencies().add(
            "api",
            libs.findLibrary("androidx.annotation").orElseThrow()
        );
    }

    static void configureUnitTests(Project project, UnitTestOptions unitTests) {
        unitTests.setIncludeAndroidResources(true);
        unitTests.setReturnDefaultValues(true);
        project.getTasks().withType(Test.class).configureEach(test -> {
            test.systemProperty(
                "robolectric.dependency.repo.url",
                "https://maven-central.storage-download.googleapis.com/maven2/"
            );
            test.systemProperty("robolectric.dependency.repo.id", "gcs-maven-central");
            test.setMaxHeapSize("2g");
        });
    }

    static void configureJavaJvm(Project project) {
        project.getExtensions().configure(JavaPluginExtension.class, java -> {
            java.setSourceCompatibility(JavaVersion.VERSION_17);
            java.setTargetCompatibility(JavaVersion.VERSION_17);
        });
        project.getTasks().withType(JavaCompile.class).configureEach(task -> {
            task.getOptions().setEncoding("UTF-8");
        });
    }
}
