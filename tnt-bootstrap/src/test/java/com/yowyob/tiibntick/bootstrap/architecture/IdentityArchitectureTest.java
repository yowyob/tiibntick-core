package com.yowyob.tiibntick.bootstrap.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * One person, one identifier (D-259): the canonical id is the account id ({@code userId()}, the JWT {@code sub}).
 * The Kernel's own actor id is a technical detail kept in the person registry; only the registry adapters, the
 * Kernel adapters of {@code tnt-actor-core} and the security classes that build it may read it. Business code that
 * reads {@code kernelActorId()} would reintroduce the two-identifiers defect this rule exists to prevent.
 */
class IdentityArchitectureTest {

    @Test
    void theKernelActorIdIsReadOnlyByTheRegistryAndTheKernelAdapters() {
        var classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.yowyob.tiibntick");

        noClasses()
                .that().resideOutsideOfPackages(
                        "com.yowyob.tiibntick.core.actor.adapter.out.user..",
                        "com.yowyob.tiibntick.core.actor.adapter.out.kernel..",
                        "com.yowyob.tiibntick.core.auth..")
                .should().callMethodWhere(
                        com.tngtech.archunit.core.domain.JavaCall.Predicates.target(
                                com.tngtech.archunit.base.DescribedPredicate.describe("kernelActorId() of the identity types",
                                        target -> "kernelActorId".equals(target.getName())
                                                && (target.getOwner().getName().endsWith(".TntUserIdentity")
                                                || target.getOwner().getName().endsWith(".TntSecurityContext")))))
                .because("the Kernel actor id is not an identity: use userId() (D-259)")
                .check(classes);
    }
}
