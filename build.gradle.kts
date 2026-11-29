plugins {
    alias(libs.plugins.android).apply(false)
    alias(libs.plugins.ksp).apply(false)
    alias(libs.plugins.detekt).apply(false)
}

// Pin patched releases of vulnerable transitive dependencies on the buildscript classpath.
// AGP 9.5.3 pulls jdom2 2.0.6 via jetifier-processor (GHSA-2363-cqg2-863c),
// jose4j 0.9.5 via bundletool (GHSA-3677-xxcr-wjqv) and commons-lang3 3.16.0
// via commons-compress (GHSA-j288-q9x7-2f5v). No AGP change, no APK impact.
buildscript {
    configurations.classpath {
        resolutionStrategy.force(
            "org.jdom:jdom2:2.0.6.1",
            "org.bitbucket.b_c:jose4j:0.9.6",
            "org.apache.commons:commons-lang3:3.18.0",
        )
    }
}
