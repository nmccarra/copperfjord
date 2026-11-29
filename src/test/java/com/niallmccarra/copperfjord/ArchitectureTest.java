package com.niallmccarra.copperfjord;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Component;

/**
 * Enforces the ports-and-adapters (hexagonal) structure:
 *
 * <pre>
 * domain/                    plain Java model, value objects, domain exceptions
 * application/               use cases, as plain classes called by inbound adapters
 * application/port/          outbound ports: interfaces for what the core needs
 * adapter/in/web/            controllers, request and response DTOs, error mapping
 * adapter/in/fixtures/       fixture loader
 * adapter/out/persistence/   JPA entities, repositories, JDBC queries, mappers implementing ports
 * config/                    Spring wiring: use cases as beans, ports bound to adapters
 * </pre>
 *
 * <p>Use cases have no inbound interfaces: controllers call them directly, which keeps the
 * dependency direction the same with one file less per use case. Outbound ports are where the
 * inversion matters, so the core depends on {@code application.port} interfaces, never on adapters.
 *
 * <p>Packages are created when their first class arrives, so rules allow empty packages ({@code
 * allowEmptyShould}) and start checking as soon as classes exist.
 */
@AnalyzeClasses(
    packages = "com.niallmccarra.copperfjord",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  private static final String ROOT = "com.niallmccarra.copperfjord";
  private static final String DOMAIN = ROOT + ".domain..";
  private static final String APPLICATION = ROOT + ".application..";
  private static final String ADAPTER_IN = ROOT + ".adapter.in..";
  private static final String ADAPTER_OUT = ROOT + ".adapter.out..";
  private static final String CONFIG = ROOT + ".config..";

  @ArchTest
  static final ArchRule domainIsPlainJava =
      noClasses()
          .that()
          .resideInAPackage(DOMAIN)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta.persistence..",
              "jakarta.servlet..",
              "org.hibernate..",
              "com.fasterxml.jackson..",
              "tools.jackson..")
          .because("the domain must not depend on frameworks, persistence or the web")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule applicationDependsOnlyOnDomain =
      classes()
          .that()
          .resideInAPackage(APPLICATION)
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(APPLICATION, DOMAIN, "java..", "org.jspecify.annotations..")
          .because("use cases and ports depend only on the domain and the Java standard library")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule dependenciesPointInwards =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .withOptionalLayers(true)
          .layer("Domain")
          .definedBy(DOMAIN)
          .layer("Application")
          .definedBy(APPLICATION)
          .layer("Inbound adapters")
          .definedBy(ADAPTER_IN)
          .layer("Outbound adapters")
          .definedBy(ADAPTER_OUT)
          .layer("Config")
          .definedBy(CONFIG)
          .whereLayer("Config")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Inbound adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Outbound adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Inbound adapters", "Outbound adapters", "Config")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers(
              "Application", "Inbound adapters", "Outbound adapters", "Config");

  @ArchTest
  static final ArchRule adaptersAreIndependent =
      slices()
          .matching(ROOT + ".adapter.(*).(*)..")
          .namingSlices("$1 adapter '$2'")
          .should()
          .notDependOnEachOther()
          .because("each adapter talks to the core through ports, never to another adapter")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule springBeansLiveInAdaptersOrConfig =
      classes()
          .that()
          .areMetaAnnotatedWith(Component.class)
          .should()
          .resideInAnyPackage(ROOT + ".adapter..", CONFIG)
          .orShould()
          .haveFullyQualifiedName(ROOT + ".CopperfjordApplication")
          .because("the domain and application core are wired in config, not annotated")
          .allowEmptyShould(true);
}
