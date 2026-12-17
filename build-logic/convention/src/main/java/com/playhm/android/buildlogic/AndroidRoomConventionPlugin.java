package com.playhm.android.buildlogic;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;

public class AndroidRoomConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        VersionCatalog libs = ProjectExtensions.libs(target);
        var deps = target.getDependencies();
        deps.add("implementation", libs.findLibrary("room.runtime").orElseThrow());
        deps.add("annotationProcessor", libs.findLibrary("room.compiler").orElseThrow());
    }
}
