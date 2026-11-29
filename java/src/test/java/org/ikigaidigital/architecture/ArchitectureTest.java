package org.ikigaidigital.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("org.ikigaidigital");

    @Test
    void domain_dependsOnlyOnTheJdk() {
        classes().that().resideInAPackage("org.ikigaidigital.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("org.ikigaidigital.domain..", "java..")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void application_dependsOnlyOnTheDomainAndTheLegacyClasses() {
        classes().that().resideInAPackage("org.ikigaidigital.application..")
                .should().onlyDependOnClassesThat(
                        resideInAnyPackage("org.ikigaidigital.application..", "org.ikigaidigital.domain..", "java..",
                                // @Transactional, with the enums of its attributes
                                "org.springframework.transaction.annotation..")
                                .or(belongToAnyOf(TimeDeposit.class, TimeDepositCalculator.class)))
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void persistenceEntitiesAndMappers_stayInsideTheAdapter() {
        classes().that().resideInAnyPackage(
                        "org.ikigaidigital.adapter.out.persistence.entity..",
                        "org.ikigaidigital.adapter.out.persistence.mapper..")
                .should().onlyHaveDependentClassesThat().resideInAPackage("org.ikigaidigital.adapter.out.persistence..")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void legacyClasses_dependOnlyOnTheDomain() {
        classes().that().belongToAnyOf(TimeDeposit.class, TimeDepositCalculator.class)
                .should().onlyDependOnClassesThat(resideInAnyPackage("org.ikigaidigital.domain..", "java..")
                        .or(belongToAnyOf(TimeDeposit.class, TimeDepositCalculator.class)))
                .check(PRODUCTION_CLASSES);
    }
}
