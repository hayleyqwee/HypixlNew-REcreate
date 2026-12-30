plugins {
    java
}

group = "net.swofty"
version = "3.0"

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    maven("https://jitpack.io")
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
    maven("https://repo.viaversion.com")
}

dependencies {
    testImplementation(project(":type.island"))
    implementation(project(":commons"))
    implementation(project(":packer"))
    implementation(project(":proxy.api"))
    implementation(project(":type.generic"))
    implementation(libs.mongodb.bson)
    implementation(libs.mongodb.driver.sync)
    implementation(libs.jedis)
    implementation(libs.tinylog.api)
    implementation(libs.tinylog.impl)
    implementation(libs.minestom) {
        exclude(group = "org.jboss.shrinkwrap.resolver", module = "shrinkwrap-resolver-depchain")
    }
    implementation(libs.polar)
    implementation(libs.fastutil)
    implementation(libs.snakeyaml)
    implementation(libs.kotlin.stdlib)
}

tasks.processResources {
    from(rootProject.file("configuration/skyblock/Minestom.fairysouls.yml"))
    from(rootProject.file("configuration/skyblock/Minestom.regions.yml"))
    from(rootProject.file("configuration/skyblock/Minestom.crystals.yml"))
}

val itemPresentationTest by tasks.registering(Test::class) {
    inputs.dir(rootProject.file("configuration/skyblock"))
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    useJUnitPlatform()
    filter.includeTestsMatching("*ItemPresentationTest")
    filter.includeTestsMatching("*MasterStarsAttributeTest")
    filter.includeTestsMatching("*ReforgeTest")
    filter.includeTestsMatching("*ProfileRecipeTest")
    filter.includeTestsMatching("*FishingGameplayTest")
    filter.includeTestsMatching("*AccessorySelectionTest")
    filter.includeTestsMatching("*JacobusPurchaseTest")
    filter.includeTestsMatching("*ApexPredatorAbilityTest")
}

val soloMarketTest by tasks.registering(Test::class) {
    inputs.property("liveFixture", providers.environmentVariable("SOLO_MARKET_LIVE_FIXTURE").orElse(""))
    inputs.dir(rootProject.file("configuration/skyblock"))
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    useJUnitPlatform()
    filter.includeTestsMatching("*SoloMarket*Test")
}

val collectionTest by tasks.registering(Test::class) {
    inputs.dir(rootProject.file("configuration/skyblock/collections"))
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    useJUnitPlatform()
    filter.includeTestsMatching("net.swofty.type.skyblockgeneric.collection.*Test")
}

tasks.test {
    dependsOn(itemPresentationTest, soloMarketTest, collectionTest)
    exclude("net/swofty/type/skyblockgeneric/collection/**")
    exclude("**/ItemPresentationTest.class", "**/ReforgeTest.class", "**/ProfileRecipeTest.class", "**/FishingGameplayTest.class", "**/AccessorySelectionTest.class", "**/JacobusPurchaseTest.class", "**/SoloMarket*Test.class")
    exclude("**/ApexPredatorAbilityTest.class", "**/MasterStarsAttributeTest.class")
}

val islandLifecycleTest by tasks.registering(Test::class) {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = layout.buildDirectory.dir("island-lifecycle-fixture").get().asFile
    doFirst { workingDir.mkdirs() }
    useJUnitPlatform()
    filter.includeTestsMatching("*IslandLifecycleTest")
}

tasks.test {
    dependsOn(islandLifecycleTest)
    exclude("**/IslandLifecycleTest.class")
}

val profileCreationTest by tasks.registering(Test::class) {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    inputs.dir(rootProject.file("configuration/skyblock"))
    useJUnitPlatform()
    filter.includeTestsMatching("*ProfileCreationPersistenceTest")
}

tasks.test {
    dependsOn(profileCreationTest)
    exclude("**/ProfileCreationPersistenceTest.class")
    exclude("**/ProfileRedisPersistenceTest.class")
}

val profileRedisWriteTest by tasks.registering(Test::class) {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    useJUnitPlatform()
    filter.includeTestsMatching("*ProfileRedisPersistenceTest")
    systemProperty("profileFixturePhase", "write")
    outputs.upToDateWhen { false }
}

val profileRedisReadTest by tasks.registering(Test::class) {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = rootProject.projectDir
    useJUnitPlatform()
    filter.includeTestsMatching("*ProfileRedisPersistenceTest")
    systemProperty("profileFixturePhase", "read")
    mustRunAfter(profileRedisWriteTest)
    outputs.upToDateWhen { false }
}
