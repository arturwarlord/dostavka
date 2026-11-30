buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:9.6.0")
    }
}

plugins {
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}
