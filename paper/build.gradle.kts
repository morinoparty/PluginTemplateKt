/*
 * Written in 2026 by Nikomaru <nikomaru@nikomaru.dev>
 *
 * To the extent possible under law, the author(s) have dedicated all copyright and related and neighboring rights to this software to the public domain worldwide.This software is distributed without any warranty.
 *
 * You should have received a copy of the CC0 Public Domain Dedication along with this software.
 * If not, see <http://creativecommons.org/publicdomain/zero/1.0/>.
 */

import java.time.Duration

plugins {
    java
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
    alias(libs.plugins.resource.factory)
}

group = "party.morino"
version = project.version.toString()

dependencies {
    implementation(project(":common"))
    implementation(project(":api"))
    compileOnly(libs.paper.api)

    implementation(libs.bundles.commands.paper)
    // cloud-kotlin-coroutines が推移的に持ち込む kotlin-reflect は古い版 (2.0.x) になるため、stdlib と同じ版にそろえる
    implementation(libs.kotlin.reflect)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bundles.coroutines.bukkit)

    // JARにバンドル
    implementation(libs.koin.core)

    // テスト依存関係
    testImplementation(libs.paper.api)
    testImplementation(libs.bundles.junit.jupiter)
    testImplementation(libs.bundles.koin.test)
    testImplementation(libs.mockk)
    testImplementation(libs.mock.bukkit)
}

// in-game テスト (fukurou)。実際の Paper サーバーとバニラクライアントを動かすため、`build` には含めず CI で実行する。
// fukurou はこのテストスイートの依存にだけ入れるので、プラグインの JAR や paper-libraries.txt には入らない
testing {
    suites {
        register<JvmTestSuite>("gameTest") {
            // fukurou v3 は JUnit 6 を前提にしている
            useJUnitJupiter(libs.versions.junit)
            dependencies {
                implementation(libs.fukurou)
                // JUnit 6 が suspend のテストメソッドを呼ぶには kotlinx-coroutines-core が要る
                implementation(libs.kotlinx.coroutines.core)
                runtimeOnly(libs.junit.platform.launcher)
            }
            targets.configureEach {
                testTask.configure {
                    description = "Runs the in-game tests with fukurou (needs Xvfb, xdotool, xmodmap and Mesa)"
                    // CI は build-gradle ジョブの JAR を -Pfukurou.plugin.pluginname で渡す。無ければここで shadowJar を作る
                    val prebuilt = providers.gradleProperty("fukurou.plugin.pluginname")
                    if (!prebuilt.isPresent) dependsOn(tasks.shadowJar)
                    val pluginJar =
                        prebuilt.orElse(tasks.shadowJar.flatMap { it.archiveFile }.map { it.asFile.absolutePath })
                    // -Pfukurou.* をすべてシステムプロパティとして渡す (minecraftVersion, paperChannel, acceptEula, outDir など)
                    val forwarded = providers.gradlePropertiesPrefixedBy("fukurou.")
                    jvmArgumentProviders.add(
                        CommandLineArgumentProvider {
                            forwarded.get().filterKeys { it != "fukurou.plugin.pluginname" }.map { (k, v) -> "-D$k=$v" } +
                                "-Dfukurou.plugin.pluginname=${pluginJar.get()}"
                        },
                    )
                    // 出力先と作業ディレクトリの既定値 (-Pfukurou.outDir / FUKUROU_OUT_DIR があればそちらが優先される)
                    systemProperty("fukurou.outDir.default", layout.buildDirectory.dir("fukurou/out").get().asFile.absolutePath)
                    systemProperty("fukurou.workDir.default", layout.buildDirectory.dir("fukurou/work").get().asFile.absolutePath)
                    // サーバーのリースとメモリ予算は 1 つの JVM を前提にしている
                    maxParallelForks = 1
                    forkEvery = 0
                    maxHeapSize = "512m"
                    // 実機テストは入力が同じでも結果が変わり、バージョンなどは -P で渡るので、
                    // UP-TO-DATE にもビルドキャッシュからの復元にもしない
                    outputs.upToDateWhen { false }
                    outputs.cacheIf { false }
                    // CI の timeout-minutes (30) より短くし、強制終了の前に JUnit の XML と result.json を書き終える
                    timeout.set(Duration.ofMinutes(25))
                    testLogging {
                        showStandardStreams = true
                        events("passed", "skipped", "failed")
                        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                    }
                }
            }
        }
    }
}

// JAR に同梱する依存。これ以外の runtimeClasspath の外部依存は PluginNameLoader が実行時に Paper に取得させる
fun isBundled(
    group: String,
    version: String,
): Boolean =
    // common / api モジュール
    group == "party.morino" ||
        // スナップショット版 (cloud など) は Paper が参照する Maven Central のミラーにない
        version.endsWith("-SNAPSHOT")

// runtimeClasspath のうち同梱しない外部依存 (KMP は解決済みの -jvm アーティファクトになる)
val runtimeLibraries =
    configurations.runtimeClasspath.map { configuration ->
        configuration.incoming.artifacts.artifacts
            .mapNotNull { it.id.componentIdentifier as? ModuleComponentIdentifier }
            .filterNot { isBundled(it.group, it.version) }
            .map { "${it.group}:${it.module}:${it.version}" }
            .distinct()
    }

// PluginNameLoader が読み込むライブラリ一覧をリソースとして生成する
val generatePaperLibraries by tasks.registering {
    val libraries = runtimeLibraries
    val outputDirectory = layout.buildDirectory.dir("generated/paper-libraries")
    // 依存が変わったときだけ再生成されるようにする
    inputs.property("libraries", libraries)
    outputs.dir(outputDirectory)
    doLast {
        outputDirectory.get().file("paper-libraries.txt").asFile.writeText(libraries.get().joinToString("\n"))
    }
}

sourceSets.main {
    resources.srcDir(generatePaperLibraries)
}

tasks {
    build {
        dependsOn("shadowJar")
    }
    shadowJar {
        // Paper が実行時に取得するので同梱しない
        dependencies {
            exclude { !isBundled(it.moduleGroup, it.moduleVersion) }
        }
        // 同梱する依存 (cloud のスナップショット版など) のうち、どこからも参照されないクラスを落として JAR を小さくする。
        // 外部プラグインが使う api と、共通コードの common はすべて残す
        minimize {
            exclude(project(":api"))
            exclude(project(":common"))
        }
        // cloud-annotations に含まれるコンパイル時のアノテーションプロセッサーは実行時に使わない
        exclude("org/incendo/cloud/annotations/processing/**")
        exclude("META-INF/services/javax.annotation.processing.Processor")
        exclude("META-INF/gradle/incremental.annotation.processors")
    }
    test {
        useJUnitPlatform()
        testLogging {
            showStandardStreams = true
            events("passed", "skipped", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }
    runServer {
        minecraftVersion("26.2")
    }
}

sourceSets.main {
    resourceFactory {
        paperPluginYaml {
            name = rootProject.name
            version = project.version.toString()
            website = "https://github.com/morinoparty/PluginTemplateKt"
            main = "$group.pluginname.paper.PluginName"
            bootstrapper = "$group.pluginname.paper.PluginNameBootstrap"
            loader = "$group.pluginname.paper.PluginNameLoader"
            apiVersion = "26.2"
        }
    }
}
