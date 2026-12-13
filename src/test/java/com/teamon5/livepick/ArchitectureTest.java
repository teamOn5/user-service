package com.teamon5.livepick;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaRepository;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaRepository;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureTest {

    private final JavaClasses importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.teamon5.livepick");

    @Test
    void domainDoesNotKnowJpaOrWeb() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("..profile.domain..", "..dashboard.domain..", "..address.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..application..",
                        "..adapter..",
                        "jakarta.persistence..",
                        "org.springframework.web..",
                        "org.springframework.data..",
                        "org.springframework.transaction.."
                );
        rule.check(importedClasses);
    }

    @Test
    void applicationDoesNotDependOnAdapters() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage(
                        "..profile.application..", "..dashboard.application..", "..address.application..")
                .should().dependOnClassesThat().resideInAnyPackage("..adapter..");
        rule.check(importedClasses);
    }

    @Test
    void controllerDoesNotCallRepository() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage(
                        "..profile.adapter.in..", "..dashboard.adapter.in..", "..address.adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage("..adapter.out..");
        rule.check(importedClasses);
    }

    @Test
    void profileWriteMethodsAreTransactional() {
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("UpdateProfileService")
                .and().haveName("update")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("ApplyDashboardEventService")
                .and().haveName("apply")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("OpenProfileService")
                .and().haveName("open")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("AddAddressService")
                .and().haveName("add")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("UpdateAddressService")
                .and().haveName("update")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("DeleteAddressService")
                .and().haveName("delete")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
        methods()
                .that().areDeclaredInClassesThat().haveSimpleName("ChangeDefaultAddressService")
                .and().haveName("changeDefault")
                .should().beAnnotatedWith(Transactional.class)
                .check(importedClasses);
    }

    @Test
    void authTypesAndSecretFieldsAreGone() {
        for (JavaClass javaClass : importedClasses) {
            String simpleName = javaClass.getSimpleName().toLowerCase();
            assertTrue(!simpleName.contains("jwt") && !simpleName.contains("otp")
                    && !simpleName.contains("password") && !simpleName.contains("refreshtoken")
                    && !simpleName.contains("gradeassignment")
                    && !simpleName.contains("gradelabel"), javaClass.getName());
            for (JavaField field : javaClass.getFields()) {
                String fieldName = field.getName().toLowerCase();
                assertTrue(!fieldName.contains("password") && !fieldName.contains("refreshtoken")
                        && !fieldName.contains("otp") && !fieldName.contains("gradelabel"), javaClass.getName() + "." + field.getName());
            }
        }
    }

    @Test
    void profileLookupUsesAccountUuidOnly() {
        for (Class<?> repository : List.of(ProfileJpaRepository.class, SellerProfileJpaRepository.class)) {
            Set<String> names = Arrays.stream(repository.getDeclaredMethods())
                    .map(Method::getName)
                    .collect(Collectors.toSet());
            assertEquals(Set.of("findByAccountUuid", "findLockedByAccountUuid"), names, repository.getSimpleName());
        }
    }
}
