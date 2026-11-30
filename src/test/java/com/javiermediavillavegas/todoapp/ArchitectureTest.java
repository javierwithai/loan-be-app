package com.javiermediavillavegas.todoapp;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Enforces the rules of docs/ARCHITECTURE.md on the production code. Packages may still be empty, so every rule
 * allows an empty "should" instead of failing.
 */
class ArchitectureTest {

    // The root package, taken from the main class so it follows when ./init-project moves the package.
    private static final String ROOT = Application.class.getPackageName();

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);

    /**
     * controller -> domain, repository -> domain, domain depends on none of them, configuration -> anything,
     * shared is usable by all and depends on none of them.
     */
    @Test
    void layersRespectTheDependencyRule() {
        layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Controller").definedBy(ROOT + ".controller..")
                .layer("Domain").definedBy(ROOT + ".domain..")
                .layer("Repository").definedBy(ROOT + ".repository..")
                .layer("Configuration").definedBy(ROOT + ".configuration..")
                .layer("Shared").definedBy(ROOT + ".shared..")
                .whereLayer("Controller").mayOnlyBeAccessedByLayers("Configuration")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Configuration")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Controller", "Repository", "Configuration")
                .whereLayer("Configuration").mayNotBeAccessedByAnyLayer()
                .whereLayer("Shared").mayNotAccessAnyLayer()
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    /** Models are framework-free: only JDK types (and other models). */
    @Test
    void modelsDependOnlyOnTheJdk() {
        classes().that().resideInAPackage(ROOT + ".domain.model..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", ROOT + ".domain.model..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    /** Port input/output objects are plain records built only from models and JDK types. */
    @Test
    void portsDependOnlyOnModelsAndTheJdk() {
        classes().that().resideInAnyPackage(ROOT + ".domain.services.inports..", ROOT + ".domain.services.outports..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java..",
                        ROOT + ".domain.model..",
                        ROOT + ".domain.services.inports..",
                        ROOT + ".domain.services.outports..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    /** Documentation is only for controllers. */
    @Test
    void openApiAnnotationsOnlyInController() {
        noClasses().that().resideOutsideOfPackage(ROOT + ".controller..")
                .should().dependOnClassesThat().resideInAPackage("io.swagger.v3.oas.annotations..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    /**
     * Services use each other through IN ports, so a cycle never shows up between implementation classes directly
     * (ServiceA -> InPortB, ServiceB -> InPortA). Each IN port is therefore put in the same slice as the service
     * implementing it, which makes such cycles visible.
     */
    @Test
    void servicesDoNotFormCycles() {
        slices().assignedFrom(new ServiceSlices())
                .should().beFreeOfCycles()
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    private static final class ServiceSlices implements SliceAssignment {

        private static final String SERVICES = ROOT + ".domain.services";
        private static final String IN_PORTS = SERVICES + ".inports";

        @Override
        public SliceIdentifier getIdentifierOf(JavaClass javaClass) {
            JavaClass topLevel = topLevelOf(javaClass);
            if (topLevel.getPackageName().equals(SERVICES) && !topLevel.isInterface()) {
                return SliceIdentifier.of(topLevel.getSimpleName());
            }
            if (topLevel.getPackageName().startsWith(IN_PORTS)) {
                return topLevel.getAllSubclasses().stream()
                        .filter(implementation -> implementation.getPackageName().equals(SERVICES))
                        .findFirst()
                        .map(implementation -> SliceIdentifier.of(implementation.getSimpleName()))
                        .orElse(SliceIdentifier.ignore());
            }
            return SliceIdentifier.ignore();
        }

        @Override
        public String getDescription() {
            return "services (each with the IN ports it implements)";
        }

        private static JavaClass topLevelOf(JavaClass javaClass) {
            JavaClass current = javaClass;
            while (current.getEnclosingClass().isPresent()) {
                current = current.getEnclosingClass().get();
            }
            return current;
        }
    }
}
