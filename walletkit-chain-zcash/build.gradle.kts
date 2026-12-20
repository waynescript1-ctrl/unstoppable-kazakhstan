plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.kotlin.serialization)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

android {
    namespace = "io.horizontalsystems.walletkit.chain.zcash"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":walletkit"))

    api(libs.zcash.android.sdk)
    implementation(libs.zcash.android.backend)
    implementation(libs.zcash.android.slipstream)
    implementation(libs.zcash.android.lightwallet.client)

    testImplementation(libs.junit)
}

// Forward -PupdateParityFixture=true to the test JVM so ChainBehaviorParityTest can
// regenerate its golden fixture (see docs/Walletkit-Modularization-Plan.md).
tasks.withType<Test>().configureEach {
    systemProperty(
        "updateParityFixture",
        providers.gradleProperty("updateParityFixture").getOrElse("false")
    )
}

// Aq1VectorsTest reads its cases from the AQ1 format document: an edit there reruns the tests.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.file("docs/AQ1.md")).withPropertyName("aq1Vectors").withPathSensitivity(PathSensitivity.RELATIVE)
}

// verifyPayments: every order of a cashier's journal checked against the chain in one command
// (docs/VERIFY_PAYMENTS.md). Runs the JVM code of this module, no device:
//   ./gradlew :walletkit-chain-zcash:verifyPayments -Pjournal=<z-report.csv> -Pchain=<list-tx.txt> [-Ptip=<height>] [-PminConf=<n>]
tasks.register<JavaExec>("verifyPayments") {
    group = "verification"
    description = "Checks every order of a cashier journal against a viewing key's view of the chain"
    dependsOn("compileDebugKotlin")
    val runtime = configurations.named("debugUnitTestRuntimeClasspath").get().incoming.artifactView {
        attributes { attribute(Attribute.of("artifactType", String::class.java), "android-classes-jar") }
    }.files
    classpath = files(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) + runtime
    mainClass.set("io.horizontalsystems.walletkit.tools.VerifyPaymentsMainKt")
    workingDir = rootProject.projectDir
    isIgnoreExitValue = false
    val names = listOf("journal", "chain", "tip", "minConf")
    args(names.flatMap { name -> providers.gradleProperty(name).orNull?.let { listOf("--$name", it) } ?: emptyList() })
}
