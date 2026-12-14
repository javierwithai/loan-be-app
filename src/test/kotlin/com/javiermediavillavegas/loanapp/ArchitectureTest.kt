package com.javiermediavillavegas.loanapp

import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import com.tngtech.archunit.library.dependencies.SliceAssignment
import com.tngtech.archunit.library.dependencies.SliceIdentifier
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import org.junit.jupiter.api.Test

/**
 * Enforces the rules of docs/ARCHITECTURE.md on the production code. Packages may still be empty, so every rule
 * allows an empty "should" instead of failing.
 */
class ArchitectureTest {

    @Test
    fun layersRespectTheDependencyRule() {
        layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Controller").definedBy("$ROOT.controller..")
            .layer("Domain").definedBy("$ROOT.domain..")
            .layer("Repository").definedBy("$ROOT.repository..")
            .layer("Configuration").definedBy("$ROOT.configuration..")
            .layer("Shared").definedBy("$ROOT.shared..")
            .whereLayer("Controller").mayOnlyBeAccessedByLayers("Configuration")
            .whereLayer("Repository").mayOnlyBeAccessedByLayers("Configuration")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Controller", "Repository", "Configuration")
            .whereLayer("Configuration").mayNotBeAccessedByAnyLayer()
            .whereLayer("Shared").mayNotAccessAnyLayer()
            .allowEmptyShould(true)
            .check(CLASSES)
    }

    /** Models are framework-free: only JDK and Kotlin standard library types, other models and domain exceptions. */
    @Test
    fun modelsDependOnlyOnTheJdkAndKotlin() {
        classes().that().resideInAPackage("$ROOT.domain.model..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "java..",
                "kotlin..",
                // The annotations the Kotlin compiler adds to every non-null and nullable type it compiles.
                "org.jetbrains.annotations..",
                "$ROOT.domain.model..",
                "$ROOT.domain.exception..",
            )
            .allowEmptyShould(true)
            .check(CLASSES)
    }

    /** Port input/output objects are plain data classes built only from models and JDK or Kotlin types. */
    @Test
    fun portsDependOnlyOnModelsAndTheJdkAndKotlin() {
        classes().that().resideInAnyPackage("$ROOT.domain.services.inports..", "$ROOT.domain.services.outports..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "java..",
                "kotlin..",
                "org.jetbrains.annotations..",
                "$ROOT.domain.model..",
                "$ROOT.domain.services.inports..",
                "$ROOT.domain.services.outports..",
            )
            .allowEmptyShould(true)
            .check(CLASSES)
    }

    /** Documentation is only for controllers. */
    @Test
    fun openApiAnnotationsOnlyInController() {
        noClasses().that().resideOutsideOfPackage("$ROOT.controller..")
            .should().dependOnClassesThat().resideInAPackage("io.swagger.v3.oas.annotations..")
            .allowEmptyShould(true)
            .check(CLASSES)
    }

    /**
     * Services use each other through IN ports, so a cycle never shows up between implementation classes directly
     * (ServiceA -> InPortB, ServiceB -> InPortA). Each IN port is therefore put in the same slice as the service
     * implementing it, which makes such cycles visible.
     */
    @Test
    fun servicesDoNotFormCycles() {
        slices().assignedFrom(ServiceSlices())
            .should().beFreeOfCycles()
            .allowEmptyShould(true)
            .check(CLASSES)
    }

    private class ServiceSlices : SliceAssignment {

        override fun getIdentifierOf(javaClass: JavaClass): SliceIdentifier {
            val topLevel = topLevelOf(javaClass)
            if (topLevel.packageName == SERVICES && !topLevel.isInterface) {
                return SliceIdentifier.of(topLevel.simpleName)
            }
            if (topLevel.packageName.startsWith(IN_PORTS)) {
                val implementation = topLevel.allSubclasses.firstOrNull { it.packageName == SERVICES }
                return if (implementation == null) {
                    SliceIdentifier.ignore()
                } else {
                    SliceIdentifier.of(implementation.simpleName)
                }
            }
            return SliceIdentifier.ignore()
        }

        override fun getDescription(): String = "services (each with the IN ports it implements)"

        private fun topLevelOf(javaClass: JavaClass): JavaClass {
            var current = javaClass
            while (current.enclosingClass.isPresent) {
                current = current.enclosingClass.get()
            }
            return current
        }

        private companion object {
            val SERVICES = "$ROOT.domain.services"
            val IN_PORTS = "$SERVICES.inports"
        }
    }

    private companion object {
        // The root package, taken from the main class so it follows the package if it is ever renamed.
        val ROOT: String = Application::class.java.packageName

        val CLASSES = ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT)
    }
}
