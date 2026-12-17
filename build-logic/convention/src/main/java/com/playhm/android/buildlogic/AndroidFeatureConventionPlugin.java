package com.playhm.android.buildlogic;

import java.util.Map;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;

public class AndroidFeatureConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        target.getPluginManager().apply("playhm.android.library.viewbinding");
        target.getPluginManager().apply("playhm.hilt");

        var deps = target.getDependencies();
        deps.add("implementation", deps.project(Map.of("path", ":core:common")));
        deps.add("implementation", deps.project(Map.of("path", ":core:model")));
        deps.add("implementation", deps.project(Map.of("path", ":core:domain")));
        deps.add("implementation", deps.project(Map.of("path", ":core:designsystem")));
        deps.add("implementation", deps.project(Map.of("path", ":core:ui")));

        VersionCatalog libs = ProjectExtensions.libs(target);
        String[] implLibs = {
            "androidx.core",
            "androidx.appcompat",
            "androidx.activity",
            "androidx.fragment",
            "androidx.lifecycle.runtime",
            "androidx.lifecycle.viewmodel",
            "androidx.lifecycle.viewmodel.savedstate",
            "androidx.lifecycle.livedata",
            "androidx.navigation.fragment",
            "androidx.navigation.ui",
            "androidx.recyclerview",
            "androidx.swiperefreshlayout",
            "androidx.constraintlayout",
            "google.material",
            "glide",
        };
        for (String alias : implLibs) {
            deps.add("implementation", libs.findLibrary(alias).orElseThrow());
        }

        deps.add("testImplementation", deps.project(Map.of("path", ":core:testing")));
    }
}
