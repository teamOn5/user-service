package com.teamon5.livepick;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private final JavaClasses importedClasses = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("com.teamon5.livepick");

    @Test
    void domainShouldNotDependOnOuterLayersOrFrameworks() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("..auth.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..application..",
                "..adapter..",
                "..global..",
                "org.springframework..",
                "jakarta.persistence.."
            )
            .allowEmptyShould(true);
        rule.check(importedClasses);
    }

    @Test
    void applicationShouldNotDependOnAdapters() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("..auth.application..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter..")
            .allowEmptyShould(true);
        rule.check(importedClasses);
    }

    @Test
    void inboundAdapterShouldNotDependOnOutboundAdapter() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("..auth.adapter.in..")
            .should().dependOnClassesThat().resideInAnyPackage("..auth.adapter.out..")
            .allowEmptyShould(true);
        rule.check(importedClasses);
    }
}
