package com.playhm.android.buildlogic;

import org.gradle.api.Project;
import org.gradle.api.artifacts.VersionCatalog;
import org.gradle.api.artifacts.VersionCatalogsExtension;

final class ProjectExtensions {
    private ProjectExtensions() {
    }

    static VersionCatalog libs(Project project) {
        return project.getExtensions()
            .getByType(VersionCatalogsExtension.class)
            .named("libs");
    }
}
