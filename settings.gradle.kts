pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

// JDK بيتظبط من الـworkflow (setup-java 21)، فمش محتاجين auto-provisioning
// من Gradle Plugin Portal — الـresolver ده كان بيوقف البناء لما البوابة تبقى مش متاحة

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "ترتيلي"

include(":app")
