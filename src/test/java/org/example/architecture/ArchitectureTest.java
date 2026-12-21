package org.example.architecture;

import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import static org.junit.jupiter.api.Assertions.*;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

import org.example.Application;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;

class ArchitectureTest {
    private static List<ArchRule> rules(String root) {
        String shared = root + ".shared",
                domain = root + ".domain.*",
                app = root + ".application",
                web = root + ".controller",
                infra = root + ".infrastructure",
                framework = root + ".framework";
        return List.of(
                classes()
                        .should()
                        .resideInAnyPackage(shared, domain, app, web, infra, framework)
                        .orShould()
                        .haveFullyQualifiedName(root + ".Application")
                        .orShould()
                        .haveFullyQualifiedName(root + ".package-info"),
                layeredArchitecture()
                        .consideringOnlyDependenciesInLayers()
                        .withOptionalLayers(true)
                        .layer("Shared")
                        .definedBy(shared)
                        .layer("Domain")
                        .definedBy(domain)
                        .layer("Application")
                        .definedBy(app)
                        .layer("Controller")
                        .definedBy(web)
                        .layer("Infrastructure")
                        .definedBy(infra)
                        .layer("Framework")
                        .definedBy(framework)
                        .whereLayer("Shared")
                        .mayNotAccessAnyLayer()
                        .whereLayer("Domain")
                        .mayOnlyAccessLayers("Shared")
                        .whereLayer("Application")
                        .mayOnlyAccessLayers("Shared", "Domain")
                        .whereLayer("Controller")
                        .mayOnlyAccessLayers("Shared", "Domain", "Application", "Framework")
                        .whereLayer("Infrastructure")
                        .mayOnlyAccessLayers("Shared", "Domain", "Application", "Framework")
                        .whereLayer("Framework")
                        .mayOnlyAccessLayers("Shared"),
                noClasses()
                        .that()
                        .resideOutsideOfPackage(root)
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage(root),
                classes()
                        .that()
                        .resideInAnyPackage(shared, domain)
                        .should()
                        .onlyDependOnClassesThat(
                                JavaClass.Predicates.resideInAnyPackage(
                                                shared,
                                                domain,
                                                "java..",
                                                "org.jspecify.annotations")
                                        .or(JavaClass.Predicates.type(HttpStatus.class))),
                noClasses()
                        .that()
                        .resideInAnyPackage(shared, domain)
                        .and()
                        .areNotAssignableTo(shared + ".ErrorCode")
                        .and()
                        .doNotHaveFullyQualifiedName(shared + ".BusinessException")
                        .should()
                        .dependOnClassesThat()
                        .haveFullyQualifiedName(HttpStatus.class.getName()),
                noClasses()
                        .that()
                        .resideInAnyPackage(shared, domain, app, web)
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                                "java.sql..",
                                "java.net.http..",
                                "javax.sql..",
                                "org.apache.ibatis..",
                                "jakarta.persistence..",
                                "org.springframework.jdbc..",
                                "org.springframework.data.."),
                noClasses()
                        .that()
                        .resideInAnyPackage(shared, domain)
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage("java.net..")
                        .orShould()
                        .dependOnClassesThat()
                        .haveFullyQualifiedName("java.util.Locale"),
                classes()
                        .that()
                        .resideInAPackage(app)
                        .should()
                        .onlyDependOnClassesThat(
                                JavaClass.Predicates.resideInAnyPackage(
                                                app,
                                                domain,
                                                shared,
                                                "java..",
                                                "org.jspecify.annotations",
                                                "org.springframework.transaction.annotation")
                                        .or(
                                                nameMatching(
                                                        "org[.]springframework[.](stereotype[.]Service|context[.]annotation[.]Profile)"))),
                noClasses()
                        .that()
                        .resideInAPackage(web)
                        .should()
                        .dependOnClassesThat()
                        .haveSimpleNameEndingWith("Repository")
                        .orShould()
                        .dependOnClassesThat()
                        .haveSimpleNameEndingWith("Mapper"),
                slices().matching(root + ".domain.(*)").should().notDependOnEachOther(),
                slices().matching(root + ".(*)..").should().beFreeOfCycles());
    }

    @Test
    void productionBoundaries() {
        String root = Application.class.getPackageName();
        var production =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages(root);
        assertTrue(production.contain(Application.class));
        for (var rule : rules(root)) rule.allowEmptyShould(true).check(production);
    }

    @Test
    void checksBothLegalAndIllegalDependencies() {
        var fixtures = new ClassFileImporter().importPackages("fixtures");
        String violations =
                rules("fixtures").stream()
                        .map(rule -> rule.evaluate(fixtures).getFailureReport().toString())
                        .collect(java.util.stream.Collectors.joining("\n"));
        for (String bad :
                List.of(
                        "BadShared",
                        "BadDomain",
                        "BadService",
                        "BadFramework",
                        "BadController",
                        "DirectRepository",
                        "Nested",
                        "BadCrossDomain",
                        "BadReverse")) {
            assertTrue(violations.contains(bad), bad + " missing from " + violations);
        }
        assertTrue(violations.contains("Cycle detected"), violations);
        for (String dependency :
                List.of(
                        "BadDomain HttpStatus",
                        "BadSharedWeb ResponseEntity",
                        "BadWeb ResponseEntity",
                        "BadStatus HttpStatusCode",
                        "BadBean Service",
                        "BadContext ApplicationContext",
                        "BadServlet ServletRequest")) {
            var pair = dependency.split(" ");
            assertTrue(
                    violations
                            .lines()
                            .anyMatch(
                                    line ->
                                            line.contains(pair[0] + ".")
                                                    && line.contains("." + pair[1] + ">")),
                    dependency + " missing from " + violations);
        }
    }

    @Test
    void acceptsInwardDependencies() {
        var legal =
                new ClassFileImporter()
                        .importClasses(
                                fixtures.shared.Value.class,
                                fixtures.shared.ErrorCode.class,
                                fixtures.domain.order.SampleError.class,
                                fixtures.domain.order.Repository.class,
                                fixtures.domain.inventory.Stock.class,
                                fixtures.application.UseCase.class,
                                fixtures.infrastructure.Store.class,
                                fixtures.controller.GoodController.class,
                                fixtures.framework.Response.class);
        for (var rule : rules("fixtures")) rule.allowEmptyShould(true).check(legal);
    }
}
