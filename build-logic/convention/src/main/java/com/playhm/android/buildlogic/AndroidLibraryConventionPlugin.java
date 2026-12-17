package com.playhm.android.buildlogic;

import com.android.build.api.dsl.LibraryExtension;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;

public class AndroidLibraryConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        target.getPluginManager().apply("com.android.library");

        target.getExtensions().configure(LibraryExtension.class, ext -> {
            JavaAndroid.configureJavaAndroid(target, ext);
            ext.getTestOptions().setTargetSdk(AndroidBuildConfig.TARGET_SDK);
            ext.getLint().setTargetSdk(AndroidBuildConfig.TARGET_SDK);
            ext.getDefaultConfig().setTestInstrumentationRunner("androidx.test.runner.AndroidJUnitRunner");
            if (target.file("consumer-rules.pro").exists()) {
                ext.getDefaultConfig().consumerProguardFiles("consumer-rules.pro");
            }
            ext.getTestOptions().setAnimationsDisabled(true);
            JavaAndroid.configureUnitTests(target, ext.getTestOptions().getUnitTests());
        });

        VersionCatalog libs = ProjectExtensions.libs(target);
        target.getDependencies().add("implementation", libs.findLibrary("timber").orElseThrow());
        target.getDependencies().add("testImplementation", libs.findLibrary("junit4").orElseThrow());
        target.getDependencies().add("testImplementation", libs.findLibrary("truth").orElseThrow());
    }
}
