package com.playhm.android.buildlogic;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;

public class JvmLibraryConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        target.getPluginManager().apply("java-library");
        JavaAndroid.configureJavaJvm(target);

        VersionCatalog libs = ProjectExtensions.libs(target);
        target.getDependencies().add("api", libs.findLibrary("androidx.annotation").orElseThrow());
        target.getDependencies().add("testImplementation", libs.findLibrary("junit4").orElseThrow());
        target.getDependencies().add("testImplementation", libs.findLibrary("truth").orElseThrow());
    }
}
