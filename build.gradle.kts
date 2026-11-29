plugins {
    alias(libs.plugins.android).apply(false)
    alias(libs.plugins.ksp).apply(false)
    alias(libs.plugins.detekt).apply(false)
}

// AGP still pulls jetifier-processor -> jdom2 2.0.6 onto the buildscript classpath.
// Pin the patched JDOM release without changing the Android Gradle Plugin version.
// Pin patched releases of vulnerable transitive dependencies on the buildscript classpath.
// AGP 9.5.3 still pulls jdom2 2.0.6 via jetifier-processor (GHSA-2363-cqg2-863c)
// and jose4j 0.9.5 via bundletool (GHSA-3677-xxcr-wjqv). No AGP change, no APK impact.
buildscript {
    configurations.classpath {
        resolutionStrategy.force(
            "org.jdom:jdom2:2.0.6.1",
            "org.bitbucket.b_c:jose4j:0.9.6",
        )
    }
}
