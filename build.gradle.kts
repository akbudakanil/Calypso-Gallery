plugins {
    alias(libs.plugins.android).apply(false)
    alias(libs.plugins.ksp).apply(false)
    alias(libs.plugins.detekt).apply(false)
}

// AGP still pulls jetifier-processor -> jdom2 2.0.6 onto the buildscript classpath.
// Pin the patched JDOM release without changing the Android Gradle Plugin version.
buildscript {
    configurations.classpath {
        resolutionStrategy.force("org.jdom:jdom2:2.0.6.1")
    }
}
