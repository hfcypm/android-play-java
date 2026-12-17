package com.playhm.android.buildlogic;

import com.android.build.api.dsl.ApplicationExtension;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class AndroidApplicationConventionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project target) {
        target.getPluginManager().apply("com.android.application");

        target.getExtensions().configure(ApplicationExtension.class, ext -> {
            JavaAndroid.configureJavaAndroid(target, ext);
            ext.getDefaultConfig().setTargetSdk(AndroidBuildConfig.TARGET_SDK);
            ext.getDefaultConfig().setTestInstrumentationRunner("androidx.test.runner.AndroidJUnitRunner");
            ext.getBuildFeatures().setViewBinding(true);
            ext.getBuildFeatures().setBuildConfig(true);
            ext.getTestOptions().setAnimationsDisabled(true);
            JavaAndroid.configureUnitTests(target, ext.getTestOptions().getUnitTests());
        });
    }
}
