package com.adventure.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.adventure", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

	private static final String DOMAIN = "com.adventure.domain..";
	private static final String APPLICATION = "com.adventure.application..";
	private static final String ADAPTER_IN = "com.adventure.adapter.in..";
	private static final String ADAPTER_OUT = "com.adventure.adapter.out..";

	@ArchTest
	static final ArchRule domain_must_not_depend_on_outer_layers = noClasses()
			.that().resideInAPackage(DOMAIN)
			.should().dependOnClassesThat().resideInAnyPackage(APPLICATION, ADAPTER_IN, ADAPTER_OUT);

	@ArchTest
	static final ArchRule domain_must_be_framework_free = noClasses()
			.that().resideInAPackage(DOMAIN)
			.should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "tools.jackson..",
					"com.fasterxml.jackson..", "jakarta..");

	@ArchTest
	static final ArchRule application_must_not_depend_on_adapters = noClasses()
			.that().resideInAPackage(APPLICATION)
			.should().dependOnClassesThat().resideInAnyPackage(ADAPTER_IN, ADAPTER_OUT);

	@ArchTest
	static final ArchRule application_must_be_framework_free = noClasses()
			.that().resideInAPackage(APPLICATION)
			.should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "tools.jackson..",
					"com.fasterxml.jackson..");

	@ArchTest
	static final ArchRule adapters_in_must_not_know_adapters_out = noClasses()
			.that().resideInAPackage(ADAPTER_IN)
			.should().dependOnClassesThat().resideInAPackage(ADAPTER_OUT);

	@ArchTest
	static final ArchRule adapters_out_must_not_know_adapters_in = noClasses()
			.that().resideInAPackage(ADAPTER_OUT)
			.should().dependOnClassesThat().resideInAPackage(ADAPTER_IN);

	@ArchTest
	static final ArchRule rest_adapter_must_use_input_ports_only = noClasses()
			.that().resideInAPackage(ADAPTER_IN)
			.should().dependOnClassesThat().resideInAPackage("com.adventure.application.service..");
}
