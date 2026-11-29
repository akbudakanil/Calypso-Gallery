plugins {
    alias(libs.plugins.android).apply(false)
    alias(libs.plugins.ksp).apply(false)
    alias(libs.plugins.detekt).apply(false)
}

// Pin patched releases of vulnerable transitive dependencies on the buildscript classpath.
// AGP 9.5.3 pulls jdom2 2.0.6 via jetifier-processor (GHSA-2363-cqg2-863c),
// jose4j 0.9.5 via bundletool (GHSA-3677-xxcr-wjqv), commons-lang3 3.16.0
// via commons-compress (GHSA-j288-q9x7-2f5v) and BouncyCastle 1.80.2
// (GHSA-qp49-qgx5-5m26, patched in 1.85). We align on 1.87, the version already
// used by the project's own tests, Guava 33.4.0-jre via AGP commons
// (GHSA-xxph-c9ww-hj94) and httpclient 4.5.6 via httpmime (GHSA-7r82-7xv7-xcpj;
// already resolved to 4.5.14, pinned explicitly to clear the stale advisory).
// The Kotlin Gradle plugin is otherwise only transitive via AGP, so pin its currently
// resolved version explicitly (GHSA-r937-wjx7-w2jp is fixed in 2.4.20; wait for stable).
// No AGP change, no APK impact.
buildscript {
    configurations.classpath {
        resolutionStrategy.force(
            "org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21",
            "org.jdom:jdom2:2.0.6.1",
            "org.bitbucket.b_c:jose4j:0.9.6",
            "org.apache.commons:commons-lang3:3.18.0",
            "org.bouncycastle:bcprov-jdk18on:1.87",
            "org.bouncycastle:bcpkix-jdk18on:1.87",
            "org.bouncycastle:bcutil-jdk18on:1.87",
            "com.google.guava:guava:33.7.2-jre",
            "org.apache.httpcomponents:httpclient:4.5.14",
        )
    }
}
