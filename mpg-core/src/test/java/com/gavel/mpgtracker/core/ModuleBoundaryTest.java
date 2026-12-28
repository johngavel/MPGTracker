/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {

  @Test
  @DisplayName("mpg-core must never depend on Android, Swing, AWT UI, or JavaFX packages")
  void appCore_mustRemainPureJava_withoutUiOrAndroidDependencies() {
    JavaClasses imported =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.gavel.mpgtracker.core");

    noClasses()
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("android..", "androidx..", "javax.swing..", "java.awt..", "javafx..")
        .check(imported);
  }
}
