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
