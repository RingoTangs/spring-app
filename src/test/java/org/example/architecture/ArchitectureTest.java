package org.example.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import static org.junit.jupiter.api.Assertions.*;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import org.example.Application;
import org.junit.jupiter.api.Test;

class ArchitectureTest {
    private static ArchRule boundaries(String root) {
        return classes()
                .should(
                        new ArchCondition<JavaClass>("respect module and layer boundaries") {
                            @Override
                            public void check(JavaClass source, ConditionEvents events) {
                                for (var dependency : source.getDirectDependenciesFromSelf()) {
                                    var target = dependency.getTargetClass();
                                    while (target.isArray()) target = target.getComponentType();
                                    if (forbidden(
                                            root,
                                            source,
                                            target.getPackageName() + ".",
                                            target.getName()))
                                        events.add(
                                                SimpleConditionEvent.violated(
                                                        dependency, dependency.getDescription()));
                                }
                            }
                        });
    }

    private static boolean forbidden(String root, JavaClass origin, String to, String name) {
        String source = origin.getName();
        String from = origin.getPackageName();
        if ((businessError(root, source) || origin.isAssignableTo(root + ".exception.ErrorCode"))
                && (name.startsWith("java.util.Locale")
                        || name.startsWith("java.text.MessageFormat"))) return true;
        boolean contract = businessError(root, name);
        if (businessError(root, source)) return !(contract || pure(root, to));

        String modules = root + ".modules.";
        if (from.startsWith(root + ".shared.kernel")) return !pure(root, to);
        if (from.startsWith(root + ".shared.") || from.startsWith(root + ".exception"))
            return to.startsWith(modules) || to.startsWith(root + ".config");
        if (!from.startsWith(modules)) return false;
        String[] parts = from.substring(modules.length()).split("[.]");
        String own = modules + parts[0] + ".";
        String layer = parts.length > 1 ? parts[1] : "";
        boolean local = to.startsWith(own);
        boolean api =
                to.startsWith(modules)
                        && to.substring(modules.length()).matches("[^.]+[.]api([.].*)?");
        if ((layer.equals("domain") || layer.equals("application")) && contract) return false;
        if (layer.equals("domain")) return !(to.startsWith(own + "domain.") || pure(root, to));
        if (layer.equals("api")) return !(local && api || pure(root, to));
        if (to.startsWith(modules) && !local) return !api;
        if (to.startsWith(root + ".config")) return true;
        if (layer.equals("application")) {
            return !(pure(root, to)
                    || api
                    || to.startsWith(own + "application.")
                    || to.startsWith(own + "domain.")
                    || name.equals("org.springframework.stereotype.Service")
                    || name.equals("org.springframework.context.annotation.Profile")
                    || to.startsWith("org.springframework.transaction.annotation"));
        }
        if (layer.equals("interfaces"))
            return to.startsWith(own + "infrastructure.")
                    || to.startsWith(own + "domain.repository.")
                    || to.startsWith(root + ".shared.infrastructure.")
                            && !to.startsWith(root + ".shared.infrastructure.web.")
                    || name.endsWith("Mapper")
                    || name.endsWith("RepositoryImpl")
                    || name.endsWith("Repository")
                    || to.startsWith("org.apache.ibatis.");
        if (layer.equals("infrastructure")) return to.startsWith(own + "interfaces.");
        return true;
    }

    private static boolean businessError(String root, String name) {
        return name.equals(root + ".exception.ErrorCode")
                || name.equals(root + ".exception.BusinessException")
                || name.equals(root + ".exception.CommonError");
    }

    private static boolean pure(String root, String to) {
        return to.startsWith(root + ".shared.kernel.")
                || to.startsWith("org.jspecify.annotations.")
                || to.startsWith("java.")
                        && !to.startsWith("java.sql.")
                        && !to.startsWith("java.net.");
    }

    private static ArchRule cycles(String root) {
        return slices().matching(root + ".modules.(*)..").should().beFreeOfCycles();
    }

    @Test
    void productionBoundaries() {
        String root = Application.class.getPackageName();
        JavaClasses classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages(root);
        assertTrue(
                classes.stream().anyMatch(c -> c.getPackageName().startsWith(root + ".modules.")));
        boundaries(root).check(classes);
        cycles(root).check(classes);
    }

    @Test
    void rulesDetectViolationsAndAllowPublicContracts() {
        JavaClasses fixtures = new ClassFileImporter().importPackages("fixtures");
        String violations = boundaries("fixtures").evaluate(fixtures).getFailureReport().toString();
        for (String pair :
                new String[] {
                    "BadDomain HttpStatus",
                    "BusinessException HttpStatus",
                    "BadResponse ErrorResponse",
                    "BadService Store",
                    "BadController Repository",
                    "BadConsumer Internal",
                    "BadShared Internal"
                }) {
            String[] names = pair.split(" ");
            assertTrue(
                    violations
                            .lines()
                            .anyMatch(line -> line.contains(names[0]) && line.contains(names[1])),
                    violations);
        }
        assertFalse(violations.contains("GoodConsumer"), violations);
        assertFalse(violations.contains("GoodDomain"), violations);
        String cycle = cycles("fixtures").evaluate(fixtures).getFailureReport().toString();
        assertTrue(cycle.contains("GoodConsumer") && cycle.contains("ReverseConsumer"), cycle);
    }
}
