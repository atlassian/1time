package com.atlassian.onetime

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File
import java.lang.module.ModuleFinder
import java.nio.file.Files
import java.util.jar.JarFile

class ModuleNameTest : FunSpec() {
  init {
    test("the published jar has a stable automatic module name") {
      val jar = File(System.getProperty("onetime.jar"))
      JarFile(jar).use {
        it.manifest.mainAttributes.getValue("Automatic-Module-Name") shouldBe "onetime"
      }
      val renamed = Files.createTempDirectory("onetime-module-test").resolve("renamed.jar")
      try {
        Files.copy(jar.toPath(), renamed)
        ModuleFinder.of(renamed).findAll().single().descriptor().name() shouldBe "onetime"
      } finally {
        Files.deleteIfExists(renamed)
        Files.deleteIfExists(renamed.parent)
      }
    }
  }
}
