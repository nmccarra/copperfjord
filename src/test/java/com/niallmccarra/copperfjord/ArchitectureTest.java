package com.niallmccarra.copperfjord;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Enforces the ports-and-adapters (hexagonal) structure:
 *
 * <pre>
 * model/      (core module)  domain model, value objects, domain exceptions
 * service/    (core module)  use cases, as plain classes called by controllers
 * repository/ (core module)  interfaces for what the core needs, implemented by persistence
 * adapter/in/web/            controllers, request and response DTOs, error mapping
 * adapter/in/fixtures/       fixture loader
 * adapter/out/persistence/   JPA entities, repositories, JDBC queries, mappers implementing ports
 * config/                    Spring wiring: use cases as beans, ports bound to adapters
 * </pre>
 *
 * <p>The core is {@code model}, {@code service} and {@code repository} (the core module).
 * Temporary: replaced by Gradle module boundaries later in #55. Use cases have no inbound
 * interfaces: controllers call them directly. Outbound ports are where the inversion matters, so
 * the core depends on {@code repository} interfaces, never on adapters.
 *
 * <p>Packages are created when their first class arrives, so the rules allow empty packages ({@code
 * allowEmptyShould}) and start checking as soon as classes exist.
 */
@AnalyzeClasses(
    packages = "com.niallmccarra.copperfjord",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  private static final String ROOT = "com.niallmccarra.copperfjord";
  private static final String MODEL = ROOT + ".model..";
  private static final String SERVICE = ROOT + ".service..";
  private static final String REPOSITORY = ROOT + ".repository..";

  /**
   * The core only uses the core: no Spring, JPA, web or other frameworks, and no adapters or
   * config. JSpecify is allowed because its nullness annotations have no behaviour.
   */
  @ArchTest
  static final ArchRule coreIsSelfContained =
      classes()
          .that()
          .resideInAnyPackage(MODEL, SERVICE, REPOSITORY)
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(MODEL, SERVICE, REPOSITORY, "java..", "org.jspecify.annotations..")
          .because("the core must not depend on frameworks, the database, the web or adapters")
          .allowEmptyShould(true);

  /** Adapters talk to the core, never to each other, so the web layer can't bypass use cases. */
  @ArchTest
  static final ArchRule adaptersAreIndependent =
      slices()
          .matching(ROOT + ".adapter.(*).(*)..")
          .namingSlices("$1 adapter '$2'")
          .should()
          .notDependOnEachOther()
          .because("adapters talk to the core through ports, never to each other")
          .allowEmptyShould(true);
}
