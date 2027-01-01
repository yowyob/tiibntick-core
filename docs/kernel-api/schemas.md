# Kernel API — Schemas Reference

Auto-generated from `openapi.json`. 1846 component schemas. Referenced by name from `endpoints.md` (request/response bodies).

**Do not edit by hand** — see regeneration instructions in `endpoints.md`.

## AbonnementCreateDTO

| Field | Type | Required |
|---|---|---|
| `contentId` | `string(uuid)` | yes |
| `authorId` | `string(uuid)` | yes |
| `contentType` | `string` | yes |

## AbonnementResponseDTO

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `authorId` | `string(uuid)` | no |
| `contentId` | `string(uuid)` | no |
| `contentType` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## AcceptInvitationRequest

| Field | Type | Required |
|---|---|---|
| `token` | `string` | no |

## AcceptRequest

| Field | Type | Required |
|---|---|---|
| `vehicleResourceId` | `string(uuid)` | no |
| `fleet` | `boolean` | no |

## AccessServiceResponse

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `serviceCode` | `string` | no |
| `serviceCodes` | `string[]` | no |

## AccountConnectorTypeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `active` | `boolean` | no |

## AccountResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `sense` | `string` | no |
| `usable` | `boolean` | no |
| `organizationId` | `string(uuid)` | no |

## AccountSubTypeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `accountTypeId` | `string(uuid)` | no |
| `code` | `string` | no |
| `libelle` | `string` | no |
| `description` | `string` | no |
| `peutEmettreCheques` | `boolean` | no |
| `peutRecevoirCheques` | `boolean` | no |
| `peutTransactionsEspeces` | `boolean` | no |
| `decouvertAutorise` | `boolean` | no |
| `ordreAffichage` | `integer(int32)` | no |
| `active` | `boolean` | no |

## AccountTypeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `libelle` | `string` | no |
| `description` | `string` | no |
| `peutEmettreCheques` | `boolean` | no |
| `peutRecevoirCheques` | `boolean` | no |
| `peutTransactionsEspeces` | `boolean` | no |
| `decouvertAutorise` | `boolean` | no |
| `decouvertParDefaut` | `number` | no |
| `ordreAffichage` | `integer(int32)` | no |
| `active` | `boolean` | no |

## AccountView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `accountType` | `string` | no |
| `externalId` | `string(uuid)` | no |
| `active` | `boolean` | no |
| `notes` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## AccountingClosingPreviewView

| Field | Type | Required |
|---|---|---|
| `organization` | `OrganizationSummaryView` | no |
| `journalCount` | `integer(int32)` | no |
| `invoiceCount` | `integer(int32)` | no |
| `draftInvoiceCount` | `integer(int32)` | no |
| `postedInvoiceCount` | `integer(int32)` | no |
| `totalReceivables` | `number` | no |
| `totalPayables` | `number` | no |
| `ready` | `boolean` | no |
| `blockingIssues` | `string[]` | no |

## AccountingDashboardView

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `closingReady` | `boolean` | no |
| `fiscalYearsCount` | `integer(int32)` | no |
| `openPeriodsCount` | `integer(int64)` | no |
| `draftDeclarationsCount` | `integer(int64)` | no |
| `fixedAssetsCount` | `integer(int32)` | no |
| `attachmentsCount` | `integer(int32)` | no |
| `pendingNotificationsCount` | `integer(int32)` | no |
| `activeSynchronizationJobsCount` | `integer(int32)` | no |

## AccountingEntryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `journalId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `entryDate` | `string(date-time)` | no |
| `status` | `string` | no |
| `lines` | `EntryLineView[]` | no |
| `totalDebit` | `number` | no |
| `totalCredit` | `number` | no |
| `createdAt` | `string(date-time)` | no |
| `validatedAt` | `string(date-time)` | no |
| `cancelledAt` | `string(date-time)` | no |

## AccountingJournalResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `type` | `string` | no |
| `notes` | `string` | no |
| `active` | `boolean` | no |

## AccountingOperationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `operationType` | `string` | no |
| `reference` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## AccountingPeriodResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `fiscalYearId` | `string(uuid)` | no |
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `status` | `string` | no |
| `organizationId` | `string(uuid)` | no |

## AccountingPeriodView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `fiscalYearId` | `string(uuid)` | no |
| `code` | `string` | no |
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |

## AccountingReferenceDataView

| Field | Type | Required |
|---|---|---|
| `currentOrganization` | `OrganizationSummaryView` | no |
| `accessibleOrganizations` | `OrganizationSummaryView[]` | no |
| `journals` | `JournalSummaryView[]` | no |
| `documentSequences` | `DocumentSequenceSummaryView[]` | no |
| `invoices` | `InvoiceSummaryView[]` | no |
| `openReceivables` | `OpenItemSummaryView[]` | no |
| `openPayables` | `OpenItemSummaryView[]` | no |
| `customers` | `ThirdPartySummaryView[]` | no |
| `suppliers` | `ThirdPartySummaryView[]` | no |

## AccountingSettingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `value` | `string` | no |
| `updatedAt` | `string(date-time)` | no |

## AchatResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `status` | `string` | no |
| `merchantName` | `string` | no |
| `merchantAgencyName` | `string` | no |
| `items` | `CheckoutItem[]` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `reference` | `string` | no |
| `returnUrl` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## ActivityDto

| Field | Type | Required |
|---|---|---|
| `deliveryTypes` | `string[]` | no |
| `zoneIds` | `string(uuid)[]` | no |
| `organizationId` | `string(uuid)` | no |
| `payoutPhone` | `string` | no |

## ActorResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `name` | `string` | no |
| `displayName` | `string` | no |
| `phoneNumber` | `string` | no |
| `email` | `string` | no |
| `description` | `string` | no |
| `type` | `string` | no |
| `gender` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |
| `nationality` | `string` | no |
| `birthDate` | `string(date)` | no |
| `profession` | `string` | no |
| `biography` | `string` | no |
| `addresses` | `string(uuid)[]` | no |
| `contacts` | `string(uuid)[]` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `deletedAt` | `string(date-time)` | no |

## AddCheckToDepositRequest

| Field | Type | Required |
|---|---|---|
| `checkId` | `string(uuid)` | yes |
| `amount` | `number` | no |

## AddConnectorFieldRequest

| Field | Type | Required |
|---|---|---|
| `fieldName` | `string` | yes |
| `fieldLabel` | `string` | yes |
| `fieldType` | `string` | yes |
| `required` | `boolean` | no |
| `displayOrder` | `integer(int32)` | no |

## AddContractRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `position` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `salaireBase` | `number` | no |
| `avantagesNature` | `number` | no |
| `periodeEssai` | `integer(int32)` | no |
| `documentFileId` | `string(uuid)` | no |

## AddDependentRequest

| Field | Type | Required |
|---|---|---|
| `nom` | `string` | yes |
| `prenom` | `string` | yes |
| `dateNaissance` | `string(date)` | yes |
| `lienParente` | `string` | yes |

## AddEmergencyContactRequest

| Field | Type | Required |
|---|---|---|
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `relation` | `string` | no |
| `telephone` | `string` | no |
| `email` | `string` | no |
| `priorite` | `integer(int32)` | no |

## AddExpenseLineRequest

| Field | Type | Required |
|---|---|---|
| `description` | `string` | no |
| `montant` | `number` | no |
| `categorie` | `string` | no |
| `justificatifFileId` | `string(uuid)` | no |

## AddIdentifierRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | yes |
| `value` | `string` | yes |
| `primary` | `boolean` | no |

## AddObjectiveRequest

| Field | Type | Required |
|---|---|---|
| `description` | `string` | yes |
| `poids` | `number` | no |

## AddPayoutNumberRequest

| Field | Type | Required |
|---|---|---|
| `phoneNumber` | `string` | no |
| `method` | `string` | no |

## AddVariantRequest

| Field | Type | Required |
|---|---|---|
| `sku` | `string` | yes |
| `variantName` | `string` | yes |

## AddressResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `addressableType` | `string` | no |
| `addressableId` | `string(uuid)` | no |
| `type` | `string` | no |
| `addressLine1` | `string` | no |
| `addressLine2` | `string` | no |
| `city` | `string` | no |
| `state` | `string` | no |
| `locality` | `string` | no |
| `countryId` | `string(uuid)` | no |
| `postalCode` | `string` | no |
| `poBox` | `string` | no |
| `isDefault` | `boolean` | no |
| `neighborhood` | `string` | no |
| `informalDescription` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `deletedAt` | `string(date-time)` | no |

## AdminResetPasswordResponse

| Field | Type | Required |
|---|---|---|
| `userId` | `string(uuid)` | no |
| `username` | `string` | no |
| `email` | `string` | no |
| `temporaryPassword` | `string` | no |

## AdministrationAuditResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `actorUserId` | `string(uuid)` | no |
| `action` | `string` | no |
| `targetType` | `string` | no |
| `targetId` | `string` | no |
| `payloadSummary` | `string` | no |
| `occurredAt` | `string(date-time)` | no |

## AdministrationGeneralOptionsResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `negotiateSellingPrice` | `boolean` | no |
| `sellingPriceIncludeVat` | `boolean` | no |
| `authorizeExceptionalDiscount` | `boolean` | no |
| `grantableDiscountRate` | `number` | no |
| `printLogo` | `boolean` | no |
| `paperFormat` | `string` | no |
| `lengthOfVatInvoiceNumber` | `integer(int32)` | no |
| `prefixOfVatInvoiceNumber` | `string` | no |
| `lowStockAlert` | `boolean` | no |
| `preventiveMaintenanceAlert` | `boolean` | no |
| `defaultCurrency` | `string` | no |
| `legalIdentity` | `string` | no |
| `taxIdentifier` | `string` | no |
| `requireSalesOrderApproval` | `boolean` | no |
| `requireReturnApproval` | `boolean` | no |

## AdministrationPermissionResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `module` | `string` | no |
| `scope` | `string` | no |
| `system` | `boolean` | no |
| `assignable` | `boolean` | no |
| `deprecated` | `boolean` | no |

## AdministrationRoleResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |

## AdministrationUserResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `username` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `status` | `string` | no |
| `plan` | `string` | no |
| `accountType` | `string` | no |
| `onboardingStatus` | `string` | no |
| `onboardingStep` | `integer(int32)` | no |
| `emailVerified` | `boolean` | no |
| `emailVerifiedAt` | `string(date-time)` | no |
| `phoneVerified` | `boolean` | no |
| `mfaEnabled` | `boolean` | no |
| `mfaChannel` | `string` | no |
| `forcePasswordChange` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `roles` | `RoleRef[]` | no |

## AdministrationUserRoleAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `roleId` | `string(uuid)` | no |
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `scope` | `string` | no |

## AdministrativePlatformOptionsResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `requireBusinessActorApproval` | `boolean` | no |
| `requireOrganizationApproval` | `boolean` | no |
| `allowOrganizationSelfServiceCreation` | `boolean` | no |
| `allowAgencySelfServiceCreation` | `boolean` | no |
| `allowRoleCloning` | `boolean` | no |
| `allowAgencyScopedCustomRoles` | `boolean` | no |
| `allowOrganizationAdminsToGovernAgencies` | `boolean` | no |
| `allowBusinessActorSelfReactivation` | `boolean` | no |

## AdministrativeRoleTemplateResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |
| `protectedTemplate` | `boolean` | no |

## AdoptParentRequest

| Field | Type | Required |
|---|---|---|
| `parentId` | `string(uuid)` | yes |
| `choices` | `object` | no |
| `reason` | `string` | yes |

## AdvancedAssetOverview

| Field | Type | Required |
|---|---|---|
| `totalAssets` | `integer(int32)` | no |
| `compliantAssets` | `integer(int64)` | no |
| `nonCompliantAssets` | `integer(int64)` | no |
| `assetsWithExpiringWarranty` | `integer(int64)` | no |
| `totalAcquisitionCost` | `number` | no |
| `totalCurrentValue` | `number` | no |

## AdvancedAssetOverviewSnapshot

| Field | Type | Required |
|---|---|---|
| `totalAssets` | `integer(int32)` | no |
| `compliantAssets` | `integer(int64)` | no |
| `nonCompliantAssets` | `integer(int64)` | no |
| `assetsWithExpiringWarranty` | `integer(int64)` | no |
| `totalAcquisitionCost` | `number` | no |
| `totalCurrentValue` | `number` | no |

## AgedBalance

| Field | Type | Required |
|---|---|---|
| `referenceDate` | `string(date)` | no |
| `customers` | `AgedBalanceLine[]` | no |
| `suppliers` | `AgedBalanceLine[]` | no |

## AgedBalanceLine

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `totalBalance` | `number` | no |
| `tranche0to30` | `number` | no |
| `tranche31to60` | `number` | no |
| `tranche61to90` | `number` | no |
| `trancheOver90` | `number` | no |

## AgencyAffiliationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `type` | `string` | no |
| `active` | `boolean` | no |

## AgencyDomainResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `domainId` | `string(uuid)` | no |

## AgencyLine

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `agencyName` | `string` | no |
| `walletId` | `string(uuid)` | no |
| `balance` | `number` | no |
| `frozen` | `number` | no |
| `in` | `number` | no |
| `out` | `number` | no |
| `withdrawn` | `number` | no |
| `movements` | `integer(int64)` | no |

## AgencyOpenStatusResponse

| Field | Type | Required |
|---|---|---|
| `open` | `boolean` | no |
| `status` | `string` | no |

## AgencyOperationalPilotageView

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `siteProfile` | `OperationalSiteProfileView` | no |
| `siteReadiness` | `OperationalSiteReadinessSnapshot` | no |
| `operationalPolicyId` | `string(uuid)` | no |
| `assetPortfolio` | `AssetPortfolioSnapshot` | no |
| `operationalSite` | `OperationalSiteViewSnapshot` | no |
| `campaignSummary` | `CampaignSummaryView` | no |
| `agencyDocumentCount` | `integer(int32)` | no |

## AgencyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `governanceStatus` | `string` | no |
| `governedByUserId` | `string(uuid)` | no |
| `governedAt` | `string(date-time)` | no |
| `governanceReason` | `string` | no |
| `code` | `string` | no |
| `ownerId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `name` | `string` | no |
| `location` | `string` | no |
| `description` | `string` | no |
| `transferable` | `boolean` | no |
| `active` | `boolean` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `isIndividualBusiness` | `boolean` | no |
| `isHeadquarter` | `boolean` | no |
| `country` | `string` | no |
| `city` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `openTime` | `string` | no |
| `closeTime` | `string` | no |
| `phone` | `string` | no |
| `email` | `string` | no |
| `whatsapp` | `string` | no |
| `greetingMessage` | `string` | no |
| `averageRevenue` | `number` | no |
| `capitalShare` | `number` | no |
| `registrationNumber` | `string` | no |
| `socialNetwork` | `string` | no |
| `taxNumber` | `string` | no |
| `keywords` | `string[]` | no |
| `isPublic` | `boolean` | no |
| `isBusiness` | `boolean` | no |
| `totalAffiliatedCustomers` | `integer(int32)` | no |
| `deletedAt` | `string(date-time)` | no |
| `agencyType` | `string` | no |

## AgencyScheduleResponse

| Field | Type | Required |
|---|---|---|
| `regularRules` | `OpeningHoursResponse[]` | no |
| `upcomingExceptions` | `OpeningHoursExceptionResponse[]` | no |

## AgencyScopedResourceRequest

| Field | Type | Required |
|---|---|---|
| `resourceCode` | `string` | yes |
| `name` | `string` | yes |
| `category` | `string` | yes |
| `serialNumber` | `string` | yes |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## AgentStats

| Field | Type | Required |
|---|---|---|
| `agentType` | `string` | no |
| `coveredZones` | `string` | no |
| `specializations` | `string` | no |
| `commissionRate` | `number` | no |
| `contractStartDate` | `string(date)` | no |
| `contractEndDate` | `string(date)` | no |
| `commissionsDue` | `number` | no |
| `commissionsPaid` | `number` | no |
| `commissionsDueCount` | `integer(int32)` | no |
| `commissionsPaidCount` | `integer(int32)` | no |
| `commissionsCurrency` | `string` | no |

## AllocateRequest

| Field | Type | Required |
|---|---|---|
| `requirementId` | `string(uuid)` | no |
| `operationalResourceId` | `string(uuid)` | yes |
| `allocatedFrom` | `string(date-time)` | yes |
| `allocatedUntil` | `string(date-time)` | no |

## AmendMissionOrderRequest

| Field | Type | Required |
|---|---|---|
| `destination` | `string` | no |
| `objet` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `montantAvance` | `number` | no |
| `centreCout` | `string` | no |

## AmendTransferRequest

| Field | Type | Required |
|---|---|---|
| `quantity` | `number` | yes |

## AmountRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |

## AnchorDocumentRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `chainCode` | `string` | no |
| `sourceService` | `string` | no |
| `sourceReference` | `string` | no |
| `documentHash` | `string` | no |
| `metadata` | `string` | no |

## AnswerRequest

| Field | Type | Required |
|---|---|---|
| `answer` | `string` | yes |
| `officialAnswer` | `boolean` | no |

## AnswerResponse

| Field | Type | Required |
|---|---|---|
| `status` | `string` | no |

## ApiResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `?` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccessServiceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccessServiceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccountConnectorTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountConnectorTypeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccountSubTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountSubTypeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccountTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountTypeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAccountingPeriodResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountingPeriodResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAchatResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AchatResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseActorResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ActorResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAddressResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AddressResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdminResetPasswordResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdminResetPasswordResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdministrationGeneralOptionsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationGeneralOptionsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdministrationRoleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationRoleResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdministrationUserRoleAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationUserRoleAssignmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdministrativePlatformOptionsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrativePlatformOptionsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAdvancedAssetOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdvancedAssetOverview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyAffiliationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyAffiliationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyDomainResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyOpenStatusResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyOpenStatusResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyOperationalPilotageView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyOperationalPilotageView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAgencyScheduleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyScheduleResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAnswerResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AnswerResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAppBusinessSettingsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AppBusinessSettingsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseApplicationFileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationFileResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseApplicationSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationSubscriptionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseApplicationVisitResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationVisitResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseApprovalResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApprovalResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseArticleConversion

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ArticleConversion` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAssetPortfolioView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AssetPortfolioView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAssetProfileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AssetProfileResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAttributeDefinitionView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AttributeDefinitionView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAttributeView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AttributeView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAuditPage

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AuditPage` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAutoMatchResult

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AutoMatchResult` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseAutoRenewalResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AutoRenewalResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBalanceConsistency

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BalanceConsistency` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBalanceDesComptesDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BalanceDesComptesDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BalanceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankAccountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankCategoryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankCategoryResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankStatementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankStatementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankTransactionPageResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankTransactionPageResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBankTransactionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankTransactionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBigDecimal

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `number` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBilanDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BilanDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBlockResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BlockResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBomResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BomResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBoolean

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `boolean` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBrandView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BrandView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBrouillardComptableDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BrouillardComptableDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBundleDiscountView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BundleDiscountView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBundleView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BundleView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBusinessActorMatch

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BusinessActorMatch` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBusinessActorResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BusinessActorResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseBusinessDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BusinessDomainResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCampaignResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CampaignResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCaptchaChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CaptchaChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCaptchaVerificationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CaptchaVerificationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCashCollectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CashCollectionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCashFlowDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CashFlowDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCatalogServiceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CatalogServiceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCatalogView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CatalogView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCategoryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CategoryView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCeremonyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CeremonyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCertificationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CertificationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseChainValidationReport

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ChainValidationReport` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseChallengeView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ChallengeView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseChangeRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ChangeRequestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCheckDepositResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckDepositResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCheckPaymentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckPaymentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCheckbookResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckbookResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCheckbookStats

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckbookStats` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseClientApplicationOwnershipClaimResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationOwnershipClaimResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseClientApplicationPlanResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationPlanResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseClosedCountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClosedCountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialPlanCatalogResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanCatalogResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialPlanCheckoutResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanCheckoutResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialPlanOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialPlanQuoteResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanQuoteResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialPlanResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCommercialSubscriptionCatalogResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialSubscriptionCatalogResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCompensationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CompensationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCompteResultatDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CompteResultatDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseConnectedApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConnectedApplicationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseConnectorFieldResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConnectorFieldResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseConsentScreenResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConsentScreenResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseConsumptionCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConsumptionCorrectionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseContactResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ContactResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseContractResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ContractResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CorrectionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCountView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CountView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCreatedResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CreatedResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCsvImportReport

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CsvImportReport` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseCsvTemplateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CsvTemplateResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDataSourceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DataSourceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeclarationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeclarationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeletionChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeletionChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeletionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeletionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeliveryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeliveryResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeliveryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeliveryView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDemandProfile

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DemandProfile` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDemandeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DemandeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDepartmentMemberResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DepartmentMemberResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDepartmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DepartmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDependentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DependentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDeviceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeviceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDigitalProductDetails

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DigitalProductDetails` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDiscoverLoginContextsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DiscoverLoginContextsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDiscoverSignUpContextsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DiscoverSignUpContextsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDisputeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DisputeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentChecklist

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentChecklist` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentGovernanceOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentGovernanceOverview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentHubOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentHubOverview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentLinkView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentLinkView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentReviewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentReviewResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentSequenceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentSequenceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseDocumentVerification

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentVerification` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEmergencyContactResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmergencyContactResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEmployeeMembershipResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeMembershipResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEmployeeProfileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeProfileResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEmployeeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEmployeeSkillResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeSkillResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEnrollmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EnrollmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEntitlementView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EntitlementView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEntryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EntryView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEscrowResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EscrowResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEtatDesManques

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EtatDesManques` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEtatResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EtatResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseEvidenceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EvidenceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseExecutionView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExecutionView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseExecutiveSummaryDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExecutiveSummaryDto` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseExpenseLineResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExpenseLineResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseExpenseReportResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExpenseReportResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseFinalSettlementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FinalSettlementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseFiscalYearResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FiscalYearResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseForgotPasswordResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ForgotPasswordResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseFormulaAuthorization

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FormulaAuthorization` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseFormulaEvolution

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FormulaEvolution` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseFundResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FundResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseGarnishmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GarnishmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseGeneralizedInventoryCampaignResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GeneralizedInventoryCampaignResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseGeneralizedInventoryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GeneralizedInventoryView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseGeneratedWalletResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GeneratedWalletResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseGrantView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GrantView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseHoldChallenge

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `HoldChallenge` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseHoldResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `HoldResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIdentifierView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IdentifierView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIdentifyAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IdentifyAccountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIdentityOnboardingGovernanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IdentityOnboardingGovernanceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInspectionView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InspectionView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIntangibleDetails

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IntangibleDetails` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInteger

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `integer(int32)` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIntegrityReport

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IntegrityReport` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInterviewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InterviewResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInventorySessionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InventorySessionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInvitationRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvitationRequestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInvoiceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvoiceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseInvoiceSettlementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvoiceSettlementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIssueResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IssueResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseIssuedAuthChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `IssuedAuthChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseItemResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ItemResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseJobOfferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `JobOfferResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseJournalEntryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `JournalEntryResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLeaveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LeaveResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLedgerResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LedgerResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLegalDocumentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LegalDocumentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLineView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LineView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLinkPaidResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LinkPaidResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountConnectorTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountConnectorTypeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountSubTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountSubTypeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountTypeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountingJournalResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountingJournalResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAccountingPeriodResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AccountingPeriodResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAddressResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AddressResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrationAuditResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationAuditResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrationPermissionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationPermissionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrationRoleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationRoleResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrationUserResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationUserResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrationUserRoleAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrationUserRoleAssignmentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAdministrativeRoleTemplateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AdministrativeRoleTemplateResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAgencyAffiliationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyAffiliationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAgencyDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyDomainResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAgencyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AgencyResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListApplicationVisitResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApplicationVisitResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListApprovalResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ApprovalResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListArticleConversion

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ArticleConversion[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAssetProfileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AssetProfileResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAttributeDefinitionView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AttributeDefinitionView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAttributeView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AttributeView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAuditLogResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AuditLogResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListAutoRenewalResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `AutoRenewalResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBankAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankAccountResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBankCategoryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankCategoryResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBankResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBankStatementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankStatementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBankTransactionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BankTransactionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBlockResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BlockResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBomResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BomResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBrouillardComptableDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BrouillardComptableDto[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBundleDiscountView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BundleDiscountView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBusinessActorResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BusinessActorResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListBusinessDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `BusinessDomainResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCampaignResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CampaignResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCashCollectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CashCollectionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCatalogServiceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CatalogServiceView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCategoryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CategoryView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCertView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CertView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCertificationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CertificationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListChangeRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ChangeRequestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCheckDepositResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckDepositResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCheckPaymentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckPaymentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCheckbookResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CheckbookResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListClientApplicationOwnershipClaimResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationOwnershipClaimResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListClientApplicationPlanResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationPlanResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ClientApplicationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCommercialPlanOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCommercialPlanResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CommercialPlanResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListConnectedApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConnectedApplicationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListConnectorFieldResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConnectorFieldResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListConsumedComponent

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConsumedComponent[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListConsumptionCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ConsumptionCorrectionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListContactResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ContactResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListContractResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ContractResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CorrectionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListCustodyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `CustodyResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDeclaredAccessServices

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeclaredAccessServices[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDeliveryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeliveryResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDeliveryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeliveryView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDemandProfile

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DemandProfile[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDepartmentMemberResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DepartmentMemberResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDepartmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DepartmentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDependentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DependentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDeviceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DeviceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDisputeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DisputeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDocumentLinkView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentLinkView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDocumentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDocumentSequenceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentSequenceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListDocumentStatusView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `DocumentStatusView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEmergencyContactResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmergencyContactResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEmployeeMembershipResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeMembershipResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEmployeeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEmployeeSkillResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EmployeeSkillResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEnrollmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EnrollmentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEntryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EntryView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListEvidenceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `EvidenceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListExpectedOutput

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExpectedOutput[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListExpenseLineResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExpenseLineResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListExpenseReportResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ExpenseReportResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListFinalSettlementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FinalSettlementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListFiscalYearResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FiscalYearResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListFormulaAuthorization

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FormulaAuthorization[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListFormulaJournalEntry

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `FormulaJournalEntry[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListGarnishmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GarnishmentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListGenealogyView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GenealogyView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListGrandLivreDto

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GrandLivreDto[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListGrantView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `GrantView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListHistoryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `HistoryResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInputView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InputView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInterviewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InterviewResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInventorySessionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InventorySessionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInvitationRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvitationRequestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInvoiceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvoiceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListInvoiceSettlementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `InvoiceSettlementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListItemResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ItemResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListItemView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ItemView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListJobOfferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `JobOfferResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLauncherEntry

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LauncherEntry[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLeaveBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LeaveBalanceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLeaveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LeaveResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLedgerResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LedgerResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLegalDocumentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LegalDocumentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLineView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LineView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLoanAdvanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LoanAdvanceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLoanRepaymentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LoanRepaymentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLocationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LocationView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLookupTableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LookupTableResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLotMovementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LotMovementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListLotStockResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LotStockResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaintenanceRecordResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaintenanceRecordResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMarketView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MarketView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialProductLocationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialRequestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialResourceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialResourceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialResourceSearchResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialResourceSearchResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialStockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockBalanceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialStockMovementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockMovementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialStockTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockTransferResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMaterialStockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockTransformationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMeasurementView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MeasurementView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMediaView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MediaView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMedicalCertificateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalCertificateResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMedicalConvocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalConvocationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMedicalFitnessResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalFitnessResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMedicalVisitResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalVisitResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMessageResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MessageResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMissionOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MissionOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListMyPayslipResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MyPayslipResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListObjectiveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ObjectiveResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOnboardingTaskResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OnboardingTaskResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOpenAccountingItemResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OpenAccountingItemResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOpeningHoursResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OpeningHoursResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOperationTemplateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationTemplateResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOperationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOperationalResponsibilityResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalResponsibilityResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationActorResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationActorResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationDomainResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationRoleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationRoleResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationSearchResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationSearchResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationServiceCatalogResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationServiceCatalogResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOrganizationServicePackResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationServicePackResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListOutputView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OutputView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPasskeyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PasskeyResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayElementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayElementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayVariableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayVariableResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPaymentOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaymentOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayoutNumberResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayoutNumberResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayrollEmployeeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollEmployeeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayrollEntryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollEntryResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayrollRunResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollRunResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPayslipLineResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayslipLineResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPendingReviewView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PendingReviewView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPhysicalSpaceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PhysicalSpaceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPlatformView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PlatformView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPointOfInterestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PointOfInterestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPresentationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PresentationView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPriceCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PriceCorrectionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductLocationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductSearchResult

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductSearchResult[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductTransformationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductionCapacity

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionCapacity[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductionOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductionOutputCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOutputCorrectionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProductionOutputLotResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOutputLotResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProjectionSnapshot

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProjectionSnapshot[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListProposedActivityResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProposedActivityResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListPurchaseOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PurchaseOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListQualityCharacteristic

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `QualityCharacteristic[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListQualityMeasurement

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `QualityMeasurement[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReceipt

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `Receipt[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReceiptCorrection

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiptCorrection[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReceiptResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiptResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReconciliationMatchResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReconciliationMatchResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReconciliationSuggestionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReconciliationSuggestionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRedirectUrisView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RedirectUrisView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRelationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RelationView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRenewalOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RenewalOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRequiredMaterial

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RequiredMaterial[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReservedMaterial

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReservedMaterial[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListResourceAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceAssignmentResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListResourceLocationObservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceLocationObservationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListResourceNetworkObservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceNetworkObservationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListResourceReservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceReservationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListResourceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRetroactiveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RetroactiveResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReviewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReviewResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListReviewView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReviewView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRhKpiSnapshotResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RhKpiSnapshotResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListRoleView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RoleView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSalesAgentCommissionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SalesAgentCommissionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSalesOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SalesOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSecurityEvent

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SecurityEvent[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSellableProduct

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SellableProduct[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListServiceBundleOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceBundleOrderResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListServicePriceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServicePriceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListServicePriceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServicePriceView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSessionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SessionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListShowcasedProductResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ShowcasedProductResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSkillResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SkillResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSocialDeclarationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SocialDeclarationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSpecView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SpecView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStatementLineResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StatementLineResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStepLossResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StepLossResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStepView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StepView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockBalanceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStockMovementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockMovementResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStockTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockTransferResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListStockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockTransformationResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListString

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `string[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSubServiceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubServiceView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSubmissionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubmissionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubscriptionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSupplierView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SupplierView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListSystemAuditResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SystemAuditResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTaxBracketTableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TaxBracketTableResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListThirdPartyBankAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartyBankAccountResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListThirdPartyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartyResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListThirdPartySearchResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartySearchResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTimelineEntryView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TimelineEntryView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTimelineEventResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TimelineEventResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTimesheetResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TimesheetResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTrainingBudgetResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingBudgetResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTrainingRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingRequestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTrainingResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTransactionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TransactionResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListTransactionTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TransactionTypeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListUomView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UomView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListUserMembershipResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UserMembershipResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListUserWorkspaceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UserWorkspaceResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListVariantView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `VariantView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListVisibleWalletResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `VisibleWalletResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWalletRechargeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletRechargeResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWalletResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWalletWithdrawal

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletWithdrawal[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWarehouseTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WarehouseTransferResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWarehouseView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WarehouseView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWorkCenterView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WorkCenterView[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseListWorkflowRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WorkflowRequestResponse[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLoanAdvanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LoanAdvanceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLocationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LocationView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLoginResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LoginResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLong

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `integer(int64)` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLookupTableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LookupTableResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLotHistoryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LotHistoryResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLotResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LotResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseLotView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `LotView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseManagerResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ManagerResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMapStringObject

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `object` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMapStringUUID

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `object` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMarketView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MarketView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialProductLocationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialRequestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialResourceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialResourceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialStockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockBalanceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialStockMovementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockMovementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialStockReservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockReservationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialStockTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockTransferResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMaterialStockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MaterialStockTransformationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMeasurementView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MeasurementView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMediaView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MediaView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMedicalCertificateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalCertificateResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMedicalConvocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalConvocationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMedicalVisitResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MedicalVisitResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMessageResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MessageResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMissionOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MissionOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMyClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MyClientApplicationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseMyPayslipDocumentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `MyPayslipDocumentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseObject

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `?` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseObjectiveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ObjectiveResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOfferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OfferResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOfferingView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OfferingView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOnboardingTaskResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OnboardingTaskResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOpeningHoursExceptionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OpeningHoursExceptionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOpeningHoursResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OpeningHoursResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOpeningPlansResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OpeningPlansResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationTemplateResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationTemplateResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalComplianceOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalComplianceOverview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalPolicyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalPolicyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalResponsibilityResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalResponsibilityResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalSiteProfileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalSiteProfileResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalSiteReadinessView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalSiteReadinessView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOperationalSiteView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OperationalSiteView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOptionsView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OptionsView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrgProductView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrgProductView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationActorResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationActorResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationCommercialSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationCommercialSubscriptionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationDomainResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationDomainResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationOperationalPilotageView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationOperationalPilotageView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOrganizationServicesResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OrganizationServicesResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOtpChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OtpChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOtpVerificationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `OtpVerificationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `Overview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePage

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `Page` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePagedResultDayOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PagedResultDayOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePaiementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaiementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePasskeyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PasskeyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePastDemand

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PastDemand` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayElementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayElementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayVariableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayVariableResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePaymentChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaymentChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePaymentLinkResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaymentLinkResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePaymentLinkView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaymentLinkView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePaymentOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PaymentOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayoutNumberResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayoutNumberResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayrollEmployeeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollEmployeeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayrollOnboardingManifest

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollOnboardingManifest` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePayrollRunResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PayrollRunResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePendingPageView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PendingPageView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePendingResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PendingResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePersonalInfoResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PersonalInfoResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePhoneLoginChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PhoneLoginChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePhysicalSpaceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PhysicalSpaceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePlanResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PlanResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePointOfInterestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PointOfInterestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePolicy

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `Policy` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePolicyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PolicyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePresentationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PresentationView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePriceCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PriceCorrectionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductLocationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductTransformationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionCapacity

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionCapacity` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionFeasibility

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionFeasibility` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionMix

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionMix` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionOutputCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOutputCorrectionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionOutputLotResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionOutputLotResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProductionProgram

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProductionProgram` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProfileStatusView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProfileStatusView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProjectionSnapshot

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProjectionSnapshot` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProposedActivityResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProposedActivityResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseProvisionedClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ProvisionedClientApplicationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePublicClientApplication

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PublicClientApplication` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponsePurchaseOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `PurchaseOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseQualityCharacteristic

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `QualityCharacteristic` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReceiptCorrection

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiptCorrection` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReceiptResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiptResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReceiveCodeAnnouncementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiveCodeAnnouncementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReceiveCodeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReceiveCodeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReconciliationMatchResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReconciliationMatchResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReconciliationSummary

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReconciliationSummary` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRecoveryCodesResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RecoveryCodesResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRecoveryResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RecoveryResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRedirectUrisResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RedirectUrisResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRedirectUrisView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RedirectUrisView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRefreshTokenResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RefreshTokenResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRelationView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RelationView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRenewalOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RenewalOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRenewalProcessResult

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RenewalProcessResult` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReponseResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReponseResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseResolvedPriceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResolvedPriceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseResourceLocationObservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceLocationObservationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseResourceNetworkObservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceNetworkObservationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseResourceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ResourceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRetroactiveResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RetroactiveResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReviewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReviewResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseReviewView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ReviewView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRhKpiSnapshotResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RhKpiSnapshotResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRoleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RoleResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseRoleView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `RoleView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSalesAgentCommissionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SalesAgentCommissionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSalesOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SalesOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSalesReturnResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SalesReturnResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSecurityOverview

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SecurityOverview` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSellableProduct

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SellableProduct` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServiceBundleCheckoutResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceBundleCheckoutResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServiceBundleOrderResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceBundleOrderResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServiceBundleQuoteResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceBundleQuoteResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServicePriceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServicePriceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServiceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseServiceWorkspaceView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ServiceWorkspaceView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSessionCreeeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SessionCreeeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSessionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SessionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSetString

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `string[]` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseShowcasedProductResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ShowcasedProductResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSignInTextBody

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SignInTextBody` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSignatureResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SignatureResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSignedUrlResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SignedUrlResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSigningPayloadResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SigningPayloadResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSkillResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SkillResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSocialDeclarationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SocialDeclarationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSpecView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SpecView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStatementLineResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StatementLineResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStatementUploadResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StatementUploadResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStepLossResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StepLossResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStepView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StepView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockBalanceResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockMovementResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockMovementResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockProjection

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockProjection` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockReservationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockReservationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockRuleResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockRuleResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockTransferResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StockTransformationResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseStoredFileResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `StoredFileResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseString

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `string` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSubmissionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubmissionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSubscriptionProductDetails

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubscriptionProductDetails` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SubscriptionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSupplierView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SupplierView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSupplyPriority

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SupplyPriority` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseSyncTokenResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `SyncTokenResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTangibleDetails

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TangibleDetails` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTaxBracketTableResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TaxBracketTableResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseThirdPartyBankAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartyBankAccountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseThirdPartyResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartyResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseThirdPartyStatisticsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ThirdPartyStatisticsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTicketResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TicketResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTicketView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TicketView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTimesheetResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TimesheetResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTotpEnrollmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TotpEnrollmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTotpStatusResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TotpStatusResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTrackingResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrackingResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTrainingBudgetResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingBudgetResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTrainingRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingRequestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTrainingResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TrainingResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTransactionResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TransactionResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTransactionTypeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TransactionTypeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseTreasuryAccessResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `TreasuryAccessResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseUUID

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `string(uuid)` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseUomView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UomView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseUserAccountResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UserAccountResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseUserRoleAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `UserRoleAssignmentResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseVariantView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `VariantView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseViewResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `ViewResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseVirtualCreditProductDetails

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `VirtualCreditProductDetails` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseVoid

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `?` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWalletCheckoutChallengeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletCheckoutChallengeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWalletHoldsResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletHoldsResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWalletRechargeResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletRechargeResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWalletResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WalletResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWarehouseLayoutResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WarehouseLayoutResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWarehouseTransferResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WarehouseTransferResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWarehouseView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WarehouseView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWithdrawalAvailabilityResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WithdrawalAvailabilityResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWorkCenterView

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WorkCenterView` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## ApiResponseWorkflowRequestResponse

| Field | Type | Required |
|---|---|---|
| `success` | `boolean` | no |
| `data` | `WorkflowRequestResponse` | no |
| `message` | `string` | no |
| `errorCode` | `string` | no |
| `timestamp` | `string(date-time)` | no |

## AppBusinessSettingsResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `negotiateSellingPrice` | `boolean` | no |
| `sellingPriceIncludeVat` | `boolean` | no |
| `authorizeExceptionalDiscount` | `boolean` | no |
| `grantableDiscountRate` | `number` | no |
| `printLogo` | `boolean` | no |
| `paperFormat` | `string` | no |
| `lengthOfVatInvoiceNumber` | `integer(int32)` | no |
| `prefixOfVatInvoiceNumber` | `string` | no |
| `lowStockAlert` | `boolean` | no |
| `preventiveMaintenanceAlert` | `boolean` | no |
| `defaultCurrency` | `string` | no |
| `legalIdentity` | `string` | no |
| `taxIdentifier` | `string` | no |
| `requireSalesOrderApproval` | `boolean` | no |
| `requireReturnApproval` | `boolean` | no |

## ApplicationFileResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `fileName` | `string` | no |
| `contentType` | `string` | no |
| `size` | `integer(int64)` | no |
| `visibility` | `string` | no |
| `publicPath` | `string` | no |

## ApplicationRequest

| Field | Type | Required |
|---|---|---|
| `identity` | `IdentityDto` | no |
| `license` | `LicenseDto` | no |
| `activity` | `ActivityDto` | no |
| `consents` | `ConsentsRequest` | no |
| `documents` | `DocumentDto[]` | no |

## ApplicationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `jobOfferId` | `string(uuid)` | no |
| `candidatNom` | `string` | no |
| `candidatPrenom` | `string` | no |
| `candidatEmail` | `string` | no |
| `candidatTelephone` | `string` | no |
| `cvFileId` | `string(uuid)` | no |
| `lettreMotivationFileId` | `string(uuid)` | no |
| `status` | `string` | no |

## ApplicationSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `planCode` | `string` | no |
| `granted` | `string[]` | no |
| `withheld` | `string[]` | no |

## ApplicationVisitResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `url` | `string` | no |
| `organizationId` | `string(uuid)` | no |
| `organizationName` | `string` | no |
| `lastUsedAt` | `string(date-time)` | no |

## ApplyCommercialSubscriptionRequest

| Field | Type | Required |
|---|---|---|
| `planCode` | `string` | yes |
| `addOnCodes` | `string[]` | no |

## ApprovalRequest

Type: `object`

## ApprovalResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `walletId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `maskedPhone` | `string` | no |
| `status` | `string` | no |
| `requestedBy` | `string(uuid)` | no |
| `requestedAt` | `string(date-time)` | no |
| `decidedBy` | `string(uuid)` | no |
| `decidedAt` | `string(date-time)` | no |
| `reason` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## ApproveDocumentRequest

| Field | Type | Required |
|---|---|---|
| `expiresAt` | `string(date-time)` | no |
| `notes` | `string` | no |

## ArticleConversion

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `fromUomId` | `string(uuid)` | no |
| `toUomId` | `string(uuid)` | no |
| `factor` | `number` | no |
| `validFrom` | `string(date-time)` | no |
| `reason` | `string` | no |
| `createdBy` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |

## AssessOutputQualityRequest

| Field | Type | Required |
|---|---|---|
| `accepted` | `boolean` | yes |
| `comment` | `string` | no |
| `recycleProductId` | `string(uuid)` | no |

## AssetPortfolioSnapshot

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `totalResources` | `integer(int32)` | no |
| `assignedResources` | `integer(int64)` | no |
| `reservedResources` | `integer(int64)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |
| `countsByStatus` | `object` | no |
| `countsByCategory` | `object` | no |

## AssetPortfolioView

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `totalResources` | `integer(int32)` | no |
| `assignedResources` | `integer(int64)` | no |
| `reservedResources` | `integer(int64)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |
| `countsByStatus` | `object` | no |
| `countsByCategory` | `object` | no |
| `resources` | `AssetResourceView[]` | no |

## AssetProfileResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `ownerActorId` | `string(uuid)` | no |
| `supplierThirdPartyId` | `string(uuid)` | no |
| `assetClass` | `string` | no |
| `criticality` | `string` | no |
| `lifecyclePhase` | `string` | no |
| `complianceStatus` | `string` | no |
| `acquisitionCost` | `number` | no |
| `currentValue` | `number` | no |
| `depreciationMethod` | `string` | no |
| `acquisitionDate` | `string(date-time)` | no |
| `warrantyUntil` | `string(date-time)` | no |
| `expectedRenewalDate` | `string(date-time)` | no |
| `lastComplianceCheckAt` | `string(date-time)` | no |
| `nextComplianceCheckAt` | `string(date-time)` | no |
| `maintenanceContractReference` | `string` | no |
| `notes` | `string` | no |

## AssetResourceView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `resourceCode` | `string` | no |
| `name` | `string` | no |
| `category` | `string` | no |
| `status` | `string` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |
| `assignment` | `TargetView` | no |
| `reservation` | `TargetView` | no |
| `maintenanceCount` | `integer(int32)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |

## AssignAdministrativeRoleRequest

| Field | Type | Required |
|---|---|---|
| `roleId` | `string(uuid)` | yes |
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `scope` | `string` | yes |

## AssignAgencyRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | yes |

## AssignAgencyResponse

| Field | Type | Required |
|---|---|---|
| `sellerId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `agency` | `string` | no |
| `agencyEmail` | `string` | no |
| `agencyPhone` | `string` | no |
| `agencyCity` | `string` | no |
| `agencyAddress` | `string` | no |

## AssignCashRegisterRequest

| Field | Type | Required |
|---|---|---|
| `cashierId` | `string(uuid)` | yes |

## AssignClientApplicationOwnerRequest

| Field | Type | Required |
|---|---|---|
| `ownerUserId` | `string(uuid)` | no |
| `ownerTenantId` | `string(uuid)` | no |

## AssignManagerRequest

| Field | Type | Required |
|---|---|---|
| `managerUserId` | `string(uuid)` | no |

## AssignMaterialResourceRequest

| Field | Type | Required |
|---|---|---|
| `assigneeType` | `string` | yes |
| `assigneeId` | `string(uuid)` | yes |

## AssignOperationalResponsibilityRequest

| Field | Type | Required |
|---|---|---|
| `physicalSpaceId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | yes |
| `responsibilityType` | `string` | yes |
| `primaryResponsibility` | `boolean` | no |
| `active` | `boolean` | no |
| `notes` | `string` | no |

## AssignRoleRequest

| Field | Type | Required |
|---|---|---|
| `siteId` | `string(uuid)` | no |
| `roleType` | `string` | yes |
| `primary` | `boolean` | no |
| `priority` | `integer(int32)` | no |

## AssignRoleToUserRequest

| Field | Type | Required |
|---|---|---|
| `userId` | `string(uuid)` | yes |
| `roleId` | `string(uuid)` | yes |
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `scope` | `string` | yes |

## AttachDocumentRequest

| Field | Type | Required |
|---|---|---|
| `targetType` | `string` | yes |
| `targetId` | `string(uuid)` | yes |
| `fileId` | `string(uuid)` | yes |
| `documentCategory` | `string` | yes |
| `label` | `string` | no |

## AttachmentView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `filename` | `string` | no |
| `contentType` | `string` | no |
| `sizeBytes` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |

## AttributeDefinitionView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `dataType` | `string` | no |
| `unitUomId` | `string(uuid)` | no |
| `active` | `boolean` | no |

## AttributeRequest

| Field | Type | Required |
|---|---|---|
| `attributeDefinitionId` | `string(uuid)` | yes |
| `value` | `string` | yes |
| `locale` | `string` | no |

## AttributeView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `attributeDefinitionId` | `string(uuid)` | no |
| `value` | `string` | no |
| `locale` | `string` | no |

## AuditLogResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `module` | `string` | no |
| `action` | `string` | no |
| `entityType` | `string` | no |
| `entityId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `newValue` | `string` | no |
| `timestamp` | `string(date-time)` | no |
| `requestId` | `string` | no |
| `metadata` | `object` | no |

## AuditLogView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `action` | `string` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `details` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## AuditPage

| Field | Type | Required |
|---|---|---|
| `content` | `SystemAuditEntry[]` | no |
| `totalElements` | `integer(int64)` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |
| `totalPages` | `integer(int32)` | no |

## AuthorizeRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | yes |
| `mode` | `string` | yes |
| `validFrom` | `string(date-time)` | no |
| `validUntil` | `string(date-time)` | no |
| `reason` | `string` | yes |

## AutoMatchResult

| Field | Type | Required |
|---|---|---|
| `linesProcessed` | `integer(int32)` | no |
| `matchesCreated` | `integer(int32)` | no |

## AutoRenewalRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `addOnCodes` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `clientId` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |

## AutoRenewalResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `planCode` | `string` | no |
| `addOnCodes` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `clientId` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## AvailabilityRequest

| Field | Type | Required |
|---|---|---|
| `availability` | `string` | no |

## BalanceConsistency

| Field | Type | Required |
|---|---|---|
| `bankAccountId` | `string(uuid)` | no |
| `storedBalance` | `number` | no |
| `computedBalance` | `number` | no |
| `difference` | `number` | no |
| `storedReconciledBalance` | `number` | no |
| `computedReconciledBalance` | `number` | no |
| `consistent` | `boolean` | no |

## BalanceDesComptesDto

| Field | Type | Required |
|---|---|---|
| `totalDebitOuverture` | `number` | no |
| `totalCreditOuverture` | `number` | no |
| `totalDebitMouvement` | `number` | no |
| `totalCreditMouvement` | `number` | no |
| `totalDebitCloture` | `number` | no |
| `totalCreditCloture` | `number` | no |
| `lignes` | `LigneBalanceDto[]` | no |

## BalanceResponse

| Field | Type | Required |
|---|---|---|
| `balance` | `number` | no |

## BalanceSheet

| Field | Type | Required |
|---|---|---|
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `assets` | `ReportLineItem[]` | no |
| `liabilities` | `ReportLineItem[]` | no |
| `totalAssets` | `number` | no |
| `totalLiabilities` | `number` | no |

## BankAccount

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `label` | `string` | no |
| `iban` | `string` | no |
| `swiftBic` | `string` | no |
| `bankName` | `string` | no |
| `currency` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `primary` | `boolean` | no |

## BankAccountResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankThirdPartyId` | `string(uuid)` | no |
| `ownerThirdPartyId` | `string(uuid)` | no |
| `bankName` | `string` | no |
| `accountNumber` | `string` | no |
| `iban` | `string` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `isSystem` | `boolean` | no |
| `currentBalance` | `number` | no |
| `reconciledBalance` | `number` | no |
| `overdraftAllowed` | `boolean` | no |
| `overdraftLimit` | `number` | no |
| `label` | `string` | no |

## BankCategoryRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |

## BankCategoryResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `isActive` | `boolean` | no |

## BankReconciliationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `reconciliationReference` | `string` | no |
| `bankAccountNumber` | `string` | no |
| `matchedAmount` | `number` | no |
| `createdAt` | `string(date-time)` | no |

## BankResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `swiftCode` | `string` | no |
| `bankCode` | `string` | no |
| `country` | `string` | no |
| `address` | `string` | no |
| `bankCategoryId` | `string(uuid)` | no |
| `isActive` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## BankStatementPostingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `statementReference` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## BankStatementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `statementNumber` | `string` | no |
| `statementDate` | `string(date)` | no |
| `openingBalance` | `number` | no |
| `closingBalance` | `number` | no |
| `status` | `string` | no |
| `closedAt` | `string(date-time)` | no |
| `periodStart` | `string(date)` | no |
| `periodEnd` | `string(date)` | no |

## BankTransactionPageResponse

| Field | Type | Required |
|---|---|---|
| `items` | `BankTransactionResponse[]` | no |
| `total` | `integer(int64)` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |
| `totalPages` | `integer(int32)` | no |
| `validatedCredits` | `number` | no |
| `validatedDebits` | `number` | no |
| `draftCount` | `integer(int64)` | no |
| `totalsByCurrency` | `CurrencyTotals[]` | no |

## BankTransactionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `statementId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `transactionType` | `string` | no |
| `transactionDate` | `string(date)` | no |
| `amount` | `number` | no |
| `description` | `string` | no |
| `createdBy` | `string(uuid)` | no |
| `status` | `string` | no |
| `reconciledAt` | `string(date-time)` | no |
| `validatedAt` | `string(date-time)` | no |
| `validatedBy` | `string(uuid)` | no |
| `cancelledAt` | `string(date-time)` | no |
| `cancelledBy` | `string(uuid)` | no |
| `cancellationReason` | `string` | no |
| `origin` | `string` | no |
| `valueDate` | `string(date)` | no |
| `externalReference` | `string` | no |
| `partnerId` | `string(uuid)` | no |
| `partnerName` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## BankView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## Batch

| Field | Type | Required |
|---|---|---|
| `expectedYield` | `number` | no |
| `outputStep` | `number` | no |
| `wholeBatchesOnly` | `boolean` | no |
| `minimumQuantity` | `number` | no |
| `netPerBatch` | `number` | no |
| `supplyPolicy` | `string` | no |

## BatchPolicyRequest

| Field | Type | Required |
|---|---|---|
| `expectedYield` | `number` | no |
| `outputStep` | `number` | no |
| `wholeBatchesOnly` | `boolean` | no |
| `minimumQuantity` | `number` | no |
| `supplyPolicy` | `string` | no |

## BatchStatementLinesRequest

| Field | Type | Required |
|---|---|---|
| `lines` | `CreateStatementLineRequest[]` | yes |

## BilanDto

| Field | Type | Required |
|---|---|---|
| `actifs` | `ReportItemDto[]` | no |
| `passifs` | `ReportItemDto[]` | no |
| `capitauxPropres` | `ReportItemDto[]` | no |

## BillView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `customerId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `totalAmount` | `number` | no |
| `paidAmount` | `number` | no |
| `linkedServiceCode` | `string` | no |
| `linkedDocumentType` | `string` | no |
| `linkedDocumentId` | `string(uuid)` | no |
| `linkedSyncedAmount` | `number` | no |
| `linkedPendingSyncAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## BillingInvoiceLineRequest

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `unitPrice` | `number` | yes |
| `taxRate` | `number` | no |

## Block

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `stepId` | `string(uuid)` | no |
| `stepLabel` | `string` | no |

## BlockResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `chainCode` | `string` | no |
| `height` | `integer(int64)` | no |
| `previousHash` | `string` | no |
| `merkleRoot` | `string` | no |
| `blockHash` | `string` | no |
| `nonce` | `integer(int64)` | no |
| `difficulty` | `integer(int32)` | no |
| `transactionCount` | `integer(int32)` | no |
| `minedBy` | `string` | no |
| `minedAt` | `string(date-time)` | no |

## Blog

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `publishedAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `contentType` | `string` | no |
| `domain` | `string` | no |
| `ressourceId` | `string(uuid)` | no |
| `audioDuration` | `string` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `content` | `string` | no |
| `rawContent` | `string` | no |
| `readingTime` | `integer(int32)` | no |

## BlogCreateDTO

| Field | Type | Required |
|---|---|---|
| `title` | `string` | yes |
| `description` | `string` | yes |
| `authorId` | `string(uuid)` | yes |
| `tenantId` | `string(uuid)` | yes |
| `domain` | `string` | yes |
| `content` | `string` | yes |
| `rawContent` | `string` | no |
| `mediaIds` | `string(uuid)[]` | no |
| `tags` | `string[]` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `readingTime` | `integer(int32)` | yes |
| `categories` | `string[]` | yes |

## BomComponentRequest

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `componentProductId` | `string(uuid)` | yes |
| `quantityPerBatch` | `number` | yes |
| `role` | `string` | no |
| `scrapRate` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `lossMode` | `string` | no |

## BomOutputRequest

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | yes |
| `role` | `string` | yes |
| `mode` | `string` | yes |
| `value` | `number` | yes |
| `uomId` | `string(uuid)` | no |
| `groupCode` | `string` | no |
| `groupTotalPerBatch` | `number` | no |
| `groupUomId` | `string(uuid)` | no |
| `costSharePercent` | `number` | no |
| `qualityRequired` | `boolean` | no |
| `qualityRecycleMode` | `string` | no |

## BomResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `outputProductId` | `string(uuid)` | no |
| `outputQuantity` | `number` | no |
| `status` | `string` | no |
| `version` | `integer(int32)` | no |
| `rootBomId` | `string(uuid)` | no |
| `derivedFromBomId` | `string(uuid)` | no |
| `engaged` | `boolean` | no |
| `createsNewVersion` | `boolean` | no |
| `components` | `Component[]` | no |
| `outputs` | `Output[]` | no |
| `batchPolicy` | `Batch` | no |
| `revision` | `integer(int32)` | no |
| `parentBomId` | `string(uuid)` | no |

## BracketLine

| Field | Type | Required |
|---|---|---|
| `ordre` | `integer(int32)` | no |
| `lowerBound` | `number` | no |
| `upperBound` | `number` | no |
| `rate` | `number` | no |

## BrandRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |

## BrandView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `name` | `string` | no |
| `ownerOrganizationId` | `string(uuid)` | no |

## BrouillardComptableDto

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `type` | `string` | no |
| `statut` | `string` | no |
| `sourceId` | `string` | no |
| `sourceType` | `string` | no |
| `numeroPiece` | `string` | no |
| `datePiece` | `string(date)` | no |
| `libelle` | `string` | no |
| `montantTotal` | `number` | no |
| `devise` | `string` | no |
| `journalId` | `string(uuid)` | no |
| `journalCode` | `string` | no |
| `journalLibelle` | `string` | no |
| `periodeId` | `string(uuid)` | no |
| `periodeCode` | `string` | no |
| `ecritureId` | `string(uuid)` | no |
| `attachmentIds` | `string(uuid)[]` | no |
| `notes` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `createdBy` | `string` | no |
| `validatedBy` | `string` | no |
| `validatedAt` | `string(date-time)` | no |
| `rejectedBy` | `string` | no |
| `rejectedAt` | `string(date-time)` | no |
| `rejectionReason` | `string` | no |

## BrouillardRejectionRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## BrouillardValidationRequest

| Field | Type | Required |
|---|---|---|
| `notes` | `string` | no |
| `forceValidation` | `boolean` | no |

## Budget

Type: `object`

## BudgetVsRealise

| Field | Type | Required |
|---|---|---|
| `fiscalYearId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `lines` | `BudgetVsRealiseLine[]` | no |
| `totalBudgeted` | `number` | no |
| `totalRealised` | `number` | no |
| `totalVariance` | `number` | no |

## BudgetVsRealiseLine

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | no |
| `accountCode` | `string` | no |
| `accountLabel` | `string` | no |
| `budgeted` | `number` | no |
| `realised` | `number` | no |
| `variance` | `number` | no |

## BundleDiscountRequest

| Field | Type | Required |
|---|---|---|
| `minServices` | `integer(int32)` | no |
| `discountPercent` | `number` | no |
| `active` | `boolean` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## BundleDiscountView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `minServices` | `integer(int32)` | no |
| `discountPercent` | `number` | no |
| `active` | `boolean` | no |
| `updatedAt` | `string(date-time)` | no |

## BundleView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `bundleCode` | `string` | no |
| `name` | `string` | no |
| `bundleType` | `string` | no |
| `status` | `string` | no |

## BusinessActorMatch

| Field | Type | Required |
|---|---|---|
| `businessActorId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `displayName` | `string` | no |
| `code` | `string` | no |
| `active` | `boolean` | no |

## BusinessActorRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `isIndividual` | `boolean` | no |
| `isAvailable` | `boolean` | no |
| `isVerified` | `boolean` | no |
| `isActive` | `boolean` | no |
| `type` | `string` | no |
| `role` | `string` | no |
| `qualifications` | `string[]` | no |
| `paymentMethods` | `string[]` | no |
| `addresses` | `string(uuid)[]` | no |
| `biography` | `string` | no |
| `name` | `string` | yes |
| `businessId` | `string` | no |
| `niu` | `string` | no |
| `tradeRegistryNumber` | `string` | no |
| `website` | `string` | no |
| `contactPhone` | `string` | no |
| `privateAddress` | `string` | no |
| `businessAddress` | `string` | no |
| `businessProfile` | `string` | no |
| `socialNetwork` | `string` | no |
| `socialLinks` | `SocialLink[]` | no |

## BusinessActorResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `governanceStatus` | `string` | no |
| `governedByUserId` | `string(uuid)` | no |
| `governedAt` | `string(date-time)` | no |
| `governanceReason` | `string` | no |
| `code` | `string` | no |
| `isIndividual` | `boolean` | no |
| `isAvailable` | `boolean` | no |
| `isVerified` | `boolean` | no |
| `isActive` | `boolean` | no |
| `type` | `string` | no |
| `role` | `string` | no |
| `qualifications` | `string[]` | no |
| `paymentMethods` | `string[]` | no |
| `addresses` | `string(uuid)[]` | no |
| `biography` | `string` | no |
| `deletedAt` | `string(date-time)` | no |
| `name` | `string` | no |
| `businessId` | `string` | no |
| `niu` | `string` | no |
| `tradeRegistryNumber` | `string` | no |
| `website` | `string` | no |
| `contactPhone` | `string` | no |
| `privateAddress` | `string` | no |
| `businessAddress` | `string` | no |
| `businessProfile` | `string` | no |
| `socialNetwork` | `string` | no |
| `socialLinks` | `SocialLink[]` | no |

## BusinessDomainResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `service` | `string` | no |
| `parentId` | `string(uuid)` | no |
| `name` | `string` | no |
| `imageUri` | `string` | no |
| `imageId` | `string(uuid)` | no |
| `type` | `string` | no |
| `typeLabel` | `string` | no |
| `description` | `string` | no |

## CalculateRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `originPeriod` | `string` | no |
| `newBaseSalary` | `number` | no |
| `targetPeriod` | `string` | no |
| `reason` | `string` | no |

## CampaignResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `supervisorActorId` | `string(uuid)` | no |
| `campaignCode` | `string` | no |
| `campaignType` | `string` | no |
| `status` | `string` | no |
| `approvalRequired` | `boolean` | no |
| `scopeType` | `string` | no |
| `scheduledAt` | `string(date-time)` | no |
| `startedAt` | `string(date-time)` | no |
| `completedAt` | `string(date-time)` | no |
| `variancePercent` | `number` | no |
| `notes` | `string` | no |

## CampaignSummaryView

| Field | Type | Required |
|---|---|---|
| `totalCampaigns` | `integer(int32)` | no |
| `activeCampaigns` | `integer(int64)` | no |
| `pendingApprovalCampaigns` | `integer(int64)` | no |

## CapacityRequest

| Field | Type | Required |
|---|---|---|
| `totalCapacity` | `number` | yes |

## CaptchaChallengeResponse

| Field | Type | Required |
|---|---|---|
| `captchaToken` | `string` | no |
| `prompt` | `string` | no |
| `answerPreview` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## CaptchaVerificationResponse

| Field | Type | Required |
|---|---|---|
| `captchaVerificationToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## CapturePayVariableRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `period` | `string` | no |
| `overtimeHoursDay` | `number` | no |
| `overtimeHoursNight` | `number` | no |
| `overtimeHoursSundayHoliday` | `number` | no |
| `bonuses` | `number` | no |
| `unpaidAbsenceDays` | `number` | no |
| `advances` | `number` | no |
| `workedDaysOverride` | `integer(int32)` | no |

## CashAuditEntryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `action` | `string` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `details` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashCollectionRequest

| Field | Type | Required |
|---|---|---|
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `courierWalletId` | `string(uuid)` | no |
| `currency` | `string` | no |
| `shares` | `ShareDto[]` | no |

## CashCollectionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `courierWalletId` | `string(uuid)` | no |
| `expectedAmount` | `number` | no |
| `collectedAmount` | `number` | no |
| `amountToRemit` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `shares` | `ShareDto[]` | no |
| `createdAt` | `string(date-time)` | no |
| `collectedAt` | `string(date-time)` | no |
| `remittedAt` | `string(date-time)` | no |

## CashDashboardView

| Field | Type | Required |
|---|---|---|
| `registerCount` | `integer(int64)` | no |
| `activeSessionCount` | `integer(int64)` | no |
| `pendingFundRequestCount` | `integer(int64)` | no |
| `pendingBillCount` | `integer(int64)` | no |
| `globalBalance` | `number` | no |
| `movementCountToday` | `integer(int64)` | no |

## CashDocumentView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashDrawerAccountView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `ownerId` | `string(uuid)` | no |
| `ownerName` | `string` | no |
| `number` | `string` | no |
| `balance` | `number` | no |
| `currency` | `string` | no |
| `type` | `string` | no |
| `linkedThirdPartyId` | `string(uuid)` | no |

## CashFlowDto

| Field | Type | Required |
|---|---|---|
| `operationnel` | `CashFlowItemDto[]` | no |
| `investissement` | `CashFlowItemDto[]` | no |
| `financement` | `CashFlowItemDto[]` | no |

## CashFlowItemDto

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `description` | `string` | no |
| `amount` | `number` | no |
| `category` | `string` | no |

## CashFlowStatement

| Field | Type | Required |
|---|---|---|
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `inflows` | `number` | no |
| `outflows` | `number` | no |
| `netFlow` | `number` | no |

## CashMovementView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `accountId` | `string(uuid)` | no |
| `type` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `reference` | `string` | no |
| `status` | `string` | no |
| `accountingPostingId` | `string(uuid)` | no |
| `accountingEntryType` | `string` | no |
| `registerAccountNumber` | `string` | no |
| `counterpartyAccountNumber` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashNotificationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `channel` | `string` | no |
| `subject` | `string` | no |
| `recipient` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashReconciliationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `status` | `string` | no |
| `review` | `string` | no |
| `justification` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `reviewedAt` | `string(date-time)` | no |

## CashRegisterPostingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `registerReference` | `string` | no |
| `registerId` | `string(uuid)` | no |
| `registerAccountId` | `string(uuid)` | no |
| `registerAccountNumber` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `postingType` | `string` | no |
| `sessionId` | `string(uuid)` | no |
| `movementId` | `string(uuid)` | no |
| `debitAccountNumber` | `string` | no |
| `creditAccountNumber` | `string` | no |
| `counterpartyAccountNumber` | `string` | no |
| `note` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashRegisterView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `status` | `string` | no |
| `assignedCashierId` | `string(uuid)` | no |
| `accountingAccountId` | `string(uuid)` | no |
| `accountingAccountNumber` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## CashReportView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `reportType` | `string` | no |
| `payload` | `object` | no |
| `generatedAt` | `string(date-time)` | no |

## CashierAssignmentView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `cashierId` | `string(uuid)` | no |
| `assignedAt` | `string(date-time)` | no |

## CashierLookupView

| Field | Type | Required |
|---|---|---|
| `organizations` | `KernelOrganizationView[]` | no |
| `agencies` | `KernelAgencyView[]` | no |
| `cashiers` | `CashierProfileView[]` | no |
| `accounts` | `CashDrawerAccountView[]` | no |
| `customers` | `CounterpartyView[]` | no |

## CashierProfileView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `kernelUserId` | `string(uuid)` | no |
| `email` | `string` | no |
| `fullName` | `string` | no |
| `kind` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## CashierSessionView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `cashierId` | `string(uuid)` | no |
| `status` | `string` | no |
| `openingAmount` | `number` | no |
| `closingAmount` | `number` | no |
| `currency` | `string` | no |
| `openedAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |
| `locked` | `boolean` | no |

## CatalogServiceView

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `nativeService` | `boolean` | no |
| `active` | `boolean` | no |

## CatalogView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `catalogType` | `string` | no |
| `status` | `string` | no |

## Categorie

| Field | Type | Required |
|---|---|---|
| `categorieId` | `string(uuid)` | no |
| `categorieName` | `string` | no |
| `groupeId` | `string(uuid)` | no |
| `dateSuppression` | `string(date-time)` | no |
| `postsIds` | `string(uuid)[]` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## CategorieRequest

| Field | Type | Required |
|---|---|---|
| `nom` | `string` | yes |
| `description` | `string` | no |

## CategorieResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `nom` | `string` | no |
| `description` | `string` | no |

## CategorizeProductRequest

| Field | Type | Required |
|---|---|---|
| `categoryId` | `string(uuid)` | no |

## CategoryCreateDTO

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |
| `description` | `string` | no |
| `domain` | `string` | no |

## CategoryEntity

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `domain` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## CategoryRequest

| Field | Type | Required |
|---|---|---|
| `parentId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | yes |
| `name` | `string` | yes |

## CategoryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `parentCategoryId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `path` | `string` | no |
| `status` | `string` | no |

## CeilingRequest

| Field | Type | Required |
|---|---|---|
| `ceiling` | `number` | no |

## CeremonyResponse

| Field | Type | Required |
|---|---|---|
| `challengeId` | `string(uuid)` | no |
| `optionsJson` | `string` | no |

## CertView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `certificationType` | `string` | no |
| `certificateNumber` | `string` | no |
| `status` | `string` | no |

## CertificationRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `certificationType` | `string` | yes |
| `certificateNumber` | `string` | yes |
| `issuingAuthority` | `string` | yes |
| `issuedAt` | `string(date)` | yes |
| `expiresAt` | `string(date)` | no |

## CertificationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `obtainmentDate` | `string(date-time)` | no |

## ChainValidationReport

| Field | Type | Required |
|---|---|---|
| `chainCode` | `string` | no |
| `valid` | `boolean` | no |
| `checkedBlocks` | `integer(int64)` | no |
| `checkedTransactions` | `integer(int64)` | no |
| `latestHash` | `string` | no |
| `errors` | `string[]` | no |

## ChallengeRequest

| Field | Type | Required |
|---|---|---|
| `walletId` | `string(uuid)` | no |

## ChallengeResponse

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `codePreview` | `string` | no |

## ChallengeView

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `codePreview` | `string` | no |

## ChangeAccountStatusRequest

| Field | Type | Required |
|---|---|---|
| `status` | `string` | yes |

## ChangePasswordRequest

| Field | Type | Required |
|---|---|---|
| `currentPassword` | `string` | yes |
| `newPassword` | `string` | yes |

## ChangeRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `requestedByUserId` | `string(uuid)` | no |
| `action` | `string` | no |
| `status` | `string` | no |
| `decisionReason` | `string` | no |

## CharacteristicRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `unitId` | `string(uuid)` | no |
| `minimumValue` | `number` | no |
| `targetValue` | `number` | no |
| `maximumValue` | `number` | no |

## CheckDepositItemResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `depositId` | `string(uuid)` | no |
| `checkId` | `string(uuid)` | no |
| `amount` | `number` | no |

## CheckDepositResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `depositDate` | `string(date)` | no |
| `status` | `string` | no |
| `totalAmount` | `number` | no |
| `checkCount` | `integer(int32)` | no |
| `cashedDate` | `string(date)` | no |
| `bankTransactionId` | `string(uuid)` | no |
| `submittedAt` | `string(date-time)` | no |
| `validatedAt` | `string(date-time)` | no |
| `rejectedAt` | `string(date-time)` | no |
| `rejectionReason` | `string` | no |
| `items` | `CheckDepositItemResponse[]` | no |
| `createdAt` | `string(date-time)` | no |

## CheckPaymentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `checkType` | `string` | no |
| `checkNumber` | `string` | no |
| `amount` | `number` | no |
| `amountInWords` | `string` | no |
| `currency` | `string` | no |
| `partnerName` | `string` | no |
| `partnerId` | `string(uuid)` | no |
| `status` | `string` | no |
| `issueDate` | `string(date)` | no |
| `dueDate` | `string(date)` | no |
| `receiptDate` | `string(date)` | no |
| `issuerBank` | `string` | no |
| `imageUrl` | `string` | no |
| `description` | `string` | no |
| `checkbookId` | `string(uuid)` | no |
| `bankTransactionId` | `string(uuid)` | no |
| `checkDepositId` | `string(uuid)` | no |
| `rejectionReason` | `string` | no |
| `cancellationReason` | `string` | no |

## CheckbookResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `prefix` | `string` | no |
| `type` | `string` | no |
| `isSystem` | `boolean` | no |
| `startNumber` | `integer(int64)` | no |
| `endNumber` | `integer(int64)` | no |
| `currentNumber` | `integer(int64)` | no |
| `availableChecks` | `integer(int64)` | no |
| `usedCount` | `integer(int64)` | no |
| `totalCapacity` | `integer(int64)` | no |
| `status` | `string` | no |
| `issuedAt` | `string(date)` | no |
| `closedAt` | `string(date-time)` | no |

## CheckbookStats

| Field | Type | Required |
|---|---|---|
| `checkbookId` | `string(uuid)` | no |
| `usedChecksCount` | `integer(int64)` | no |
| `totalAmountIssued` | `number` | no |
| `totalAmountCashed` | `number` | no |
| `remainingChecks` | `integer(int64)` | no |

## ChecklistItem

| Field | Type | Required |
|---|---|---|
| `documentCategory` | `string` | no |
| `mandatory` | `boolean` | no |
| `present` | `boolean` | no |

## CheckoutItem

| Field | Type | Required |
|---|---|---|
| `label` | `string` | no |
| `description` | `string` | no |
| `quantity` | `integer(int32)` | no |
| `unitAmount` | `number` | no |

## ClaimClientApplicationOwnershipRequest

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `clientSecret` | `string` | no |

## ClientApplicationOwnershipClaimResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `clientApplicationId` | `string(uuid)` | no |
| `requesterUserId` | `string(uuid)` | no |
| `requesterTenantId` | `string(uuid)` | no |
| `requestedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `resolvedAt` | `string(date-time)` | no |
| `resolvedBy` | `string(uuid)` | no |
| `note` | `string` | no |

## ClientApplicationPlanResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `allowedServices` | `string[]` | no |
| `systemDefault` | `boolean` | no |

## ClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `status` | `string` | no |
| `systemManaged` | `boolean` | no |
| `allowedServices` | `string[]` | no |
| `pendingServices` | `string[]` | no |
| `ownerUserId` | `string(uuid)` | no |
| `reviewRequestedAt` | `string(date-time)` | no |
| `reviewedAt` | `string(date-time)` | no |
| `reviewNote` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `lastAuthenticatedAt` | `string(date-time)` | no |
| `secretRotatedAt` | `string(date-time)` | no |
| `iconUri` | `string` | no |

## CloneAdministrativeRoleRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `scopeType` | `string` | no |

## CloseMaterialRequestRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## CloseSessionRequest

| Field | Type | Required |
|---|---|---|
| `closingAmount` | `number` | yes |
| `note` | `string` | no |

## ClosedCountResponse

| Field | Type | Required |
|---|---|---|
| `closed` | `integer(int64)` | no |

## ClosingRunView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `periodLabel` | `string` | no |
| `status` | `string` | no |
| `totalReceivables` | `number` | no |
| `totalPayables` | `number` | no |
| `startedAt` | `string(date-time)` | no |
| `completedAt` | `string(date-time)` | no |
| `blockingIssues` | `string[]` | no |

## Comment

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `content` | `string` | no |
| `commentByUser` | `string(uuid)` | no |
| `commentByName` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `entityId` | `string(uuid)` | no |
| `entityType` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## CommentDTO

| Field | Type | Required |
|---|---|---|
| `content` | `string` | yes |
| `commentByUser` | `string(uuid)` | yes |
| `commentByName` | `string` | no |
| `entityId` | `string(uuid)` | yes |
| `entityType` | `string` | yes |

## CommentReply

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `content` | `string` | no |
| `replyByUserId` | `string(uuid)` | no |
| `replyByName` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `commentId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |

## CommentReplyDTO

DTO représentant une réponse à un commentaire.

| Field | Type | Required |
|---|---|---|
| `content` | `string` | yes |
| `replyByUserId` | `string(uuid)` | yes |
| `replyByName` | `string` | no |
| `commentId` | `string(uuid)` | yes |

## Commentaire

| Field | Type | Required |
|---|---|---|
| `commentaireId` | `string(uuid)` | no |
| `content` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `authorName` | `string` | no |
| `creationDate` | `string(date-time)` | no |
| `modificationDate` | `string(date-time)` | no |
| `suppressionDate` | `string(date-time)` | no |
| `postId` | `string(uuid)` | no |
| `commentaireParentId` | `string(uuid)` | no |
| `responses` | `Commentaire[]` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## CommercialAddOnCatalogResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `serviceCodes` | `string[]` | no |
| `compatiblePlanCodes` | `string[]` | no |
| `serviceQuotas` | `CommercialServiceQuotaResponse[]` | no |

## CommercialAddOnResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `serviceCodes` | `string[]` | no |
| `compatiblePlanCodes` | `string[]` | no |

## CommercialCommissionPolicy

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `mode` | `string` | no |
| `rateBps` | `integer(int32)` | no |
| `maxRateBps` | `integer(int32)` | no |

## CommercialDocumentLineView

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `product` | `ProductSummaryView` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `netAmount` | `number` | no |
| `taxRate` | `number` | no |
| `taxAmount` | `number` | no |
| `lineAmount` | `number` | no |

## CommercialDocumentView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `type` | `string` | no |
| `organizationId` | `string(uuid)` | no |
| `documentNumber` | `string` | no |
| `status` | `string` | no |
| `linkedAccountingInvoiceId` | `string(uuid)` | no |
| `linkedCashierBillId` | `string(uuid)` | no |
| `counterparty` | `CounterpartySummaryView` | no |
| `salesAgentThirdPartyId` | `string(uuid)` | no |
| `currency` | `string` | no |
| `lines` | `CommercialDocumentLineView[]` | no |
| `paymentSchedule` | `PaymentScheduleView[]` | no |
| `totalQuantity` | `number` | no |
| `subtotalAmount` | `number` | no |
| `totalTaxAmount` | `number` | no |
| `totalAmount` | `number` | no |
| `scheduledAmount` | `number` | no |
| `paidScheduledAmount` | `number` | no |
| `remainingScheduledAmount` | `number` | no |
| `createdAt` | `string(date-time)` | no |

## CommercialPlanCatalogResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `targetType` | `string` | no |
| `packCodes` | `string[]` | no |
| `serviceCodes` | `string[]` | no |
| `compatibleAddOnCodes` | `string[]` | no |
| `serviceQuotas` | `CommercialServiceQuotaResponse[]` | no |
| `systemDefault` | `boolean` | no |
| `commissionPolicies` | `CommercialCommissionPolicy[]` | no |

## CommercialPlanCheckoutRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `addOnCodes` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `clientId` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `idempotencyKey` | `string` | no |

## CommercialPlanCheckoutResponse

| Field | Type | Required |
|---|---|---|
| `orderId` | `string(uuid)` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `status` | `string` | no |
| `planCode` | `string` | no |
| `addOnCodes` | `string[]` | no |
| `services` | `string[]` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `redirectUrl` | `string` | no |
| `providerReference` | `string` | no |

## CommercialPlanOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `planCode` | `string` | no |
| `addOnCodes` | `string[]` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## CommercialPlanQuoteRequest

| Field | Type | Required |
|---|---|---|
| `addOnCodes` | `string[]` | no |
| `billingPeriod` | `string` | no |

## CommercialPlanQuoteResponse

| Field | Type | Required |
|---|---|---|
| `plan` | `CommercialPlanResponse` | no |
| `addOns` | `CommercialAddOnResponse[]` | no |
| `billingPeriod` | `string` | no |
| `lines` | `ServicePriceResponse[]` | no |
| `total` | `number` | no |
| `currency` | `string` | no |

## CommercialPlanResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `targetType` | `string` | no |
| `packCodes` | `string[]` | no |
| `serviceCodes` | `string[]` | no |
| `compatibleAddOnCodes` | `string[]` | no |
| `systemDefault` | `boolean` | no |

## CommercialServiceQuota

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## CommercialServiceQuotaResponse

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## CommercialSubscriptionCatalogResponse

| Field | Type | Required |
|---|---|---|
| `plans` | `CommercialPlanCatalogResponse[]` | no |
| `addOns` | `CommercialAddOnCatalogResponse[]` | no |

## CommissionAssetRequest

| Field | Type | Required |
|---|---|---|
| `physicalSpaceId` | `string(uuid)` | no |
| `ownerActorId` | `string(uuid)` | no |
| `supplierThirdPartyId` | `string(uuid)` | no |
| `assetClass` | `string` | yes |
| `criticality` | `string` | yes |
| `complianceStatus` | `string` | yes |
| `acquisitionCost` | `number` | no |
| `currentValue` | `number` | no |
| `depreciationMethod` | `string` | yes |
| `acquisitionDate` | `string(date-time)` | no |
| `warrantyUntil` | `string(date-time)` | no |
| `expectedRenewalDate` | `string(date-time)` | no |
| `lastComplianceCheckAt` | `string(date-time)` | no |
| `nextComplianceCheckAt` | `string(date-time)` | no |
| `maintenanceContractReference` | `string` | no |
| `notes` | `string` | no |

## CommissionSiteRequest

| Field | Type | Required |
|---|---|---|
| `siteCategory` | `string` | yes |
| `operatingModel` | `string` | yes |
| `cashEnabled` | `boolean` | no |
| `warehouseEnabled` | `boolean` | no |
| `maintenanceEnabled` | `boolean` | no |
| `inventoryEnabled` | `boolean` | no |
| `documentComplianceRequired` | `boolean` | no |
| `defaultPhysicalSpaceId` | `string(uuid)` | no |
| `readinessNotes` | `string` | no |

## CompensationRequest

| Field | Type | Required |
|---|---|---|
| `beneficiaryWalletId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |

## CompensationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `reference` | `string` | no |
| `fundWalletId` | `string(uuid)` | no |
| `beneficiaryWalletId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `createdAt` | `string(date-time)` | no |

## CompleteEnrollmentRequest

| Field | Type | Required |
|---|---|---|
| `note` | `number` | no |
| `attestationId` | `string(uuid)` | no |

## CompleteInterviewRequest

| Field | Type | Required |
|---|---|---|
| `notes` | `string` | no |
| `resultat` | `string` | no |

## CompleteProductionOrderRequest

| Field | Type | Required |
|---|---|---|
| `producedQuantity` | `number` | yes |
| `conversionCost` | `number` | no |
| `currency` | `string` | no |
| `outputLots` | `OutputLotRequest[]` | yes |

## CompleteRequest

| Field | Type | Required |
|---|---|---|
| `actualCost` | `number` | yes |
| `currency` | `string` | no |

## CompleteSynchronizationJobRequest

| Field | Type | Required |
|---|---|---|
| `summary` | `string` | yes |

## Component

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `componentProductId` | `string(uuid)` | no |
| `quantityPerBatch` | `number` | no |
| `role` | `string` | no |
| `scrapRate` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `stockUomId` | `string(uuid)` | no |
| `stockConversionFactor` | `number` | no |
| `lossMode` | `string` | no |
| `stockStep` | `number` | no |
| `stockQuantityPerBatch` | `number` | no |

## ComponentCapacity

| Field | Type | Required |
|---|---|---|
| `componentProductId` | `string(uuid)` | no |
| `role` | `string` | no |
| `available` | `number` | no |
| `requiredPerUnit` | `number` | no |
| `maxFromThis` | `number` | no |
| `limiting` | `boolean` | no |

## ComponentRequirement

| Field | Type | Required |
|---|---|---|
| `componentProductId` | `string(uuid)` | no |
| `role` | `string` | no |
| `required` | `number` | no |
| `available` | `number` | no |
| `shortfall` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `stockUomId` | `string(uuid)` | no |

## CompteResultatDto

| Field | Type | Required |
|---|---|---|
| `produits` | `ReportItemDto[]` | no |
| `charges` | `ReportItemDto[]` | no |

## ConfigureOverdraftRequest

| Field | Type | Required |
|---|---|---|
| `overdraftAllowed` | `boolean` | no |
| `overdraftLimit` | `number` | no |

## ConfirmEmailVerificationRequest

| Field | Type | Required |
|---|---|---|
| `verificationToken` | `string` | yes |

## ConfirmMfaLoginRequest

| Field | Type | Required |
|---|---|---|
| `mfaToken` | `string` | yes |
| `code` | `string` | yes |

## ConfirmMfaRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |

## ConfirmRequest

| Field | Type | Required |
|---|---|---|
| `walletId` | `string(uuid)` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## ConnectedApplicationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `scope` | `string` | no |
| `grantedAt` | `string(date-time)` | no |
| `lastUsedAt` | `string(date-time)` | no |

## ConnectorFieldResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `connectorTypeId` | `string(uuid)` | no |
| `fieldName` | `string` | no |
| `fieldLabel` | `string` | no |
| `fieldType` | `string` | no |
| `required` | `boolean` | no |
| `displayOrder` | `integer(int32)` | no |

## ConsentScreenResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `scope` | `string` | no |
| `willAccess` | `string[]` | no |

## ConsentsRequest

| Field | Type | Required |
|---|---|---|
| `acceptTerms` | `boolean` | no |
| `acceptDataProcessing` | `boolean` | no |
| `acceptGeolocation` | `boolean` | no |

## ConsumeRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `fifo` | `boolean` | no |

## ConsumedComponent

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `totalCost` | `number` | no |
| `plannedQuantity` | `number` | no |
| `standardQuantity` | `number` | no |

## ConsumptionCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `quantityBefore` | `number` | no |
| `quantityAfter` | `number` | no |
| `materialCostBefore` | `number` | no |
| `materialCostAfter` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `correctedBy` | `string(uuid)` | no |
| `correctedAt` | `string(date-time)` | no |

## ConsumptionRequest

| Field | Type | Required |
|---|---|---|
| `requirementId` | `string(uuid)` | no |
| `organizationProductId` | `string(uuid)` | yes |
| `quantityPlanned` | `number` | yes |
| `uomId` | `string(uuid)` | yes |

## ContactResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `contactableType` | `string` | no |
| `contactableId` | `string(uuid)` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `title` | `string` | no |
| `isEmailVerified` | `boolean` | no |
| `isPhoneNumberVerified` | `boolean` | no |
| `isFavorite` | `boolean` | no |
| `phoneNumber` | `string` | no |
| `secondaryPhoneNumber` | `string` | no |
| `faxNumber` | `string` | no |
| `email` | `string` | no |
| `secondaryEmail` | `string` | no |
| `emailVerifiedAt` | `string(date-time)` | no |
| `phoneVerifiedAt` | `string(date-time)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `deletedAt` | `string(date-time)` | no |

## ContractResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `position` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `salaireBase` | `number` | no |
| `avantagesNature` | `number` | no |
| `periodeEssai` | `integer(int32)` | no |
| `status` | `string` | no |
| `motifFin` | `string` | no |
| `documentFileId` | `string(uuid)` | no |

## ConvertApplicationRequest

| Field | Type | Required |
|---|---|---|
| `managerId` | `string(uuid)` | no |
| `numCnps` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `dateEmbauche` | `string(date)` | no |
| `departmentCode` | `string` | no |
| `modePaiement` | `string` | no |
| `compteBancaire` | `string` | no |
| `numMobileMoney` | `string` | no |
| `operateurMm` | `string` | no |
| `contractType` | `string` | no |
| `position` | `string` | no |
| `contractDateDebut` | `string(date)` | no |
| `contractDateFin` | `string(date)` | no |
| `salaireBase` | `number` | no |
| `avantagesNature` | `number` | no |
| `periodeEssai` | `integer(int32)` | no |

## ConvertMaterialRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `sourceProductId` | `string(uuid)` | yes |
| `sourceQuantity` | `number` | yes |
| `targetProductId` | `string(uuid)` | yes |
| `targetQuantity` | `number` | yes |
| `referenceNumber` | `string` | yes |

## CorrectConsumptionRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectMovementRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectOutputRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `lotId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectPriceRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `unitCost` | `number` | yes |
| `currency` | `string` | no |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectReceiptRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `kind` | `string` | yes |
| `subjectId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectTransferRequest

| Field | Type | Required |
|---|---|---|
| `correctionId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## CorrectionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `transferId` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `quantityBefore` | `number` | no |
| `quantityAfter` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `correctedBy` | `string(uuid)` | no |
| `correctedAt` | `string(date-time)` | no |

## CountRequest

| Field | Type | Required |
|---|---|---|
| `warehouseId` | `string(uuid)` | yes |
| `countType` | `string` | yes |
| `scheduledAt` | `string(date-time)` | yes |

## CountView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `countType` | `string` | no |
| `status` | `string` | no |

## CounterpartRequest

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | yes |
| `sense` | `string` | yes |
| `amountType` | `string` | yes |
| `ledgerId` | `string(uuid)` | no |
| `requiresThirdParty` | `boolean` | no |

## CounterpartySummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `type` | `string` | no |
| `active` | `boolean` | no |

## CounterpartyView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `role` | `string` | no |
| `active` | `boolean` | no |

## Course

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `publishedAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `contentType` | `string` | no |
| `domain` | `string` | no |
| `ressourceId` | `string(uuid)` | no |
| `audioDuration` | `string` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `trainerName` | `string` | no |
| `duration` | `string` | no |
| `level` | `string` | no |

## CourseCreateDto

| Field | Type | Required |
|---|---|---|
| `title` | `string` | yes |
| `description` | `string` | yes |
| `authorId` | `string(uuid)` | yes |
| `tenantId` | `string(uuid)` | yes |
| `domain` | `string` | yes |
| `content` | `string` | yes |
| `rawContent` | `string` | no |
| `mediaIds` | `string(uuid)[]` | no |
| `tags` | `string[]` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `readingTime` | `integer(int32)` | yes |
| `categories` | `string[]` | yes |
| `trainerName` | `string` | yes |
| `duration` | `string` | yes |
| `level` | `string` | yes |

## CourseProgressView

| Field | Type | Required |
|---|---|---|
| `percent` | `integer(int32)` | no |
| `completedUnitIds` | `string(uuid)[]` | no |
| `enrolled` | `boolean` | no |

## CreateAccountGenerationRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `type` | `string` | yes |
| `notes` | `string` | no |
| `externalId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## CreateAccountRequest

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | yes |
| `label` | `string` | yes |
| `accountType` | `string` | yes |
| `externalId` | `string(uuid)` | no |
| `notes` | `string` | no |

## CreateAccountingPeriodRequest

| Field | Type | Required |
|---|---|---|
| `fiscalYearId` | `string(uuid)` | yes |
| `startDate` | `string(date)` | yes |
| `endDate` | `string(date)` | yes |
| `organizationId` | `string(uuid)` | yes |

## CreateActionRequest

| Field | Type | Required |
|---|---|---|
| `entityId` | `string(uuid)` | no |
| `entityType` | `string` | no |
| `type` | `string` | no |
| `title` | `string` | no |
| `content` | `string` | no |
| `scheduledDate` | `string(date-time)` | no |
| `effect` | `string` | no |
| `notificationMethod` | `string` | no |
| `assignedUserId` | `string(uuid)` | no |

## CreateActorRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `firstName` | `string` | yes |
| `lastName` | `string` | yes |
| `name` | `string` | no |
| `phoneNumber` | `string` | no |
| `email` | `string` | no |
| `description` | `string` | no |
| `type` | `string` | no |
| `gender` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |
| `nationality` | `string` | no |
| `birthDate` | `string(date)` | no |
| `profession` | `string` | no |
| `biography` | `string` | no |
| `addresses` | `string(uuid)[]` | no |
| `contacts` | `string(uuid)[]` | no |

## CreateAddressRequest

| Field | Type | Required |
|---|---|---|
| `addressableType` | `string` | yes |
| `addressableId` | `string(uuid)` | yes |
| `type` | `string` | yes |
| `addressLine1` | `string` | yes |
| `addressLine2` | `string` | no |
| `city` | `string` | no |
| `state` | `string` | no |
| `locality` | `string` | no |
| `countryId` | `string(uuid)` | no |
| `postalCode` | `string` | no |
| `poBox` | `string` | no |
| `isDefault` | `boolean` | no |
| `neighborhood` | `string` | no |
| `informalDescription` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |

## CreateAdministrativeRoleRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |

## CreateAgencyAffiliationRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `actorId` | `string(uuid)` | yes |
| `type` | `string` | no |
| `active` | `boolean` | no |

## CreateAgencyRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `ownerId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `name` | `string` | yes |
| `location` | `string` | no |
| `description` | `string` | no |
| `transferable` | `boolean` | no |
| `active` | `boolean` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `isIndividualBusiness` | `boolean` | no |
| `isHeadquarter` | `boolean` | no |
| `country` | `string` | no |
| `city` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `openTime` | `string` | no |
| `closeTime` | `string` | no |
| `phone` | `string` | no |
| `email` | `string` | no |
| `whatsapp` | `string` | no |
| `greetingMessage` | `string` | no |
| `averageRevenue` | `number` | no |
| `capitalShare` | `number` | no |
| `registrationNumber` | `string` | no |
| `socialNetwork` | `string` | no |
| `taxNumber` | `string` | no |
| `keywords` | `string[]` | no |
| `isPublic` | `boolean` | no |
| `isBusiness` | `boolean` | no |
| `totalAffiliatedCustomers` | `integer(int32)` | no |
| `agencyType` | `string` | no |

## CreateApplicationRequest

| Field | Type | Required |
|---|---|---|
| `jobOfferId` | `string(uuid)` | no |
| `candidatNom` | `string` | no |
| `candidatPrenom` | `string` | no |
| `candidatEmail` | `string` | no |
| `candidatTelephone` | `string` | no |
| `cvFileId` | `string(uuid)` | no |
| `lettreMotivationFileId` | `string(uuid)` | no |

## CreateAssignmentRequest

| Field | Type | Required |
|---|---|---|
| `cashierId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |

## CreateAttachmentRequest

| Field | Type | Required |
|---|---|---|
| `targetType` | `string` | yes |
| `targetId` | `string(uuid)` | yes |
| `filename` | `string` | yes |
| `contentType` | `string` | yes |
| `sizeBytes` | `integer(int64)` | yes |

## CreateAuditEntryRequest

| Field | Type | Required |
|---|---|---|
| `action` | `string` | yes |
| `targetType` | `string` | yes |
| `targetId` | `string(uuid)` | no |
| `details` | `string` | no |

## CreateBankReconciliationRequest

| Field | Type | Required |
|---|---|---|
| `reconciliationReference` | `string` | yes |
| `bankAccountNumber` | `string` | yes |
| `matchedAmount` | `number` | yes |

## CreateBankRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |

## CreateBankStatementPostingRequest

| Field | Type | Required |
|---|---|---|
| `statementReference` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |

## CreateBillRequest

| Field | Type | Required |
|---|---|---|
| `customerId` | `string(uuid)` | yes |
| `reference` | `string` | yes |
| `totalAmount` | `number` | yes |
| `currency` | `string` | yes |

## CreateBomRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `outputProductId` | `string(uuid)` | yes |
| `outputQuantity` | `number` | yes |
| `uomId` | `string(uuid)` | no |
| `components` | `BomComponentRequest[]` | yes |
| `outputs` | `BomOutputRequest[]` | no |
| `batchPolicy` | `BatchPolicyRequest` | no |

## CreateBusinessDomainRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `service` | `string` | no |
| `parentId` | `string(uuid)` | no |
| `name` | `string` | yes |
| `imageUri` | `string` | no |
| `imageId` | `string(uuid)` | no |
| `type` | `string` | no |
| `typeLabel` | `string` | no |
| `description` | `string` | no |

## CreateCashRegisterPostingRequest

| Field | Type | Required |
|---|---|---|
| `registerReference` | `string` | yes |
| `registerId` | `string(uuid)` | no |
| `registerAccountId` | `string(uuid)` | no |
| `registerAccountNumber` | `string` | no |
| `amount` | `number` | yes |
| `currency` | `string` | yes |
| `postingType` | `string` | yes |
| `sessionId` | `string(uuid)` | no |
| `movementId` | `string(uuid)` | no |
| `counterpartyAccountNumber` | `string` | no |
| `note` | `string` | no |

## CreateCashRegisterRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `agencyId` | `string(uuid)` | no |

## CreateCashierProfileRequest

| Field | Type | Required |
|---|---|---|
| `kernelUserId` | `string(uuid)` | no |
| `email` | `string(email)` | no |
| `fullName` | `string` | yes |
| `agencyId` | `string(uuid)` | no |
| `kind` | `string` | yes |

## CreateCertificationRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `name` | `string` | yes |
| `description` | `string` | no |
| `obtainmentDate` | `string(date-time)` | no |

## CreateCheckDepositRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `reference` | `string` | yes |
| `depositDate` | `string(date)` | yes |
| `checkIds` | `string(uuid)[]` | no |

## CreateClientApplicationRequest

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `clientSecret` | `string` | no |
| `planCode` | `string` | no |
| `allowedServices` | `string[]` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |
| `ownerUserId` | `string(uuid)` | no |
| `publicClient` | `boolean` | no |

## CreateCommercialDocumentRequest

| Field | Type | Required |
|---|---|---|
| `counterpartyThirdPartyId` | `string(uuid)` | yes |
| `salesAgentThirdPartyId` | `string(uuid)` | no |
| `documentNumber` | `string` | no |
| `currency` | `string` | yes |
| `lines` | `BillingInvoiceLineRequest[]` | yes |
| `paymentSchedule` | `PaymentScheduleRequest[]` | no |

## CreateCommercialThirdPartyRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `partyType` | `string` | yes |
| `partyId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `accountingAccount` | `string` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `enabled` | `boolean` | no |
| `prospect` | `boolean` | no |
| `type` | `string` | no |
| `legalForm` | `string` | no |
| `uniqueIdentificationNumber` | `string` | no |
| `tradeRegistrationNumber` | `string` | no |
| `acronym` | `string` | no |
| `longName` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `accountingAccountNumbers` | `string[]` | no |
| `authorizedPaymentMethods` | `string[]` | no |
| `authorizedCreditLimit` | `number` | no |
| `maxDiscountRate` | `number` | no |
| `vatSubject` | `boolean` | no |
| `operationsBalance` | `number` | no |
| `openingBalance` | `number` | no |
| `payTermNumber` | `integer(int32)` | no |
| `payTermType` | `string` | no |
| `thirdPartyFamily` | `string` | no |
| `classification` | `string` | no |
| `taxNumber` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `salesAgentProfile` | `SalesAgentProfileRequest` | no |
| `website` | `string` | no |
| `notes` | `string` | no |
| `vatNumber` | `string` | no |
| `businessSector` | `string` | no |
| `companySize` | `string` | no |
| `preferredChannel` | `string` | no |
| `fax` | `string` | no |
| `contact` | `string` | no |

## CreateContactRequest

| Field | Type | Required |
|---|---|---|
| `contactableType` | `string` | yes |
| `contactableId` | `string(uuid)` | yes |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `title` | `string` | no |
| `isEmailVerified` | `boolean` | no |
| `isPhoneNumberVerified` | `boolean` | no |
| `isFavorite` | `boolean` | no |
| `phoneNumber` | `string` | no |
| `secondaryPhoneNumber` | `string` | no |
| `faxNumber` | `string` | no |
| `email` | `string` | no |
| `secondaryEmail` | `string` | no |

## CreateCurrencyRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `symbol` | `string` | yes |

## CreateDepartmentMemberRequest

| Field | Type | Required |
|---|---|---|
| `userId` | `string(uuid)` | yes |

## CreateDepartmentRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `active` | `boolean` | no |

## CreateDraftEntryRequest

| Field | Type | Required |
|---|---|---|
| `journalId` | `string(uuid)` | yes |
| `reference` | `string` | yes |
| `entryDate` | `string(date-time)` | yes |
| `lines` | `EntryLineRequest[]` | yes |

## CreateEmployeeRequest

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `numCnps` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `dateEmbauche` | `string(date)` | no |
| `departmentCode` | `string` | no |
| `modePaiement` | `string` | no |
| `compteBancaire` | `string` | no |
| `numMobileMoney` | `string` | no |
| `operateurMm` | `string` | no |
| `contractType` | `string` | no |
| `position` | `string` | no |
| `contractDateDebut` | `string(date)` | no |
| `contractDateFin` | `string(date)` | no |
| `salaireBase` | `number` | no |
| `avantagesNature` | `number` | no |
| `periodeEssai` | `integer(int32)` | no |

## CreateEmployeeSkillRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `skillId` | `string(uuid)` | no |
| `niveauActuel` | `integer(int32)` | no |
| `niveauAttendu` | `integer(int32)` | no |
| `dateEvaluation` | `string(date)` | no |

## CreateEntryRequest

| Field | Type | Required |
|---|---|---|
| `journalId` | `string(uuid)` | yes |
| `reference` | `string` | yes |
| `entryDate` | `string(date-time)` | yes |
| `lines` | `EntryLineRequest[]` | yes |

## CreateExchangeRateRequest

| Field | Type | Required |
|---|---|---|
| `sourceCurrency` | `string` | yes |
| `targetCurrency` | `string` | yes |
| `rate` | `number` | yes |
| `rateDate` | `string(date)` | yes |

## CreateExpenseReportRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `periode` | `string` | yes |
| `motif` | `string` | no |
| `missionOrderId` | `string(uuid)` | no |

## CreateFactureFournisseurRequest

| Field | Type | Required |
|---|---|---|
| `numeroFacture` | `string` | no |
| `idFournisseur` | `string(uuid)` | no |
| `nomFournisseur` | `string` | no |
| `adresseFournisseur` | `string` | no |
| `emailFournisseur` | `string` | no |
| `telephoneFournisseur` | `string` | no |
| `lines` | `LineFactureFournisseur[]` | no |
| `montantHT` | `number` | no |
| `montantTVA` | `number` | no |
| `montantTTC` | `number` | no |
| `montantTotal` | `number` | no |
| `modeReglement` | `string` | no |
| `nbreEcheance` | `number` | no |
| `montantRestant` | `number` | no |
| `dateFacture` | `string(date-time)` | no |
| `dateEcheance` | `string(date-time)` | no |
| `statut` | `string` | no |
| `applyVat` | `boolean` | no |
| `devise` | `string` | no |
| `notes` | `string` | no |
| `pdfPath` | `string` | no |
| `createdBy` | `string(uuid)` | no |
| `idBonReception` | `string(uuid)` | no |
| `numeroBonReception` | `string` | no |
| `dateSysteme` | `string(date-time)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |

## CreateFactureRequest

| Field | Type | Required |
|---|---|---|
| `numeroFacture` | `string` | no |
| `dateFacturation` | `string(date-time)` | no |
| `dateEcheance` | `string(date-time)` | no |
| `dateSysteme` | `string(date-time)` | no |
| `type` | `string` | no |
| `etat` | `string` | no |
| `idClient` | `string(uuid)` | no |
| `nomClient` | `string` | no |
| `adresseClient` | `string` | no |
| `emailClient` | `string` | no |
| `telephoneClient` | `string` | no |
| `lignesFacture` | `LigneFactureDto[]` | no |
| `montantHT` | `number` | no |
| `montantTVA` | `number` | no |
| `montantTTC` | `number` | no |
| `montantTotal` | `number` | no |
| `finalAmount` | `number` | no |
| `montantRestant` | `number` | no |
| `applyVat` | `boolean` | no |
| `devise` | `string` | no |
| `tauxChange` | `number` | no |
| `modeReglement` | `string` | no |
| `conditionsPaiement` | `string` | no |
| `nbreEcheance` | `integer(int32)` | no |
| `nosRef` | `string` | no |
| `vosRef` | `string` | no |
| `referenceCommande` | `string` | no |
| `idDevisOrigine` | `string(uuid)` | no |
| `notes` | `string` | no |
| `pdfPath` | `string` | no |
| `envoyeParEmail` | `boolean` | no |
| `dateEnvoiEmail` | `string(date-time)` | no |
| `remiseGlobalePourcentage` | `number` | no |
| `remiseGlobaleMontant` | `number` | no |
| `referalClientId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `createdBy` | `string(uuid)` | no |
| `originType` | `string` | no |
| `sessionId` | `string(uuid)` | no |

## CreateFiscalYearRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |
| `startDate` | `string(date)` | yes |
| `endDate` | `string(date)` | yes |

## CreateFixedAssetRequest

| Field | Type | Required |
|---|---|---|
| `reference` | `string` | yes |
| `label` | `string` | yes |
| `acquisitionCost` | `number` | yes |
| `usefulLifeMonths` | `integer(int32)` | yes |
| `acquiredAt` | `string(date-time)` | no |

## CreateFundRequest

| Field | Type | Required |
|---|---|---|
| `registerId` | `string(uuid)` | yes |
| `cashierId` | `string(uuid)` | yes |
| `amount` | `number` | yes |
| `reason` | `string` | no |

## CreateInventorySessionRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | no |
| `countedQuantity` | `number` | yes |
| `note` | `string` | no |

## CreateInvoiceAccountingRequest

| Field | Type | Required |
|---|---|---|
| `invoiceId` | `string(uuid)` | yes |
| `accountingStatus` | `string` | yes |

## CreateInvoiceLineRequest

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `unitPrice` | `number` | yes |
| `taxRate` | `number` | no |

## CreateInvoiceRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `customerThirdPartyId` | `string(uuid)` | yes |
| `orderId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `invoiceNumber` | `string` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `lines` | `CreateInvoiceLineRequest[]` | no |
| `currency` | `string` | yes |

## CreateInvoiceUploadRequest

| Field | Type | Required |
|---|---|---|
| `filename` | `string` | yes |
| `contentType` | `string` | yes |
| `sizeBytes` | `integer(int64)` | yes |

## CreateJobOfferRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `poste` | `string` | yes |
| `departement` | `string` | no |
| `localisation` | `string` | no |
| `competencesRequises` | `string` | no |
| `dateLimite` | `string(date)` | no |
| `packageSalarial` | `string` | no |

## CreateJournalRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `type` | `string` | yes |

## CreateLedgerRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `type` | `string` | yes |
| `organizationId` | `string(uuid)` | yes |

## CreateLetteringRequest

| Field | Type | Required |
|---|---|---|
| `debitEntryId` | `string(uuid)` | yes |
| `creditEntryId` | `string(uuid)` | yes |
| `matchedAmount` | `number` | yes |

## CreateLookupTableRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `label` | `string` | no |
| `countryCode` | `string` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |
| `entries` | `EntryLine[]` | no |

## CreateMaterialRequestRequest

| Field | Type | Required |
|---|---|---|
| `departmentId` | `string(uuid)` | yes |
| `reasonCode` | `string` | no |
| `reasonText` | `string` | no |
| `expectedReturnAt` | `string(date-time)` | no |
| `items` | `MaterialRequestItemInput[]` | yes |

## CreateMedicalCertificateRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `typeCertificat` | `string` | no |
| `dateEmission` | `string(date)` | no |
| `dateExpiration` | `string(date)` | no |
| `statut` | `string` | no |
| `fichierId` | `string(uuid)` | no |

## CreateMedicalConvocationRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `visitType` | `string` | yes |
| `dateConvocation` | `string(date)` | yes |
| `motif` | `string` | no |

## CreateMedicalVisitRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `visitType` | `string` | no |
| `motif` | `string` | no |
| `dateVisite` | `string(date)` | no |
| `medecin` | `string` | no |
| `resultatAptitude` | `string` | no |
| `restrictions` | `string` | no |
| `prochaineEcheance` | `string(date)` | no |
| `certificatFileId` | `string(uuid)` | no |

## CreateMissionOrderRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `destination` | `string` | yes |
| `objet` | `string` | yes |
| `dateDebut` | `string(date)` | yes |
| `dateFin` | `string(date)` | yes |
| `montantAvance` | `number` | no |
| `centreCout` | `string` | no |

## CreateMovementRequest

| Field | Type | Required |
|---|---|---|
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `accountId` | `string(uuid)` | no |
| `type` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |
| `reference` | `string` | yes |
| `counterpartyActorId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |
| `note` | `string` | no |

## CreateNotificationRequest

| Field | Type | Required |
|---|---|---|
| `channel` | `string` | yes |
| `subject` | `string` | yes |
| `recipient` | `string` | yes |

## CreateOnboardingTaskRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `titre` | `string` | yes |
| `description` | `string` | no |
| `assignedToPartyId` | `string(uuid)` | no |
| `echeance` | `string(date)` | no |

## CreateOperationRequest

| Field | Type | Required |
|---|---|---|
| `operationType` | `string` | yes |
| `reference` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |

## CreateOperationTemplateRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `label` | `string` | yes |
| `operationType` | `string` | yes |
| `defaultLedgerId` | `string(uuid)` | yes |
| `mainAccountId` | `string(uuid)` | yes |
| `staticMainAccount` | `boolean` | no |
| `mainAccountSense` | `string` | yes |
| `mainAmountType` | `string` | yes |
| `customerCreditCeiling` | `number` | no |
| `counterparts` | `CounterpartRequest[]` | no |

## CreateOrganizationRequest

| Field | Type | Required |
|---|---|---|
| `businessActorId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `service` | `string` | yes |
| `isIndividualBusiness` | `boolean` | no |
| `email` | `string(email)` | no |
| `shortName` | `string` | yes |
| `longName` | `string` | yes |
| `description` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `websiteUrl` | `string` | no |
| `socialNetwork` | `string` | no |
| `socialLinks` | `SocialLink[]` | no |
| `businessRegistrationNumber` | `string` | no |
| `taxNumber` | `string` | no |
| `capitalShare` | `number` | no |
| `ceoName` | `string` | no |
| `yearFounded` | `integer(int32)` | no |
| `keywords` | `string[]` | no |
| `numberOfEmployees` | `integer(int32)` | no |
| `legalForm` | `string` | no |
| `isActive` | `boolean` | no |
| `status` | `string` | no |

## CreatePayElementRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `label` | `string` | no |
| `category` | `string` | no |
| `method` | `string` | no |
| `baseReference` | `string` | no |
| `rate` | `number` | no |
| `ceiling` | `number` | no |
| `floor` | `number` | no |
| `exemptionThreshold` | `number` | no |
| `flatAmount` | `number` | no |
| `bracketTableCode` | `string` | no |
| `lookupTableCode` | `string` | no |
| `taxable` | `boolean` | no |
| `socialContributable` | `boolean` | no |
| `countryCode` | `string` | no |
| `displayOrder` | `integer(int32)` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |

## CreatePaymentRequest

| Field | Type | Required |
|---|---|---|
| `billingDocumentId` | `string(uuid)` | no |
| `invoiceId` | `string(uuid)` | no |
| `supplierInvoiceId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |
| `reference` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |
| `paidAt` | `string(date-time)` | no |

## CreatePeriodRequest

| Field | Type | Required |
|---|---|---|
| `fiscalYearId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `startDate` | `string(date)` | yes |
| `endDate` | `string(date)` | yes |

## CreatePhysicalSpaceRequest

| Field | Type | Required |
|---|---|---|
| `parentSpaceId` | `string(uuid)` | no |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `spaceType` | `string` | yes |
| `description` | `string` | no |
| `levelNumber` | `integer(int32)` | no |
| `capacity` | `integer(int32)` | no |
| `active` | `boolean` | no |

## CreatePlanAccountRequest

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | yes |
| `label` | `string` | yes |
| `accountClass` | `string` | yes |

## CreatePointOfInterestRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `name` | `string` | yes |
| `poiType` | `string` | yes |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |

## CreatePointingRequest

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | yes |
| `entryId` | `string(uuid)` | yes |
| `notes` | `string` | yes |

## CreateProductionOrderRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `bomId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | yes |
| `plannedQuantity` | `number` | yes |

## CreateProposedActivityRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `name` | `string` | yes |
| `rate` | `number` | no |
| `description` | `string` | no |

## CreateRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `beneficiary` | `string` | no |
| `reference` | `string` | no |
| `totalAmount` | `number` | no |
| `monthlyAmount` | `number` | no |

## CreateReviewRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `evaluateurPartyId` | `string(uuid)` | no |
| `evaluateurDisplayName` | `string` | no |
| `periode` | `string` | yes |

## CreateRhKpiSnapshotRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `effectifTotal` | `integer(int32)` | no |
| `effectifActif` | `integer(int32)` | no |
| `tauxTurnover` | `number` | no |
| `tauxAbsenteisme` | `number` | no |
| `masseSalariale` | `number` | no |
| `couvertureCompetences` | `number` | no |

## CreateRoleRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |

## CreateSalesOrderLineRequest

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `unitPrice` | `number` | yes |

## CreateSalesOrderRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `salesAgentThirdPartyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `orderNumber` | `string` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `currency` | `string` | yes |
| `lines` | `CreateSalesOrderLineRequest[]` | no |

## CreateSalesPointRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | no |
| `salesPointName` | `string` | yes |
| `status` | `string` | no |
| `currency` | `string` | no |

## CreateSellerRequest

| Field | Type | Required |
|---|---|---|
| `username` | `string` | yes |
| `email` | `string(email)` | yes |
| `firstName` | `string` | yes |
| `lastName` | `string` | yes |
| `role` | `string` | no |
| `agency` | `string` | no |
| `salePoint` | `string` | no |
| `permissions` | `string[]` | no |
| `permittedSaleSizes` | `string[]` | no |
| `organizationId` | `string(uuid)` | yes |
| `organizationName` | `string` | no |
| `organizationLogoUri` | `string` | no |
| `organizationEmail` | `string` | no |
| `taxNumber` | `string` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyEmail` | `string` | no |
| `agencyPhone` | `string` | no |
| `agencyCity` | `string` | no |
| `agencyAddress` | `string` | no |
| `salesPointId` | `string(uuid)` | no |
| `salesPointAddress` | `string` | no |

## CreateSellerResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `username` | `string` | no |
| `role` | `string` | no |

## CreateSessionRequest

| Field | Type | Required |
|---|---|---|
| `registerId` | `string(uuid)` | yes |
| `cashierId` | `string(uuid)` | yes |
| `openingAmount` | `number` | yes |
| `currency` | `string` | yes |

## CreateSkillRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `categorie` | `string` | no |
| `description` | `string` | no |

## CreateSocialDeclarationRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `type` | `string` | yes |
| `periode` | `string` | yes |
| `format` | `string` | yes |

## CreateSpecRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `siteId` | `string(uuid)` | no |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `specificationType` | `string` | yes |
| `standardBatchSize` | `number` | yes |
| `batchUomId` | `string(uuid)` | yes |
| `bomId` | `string(uuid)` | no |

## CreateStatementLineRequest

| Field | Type | Required |
|---|---|---|
| `statementId` | `string(uuid)` | yes |
| `reference` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |
| `direction` | `string` | yes |

## CreateStockMovementPostingRequest

| Field | Type | Required |
|---|---|---|
| `movementReference` | `string` | yes |
| `movementType` | `string` | yes |
| `valuationAmount` | `number` | yes |
| `currency` | `string` | yes |

## CreateTaxBracketTableRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `label` | `string` | no |
| `countryCode` | `string` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |
| `brackets` | `BracketLine[]` | no |

## CreateTaxDeclarationRequest

| Field | Type | Required |
|---|---|---|
| `taxType` | `string` | yes |
| `periodLabel` | `string` | yes |
| `rate` | `number` | yes |

## CreateTaxDefinitionRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `rate` | `number` | yes |

## CreateThirdPartyRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `partyType` | `string` | yes |
| `partyId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `roles` | `string[]` | yes |
| `accountingAccount` | `string` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `enabled` | `boolean` | no |
| `prospect` | `boolean` | no |
| `type` | `string` | no |
| `legalForm` | `string` | no |
| `uniqueIdentificationNumber` | `string` | no |
| `tradeRegistrationNumber` | `string` | no |
| `acronym` | `string` | no |
| `longName` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `accountingAccountNumbers` | `string[]` | no |
| `authorizedPaymentMethods` | `string[]` | no |
| `authorizedCreditLimit` | `number` | no |
| `maxDiscountRate` | `number` | no |
| `vatSubject` | `boolean` | no |
| `operationsBalance` | `number` | no |
| `openingBalance` | `number` | no |
| `payTermNumber` | `integer(int32)` | no |
| `payTermType` | `string` | no |
| `thirdPartyFamily` | `string` | no |
| `classification` | `string` | no |
| `taxNumber` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `salesAgentProfile` | `SalesAgentProfileRequest` | no |
| `website` | `string` | no |
| `notes` | `string` | no |
| `vatNumber` | `string` | no |
| `businessSector` | `string` | no |
| `companySize` | `string` | no |
| `preferredChannel` | `string` | no |
| `fax` | `string` | no |
| `contact` | `string` | no |

## CreateTimesheetRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `periode` | `string` | yes |
| `heuresNormales` | `number` | no |
| `heuresSupplementaires` | `number` | no |
| `heuresNuit` | `number` | no |
| `heuresWeekend` | `number` | no |
| `absencesNonJustifiees` | `number` | no |

## CreateTrainingBudgetRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `annee` | `integer(int32)` | no |
| `montantAlloue` | `number` | no |

## CreateTransactionTypeRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `inbound` | `boolean` | no |

## CreateUomRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `symbol` | `string` | no |
| `dimension` | `string` | yes |
| `baseFactor` | `number` | no |

## CreateWalletRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `label` | `string` | no |

## CreateWarehouseTransferRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `sourceAgencyId` | `string(uuid)` | yes |
| `targetAgencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | no |
| `quantity` | `number` | yes |

## CreateWorkflowRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | yes |
| `payload` | `?` | no |

## CreatedResponse

| Field | Type | Required |
|---|---|---|
| `session` | `SessionResponse` | no |
| `checkoutUrl` | `string` | no |

## CrmAction

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `entityId` | `string(uuid)` | no |
| `entityType` | `string` | no |
| `type` | `string` | no |
| `title` | `string` | no |
| `content` | `string` | no |
| `scheduledDate` | `string(date-time)` | no |
| `status` | `string` | no |
| `effect` | `string` | no |
| `notificationMethod` | `string` | no |
| `assignedUserId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `completedAt` | `string(date-time)` | no |

## CsvColumnSpec

| Field | Type | Required |
|---|---|---|
| `header` | `string` | no |
| `required` | `boolean` | no |
| `example` | `string` | no |
| `acceptedValues` | `string[]` | no |

## CsvImportReport

| Field | Type | Required |
|---|---|---|
| `total` | `integer(int32)` | no |
| `created` | `integer(int32)` | no |
| `updated` | `integer(int32)` | no |
| `errors` | `CsvRowError[]` | no |

## CsvImportRequest

| Field | Type | Required |
|---|---|---|
| `csv` | `string` | yes |

## CsvRowError

| Field | Type | Required |
|---|---|---|
| `line` | `integer(int32)` | no |
| `matricule` | `string` | no |
| `message` | `string` | no |

## CsvTemplateResponse

| Field | Type | Required |
|---|---|---|
| `csv` | `string` | no |
| `columns` | `CsvColumnSpec[]` | no |

## Currency

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `symbol` | `string` | no |
| `active` | `boolean` | no |

## CurrencyTotals

| Field | Type | Required |
|---|---|---|
| `currency` | `string` | no |
| `validatedCredits` | `number` | no |
| `validatedDebits` | `number` | no |

## CurrencyView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `symbol` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## CustodyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `parcelId` | `string(uuid)` | no |
| `fromParty` | `string` | no |
| `toParty` | `string` | no |
| `photoFileId` | `string(uuid)` | no |
| `proofKind` | `string` | no |

## CustomerStats

| Field | Type | Required |
|---|---|---|
| `segment` | `string` | no |
| `ohadaType` | `string` | no |
| `vatSubject` | `boolean` | no |
| `retailSale` | `boolean` | no |
| `wholesale` | `boolean` | no |
| `superWholesale` | `boolean` | no |
| `semiWholesale` | `boolean` | no |

## DataBuffer

Type: `object`

## DataSourceMode

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `label` | `string` | no |
| `description` | `string` | no |

## DataSourceRequest

| Field | Type | Required |
|---|---|---|
| `source` | `string` | no |

## DataSourceResponse

| Field | Type | Required |
|---|---|---|
| `source` | `string` | no |

## DayOrderResponse

| Field | Type | Required |
|---|---|---|
| `order` | `ProductionOrderResponse` | no |
| `stepId` | `string(uuid)` | no |
| `stepLabel` | `string` | no |
| `plannedStart` | `string(date-time)` | no |
| `plannedEnd` | `string(date-time)` | no |
| `resourceId` | `string(uuid)` | no |
| `blocks` | `Block[]` | no |

## DeactivateAccountRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |
| `reason` | `string` | no |

## DeactivateRequest

| Field | Type | Required |
|---|---|---|
| `departureDate` | `string(date)` | no |

## DecisionRequest

| Field | Type | Required |
|---|---|---|
| `decision` | `string` | yes |

## DecisionResponse

| Field | Type | Required |
|---|---|---|
| `outcome` | `string` | no |
| `refundAmount` | `number` | no |
| `chargedParty` | `string` | no |
| `motivation` | `string` | no |
| `decidedBy` | `string(uuid)` | no |
| `decidedAt` | `string(date-time)` | no |
| `compensationAmount` | `number` | no |

## DeclarationResponse

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `periode` | `string` | no |
| `employeeCount` | `integer(int32)` | no |
| `totalGrossBase` | `number` | no |
| `totalEmployee` | `number` | no |
| `totalEmployer` | `number` | no |
| `grandTotal` | `number` | no |
| `items` | `LineResponse[]` | no |

## DeclareSolutionPermissionsRequest

| Field | Type | Required |
|---|---|---|
| `solutionCode` | `string` | yes |
| `permissions` | `PermissionDeclaration[]` | yes |

## DeclaredAccessServices

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `serviceCodes` | `string[]` | no |
| `status` | `string` | no |

## DeclineMissionOrderRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | yes |

## DefaultRole

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `permissions` | `string[]` | no |

## DefineCharacteristicRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `label` | `string` | yes |
| `kind` | `string` | yes |
| `unit` | `string` | no |
| `minimum` | `number` | no |
| `maximum` | `number` | no |
| `required` | `boolean` | no |

## DefineConversionRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `fromUomId` | `string(uuid)` | yes |
| `toUomId` | `string(uuid)` | yes |
| `factor` | `number` | yes |
| `validFrom` | `string(date-time)` | no |
| `reason` | `string` | yes |

## DefineProductRequest

| Field | Type | Required |
|---|---|---|
| `globalCode` | `string` | yes |
| `name` | `string` | yes |
| `nature` | `string` | yes |
| `articleKind` | `string` | no |
| `defaultUomId` | `string(uuid)` | yes |
| `shortDescription` | `string` | no |

## DeleteAssignmentRequest

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | yes |

## DeleteOwnedSpaceRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |
| `confirmation` | `string` | yes |
| `reason` | `string` | no |

## DeletionChallengeResponse

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## DeletionRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `code` | `string` | no |
| `reason` | `string` | no |

## DeletionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `status` | `string` | no |
| `requestedAt` | `string(date-time)` | no |
| `scheduledFor` | `string(date-time)` | no |

## DeliveryQuote

| Field | Type | Required |
|---|---|---|
| `goodsAmount` | `number` | no |
| `baseAmount` | `number` | no |
| `distanceAmount` | `number` | no |
| `weightAmount` | `number` | no |
| `volumeAmount` | `number` | no |
| `urgencyAmount` | `number` | no |
| `supplementAmount` | `number` | no |
| `deliveryFee` | `number` | no |
| `currency` | `string` | no |
| `goodsCommissionBps` | `integer(int32)` | no |
| `deliveryCommissionBps` | `integer(int32)` | no |

## DeliveryRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `deliveryType` | `string` | yes |
| `serviceAreaWkt` | `string` | no |

## DeliveryResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `status` | `string` | no |
| `salesOrderId` | `string(uuid)` | no |
| `missionId` | `string(uuid)` | no |
| `escrowId` | `string(uuid)` | no |
| `cashCollectionId` | `string(uuid)` | no |
| `quote` | `DeliveryQuote` | no |
| `trackingToken` | `string` | no |
| `paymentScope` | `string` | no |
| `payerActorId` | `string(uuid)` | no |
| `payerWalletId` | `string(uuid)` | no |
| `paymentLinkExpiresAt` | `string(date-time)` | no |

## DeliveryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `deliveryType` | `string` | no |
| `status` | `string` | no |

## DemandProfile

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `version` | `integer(int32)` | no |
| `perDay` | `number` | no |
| `validFrom` | `string(date)` | no |
| `validTo` | `string(date)` | no |
| `workingDays` | `integer(int32)` | no |
| `source` | `string` | no |
| `note` | `string` | no |
| `createdBy` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |

## DemandeResponse

| Field | Type | Required |
|---|---|---|
| `sessionId` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `browserLabel` | `string` | no |
| `browserIp` | `string` | no |
| `phoneIp` | `string` | no |
| `memeAdresse` | `boolean` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## DenominationView

| Field | Type | Required |
|---|---|---|
| `currency` | `string` | no |
| `value` | `number` | no |
| `quantity` | `integer(int32)` | no |

## DepartmentMemberResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `departmentId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `updatedAt` | `string(date-time)` | no |

## DepartmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `active` | `boolean` | no |
| `updatedAt` | `string(date-time)` | no |

## DependentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `dateNaissance` | `string(date)` | no |
| `lienParente` | `string` | no |
| `certificatFileId` | `string(uuid)` | no |

## DepreciateFixedAssetRequest

| Field | Type | Required |
|---|---|---|
| `months` | `integer(int32)` | yes |

## DeriveBomRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | no |
| `outputProductId` | `string(uuid)` | no |
| `outputQuantity` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `components` | `BomComponentRequest[]` | no |
| `outputs` | `BomOutputRequest[]` | no |
| `batchPolicy` | `BatchPolicyRequest` | no |

## DescribeProductRequest

| Field | Type | Required |
|---|---|---|
| `shortDescription` | `string` | no |

## DeviceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `label` | `string` | no |
| `platform` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `lastSeenAt` | `string(date-time)` | no |

## Difference

| Field | Type | Required |
|---|---|---|
| `key` | `string` | no |
| `productId` | `string(uuid)` | no |
| `base` | `?` | no |
| `child` | `?` | no |
| `parent` | `?` | no |
| `outcome` | `string` | no |

## DigitalDetailsRequest

| Field | Type | Required |
|---|---|---|
| `fileFormat` | `string` | yes |
| `currentVersion` | `string` | yes |
| `fileSizeBytes` | `integer(int64)` | no |
| `checksumAlgorithm` | `string` | no |
| `checksum` | `string` | no |
| `downloadLimit` | `integer(int32)` | no |
| `streamingAllowed` | `boolean` | no |
| `offlineUseAllowed` | `boolean` | no |
| `platformRequirements` | `string` | no |

## DigitalProductDetails

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `fileFormat` | `string` | no |
| `currentVersion` | `string` | no |
| `fileSizeBytes` | `integer(int64)` | no |
| `checksumAlgorithm` | `string` | no |
| `checksum` | `string` | no |
| `downloadLimit` | `integer(int32)` | no |
| `streamingAllowed` | `boolean` | no |
| `offlineUseAllowed` | `boolean` | no |
| `platformRequirements` | `string` | no |

## DisableMfaRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## DiscoverLoginContextsResponse

| Field | Type | Required |
|---|---|---|
| `selectionToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `contexts` | `DiscoveredLoginContextResponse[]` | no |

## DiscoverSignUpContextsRequest

| Field | Type | Required |
|---|---|---|
| `organizationCode` | `string` | yes |

## DiscoverSignUpContextsResponse

| Field | Type | Required |
|---|---|---|
| `selectionToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `contexts` | `SelectableSignUpContextResponse[]` | no |

## DiscoveredLoginContextResponse

| Field | Type | Required |
|---|---|---|
| `contextId` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `label` | `string` | no |
| `kind` | `string` | no |
| `organizations` | `UserOrganizationAccessResponse[]` | no |

## DiscussionGroup

| Field | Type | Required |
|---|---|---|
| `groupId` | `string(uuid)` | no |
| `creatorName` | `string` | no |
| `creatorId` | `string(uuid)` | no |
| `name` | `string` | no |
| `type` | `string` | no |
| `description` | `string` | no |
| `members` | `string(uuid)[]` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `deletedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `parentCommunityId` | `string(uuid)` | no |

## DisputeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `escrowId` | `string(uuid)` | no |
| `escrowFrozen` | `boolean` | no |
| `reason` | `string` | no |
| `description` | `string` | no |
| `claimedAmount` | `number` | no |
| `openedBy` | `string(uuid)` | no |
| `openerRole` | `string` | no |
| `status` | `string` | no |
| `escalatedFrom` | `string` | no |
| `assignedAgentId` | `string(uuid)` | no |
| `appealed` | `boolean` | no |
| `dueAt` | `string(date-time)` | no |
| `decision` | `DecisionResponse` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |

## DocumentAnalysisResponse

| Field | Type | Required |
|---|---|---|
| `documentType` | `string` | yes |
| `documentNumber` | `string` | no |
| `issuingCountry` | `string` | yes |
| `holderName` | `string` | yes |
| `dateOfBirth` | `string(date)` | no |
| `issueDate` | `string(date)` | no |
| `expirationDate` | `string(date)` | no |
| `isValid` | `boolean` | yes |
| `validationMessage` | `string` | no |
| `confidenceScore` | `number(double)` | no |
| `hasUncertainty` | `boolean` | no |
| `additionalFields` | `object` | no |
| `rawExtractedText` | `string` | no |

## DocumentChecklist

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `complete` | `boolean` | no |
| `items` | `ChecklistItem[]` | no |

## DocumentDto

| Field | Type | Required |
|---|---|---|
| `kind` | `string` | no |
| `fileId` | `string(uuid)` | no |
| `number` | `string` | no |
| `expiresOn` | `string(date)` | no |

## DocumentGovernanceOverview

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `policyCount` | `integer(int32)` | no |
| `documentCount` | `integer(int32)` | no |
| `approvalRequiredPolicyCount` | `integer(int64)` | no |
| `approvedDocuments` | `integer(int64)` | no |
| `rejectedDocuments` | `integer(int64)` | no |
| `expiredDocuments` | `integer(int64)` | no |
| `pendingDocuments` | `integer(int64)` | no |

## DocumentGovernanceOverviewSnapshot

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `policyCount` | `integer(int32)` | no |
| `documentCount` | `integer(int32)` | no |
| `approvalRequiredPolicyCount` | `integer(int64)` | no |
| `approvedDocuments` | `integer(int64)` | no |
| `rejectedDocuments` | `integer(int64)` | no |
| `expiredDocuments` | `integer(int64)` | no |
| `pendingDocuments` | `integer(int64)` | no |

## DocumentHubOverview

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `totalDocuments` | `integer(int32)` | no |
| `countsByTargetType` | `object` | no |
| `countsByCategory` | `object` | no |

## DocumentHubOverviewSnapshot

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `totalDocuments` | `integer(int32)` | no |
| `countsByTargetType` | `object` | no |
| `countsByCategory` | `object` | no |

## DocumentLinkView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `fileId` | `string(uuid)` | no |
| `fileName` | `string` | no |
| `contentType` | `string` | no |
| `fileSize` | `integer(int64)` | no |
| `documentCategory` | `string` | no |
| `label` | `string` | no |
| `attachedByUserId` | `string(uuid)` | no |
| `attachedAt` | `string(date-time)` | no |

## DocumentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `fileId` | `string(uuid)` | no |
| `fileName` | `string` | no |
| `algorithm` | `string` | no |
| `contentHashHex` | `string` | no |
| `verificationCode` | `string` | no |
| `keyId` | `string` | no |
| `signedAt` | `string(date-time)` | no |

## DocumentReviewResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `documentLinkId` | `string(uuid)` | no |
| `reviewerUserId` | `string(uuid)` | no |
| `reviewStatus` | `string` | no |
| `reviewedAt` | `string(date-time)` | no |
| `expiresAt` | `string(date-time)` | no |
| `notes` | `string` | no |

## DocumentSequenceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `documentType` | `string` | no |
| `prefix` | `string` | no |
| `suffix` | `string` | no |
| `paddingWidth` | `integer(int32)` | no |
| `nextNumber` | `integer(int64)` | no |

## DocumentSequenceSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `documentType` | `string` | no |
| `prefix` | `string` | no |
| `suffix` | `string` | no |
| `paddingWidth` | `integer(int32)` | no |
| `nextNumber` | `integer(int64)` | no |

## DocumentStatusView

| Field | Type | Required |
|---|---|---|
| `documentLinkId` | `string(uuid)` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `documentCategory` | `string` | no |
| `mandatory` | `boolean` | no |
| `approvalRequired` | `boolean` | no |
| `reviewStatus` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## DocumentVerification

| Field | Type | Required |
|---|---|---|
| `valid` | `boolean` | no |
| `verificationCode` | `string` | no |
| `contentHashHex` | `string` | no |
| `algorithm` | `string` | no |
| `signedAt` | `string(date-time)` | no |

## DraftEntryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `journalId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `entryDate` | `string(date-time)` | no |
| `lines` | `EntryLineView[]` | no |
| `createdAt` | `string(date-time)` | no |
| `postedAt` | `string(date-time)` | no |

## EditorApplication

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `applicantEmail` | `string` | no |
| `applicantName` | `string` | no |
| `domains` | `string[]` | no |
| `proofUrl` | `string` | no |
| `motivation` | `string` | no |
| `status` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `decidedAt` | `string(date-time)` | no |
| `decidedBy` | `string(uuid)` | no |

## EditorApplicationCreateDTO

| Field | Type | Required |
|---|---|---|
| `domains` | `string[]` | no |
| `proofUrl` | `string` | no |
| `motivation` | `string` | no |
| `applicantEmail` | `string` | no |
| `applicantName` | `string` | no |

## EditorApplicationStatusDTO

| Field | Type | Required |
|---|---|---|
| `status` | `string` | no |

## EditorMediaResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `url` | `string` | no |

## EmailRequestDto

| Field | Type | Required |
|---|---|---|
| `emailDestinataire` | `string(email)` | yes |
| `sujet` | `string` | yes |
| `contenuEmail` | `string` | yes |

## EmergencyContactResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `relation` | `string` | no |
| `telephone` | `string` | no |
| `email` | `string` | no |
| `priorite` | `integer(int32)` | no |

## EmployeeMembershipResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `email` | `string` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyName` | `string` | no |
| `roleId` | `string(uuid)` | no |
| `roleName` | `string` | no |
| `status` | `string` | no |
| `jobTitle` | `string` | no |
| `department` | `string` | no |
| `phoneNumber` | `string` | no |
| `employmentType` | `string` | no |
| `matricule` | `string` | no |
| `joinedAt` | `string(date-time)` | no |

## EmployeeProfileResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `matricule` | `string` | no |
| `numCnps` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `dateEmbauche` | `string(date)` | no |
| `status` | `string` | no |
| `departmentCode` | `string` | no |
| `modePaiement` | `string` | no |
| `compteBancaire` | `string` | no |
| `numMobileMoney` | `string` | no |
| `operateurMm` | `string` | no |
| `actorDisplayName` | `string` | no |
| `actorFirstName` | `string` | no |
| `actorLastName` | `string` | no |
| `actorEmail` | `string` | no |
| `actorPhoneNumber` | `string` | no |
| `actorGender` | `string` | no |
| `actorNationality` | `string` | no |
| `actorBirthDate` | `string(date)` | no |
| `actorPhotoUri` | `string` | no |
| `managerDisplayName` | `string` | no |
| `photoFileId` | `string(uuid)` | no |

## EmployeeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `matricule` | `string` | no |
| `numCnps` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `dateEmbauche` | `string(date)` | no |
| `status` | `string` | no |
| `departmentCode` | `string` | no |
| `modePaiement` | `string` | no |
| `compteBancaire` | `string` | no |
| `numMobileMoney` | `string` | no |
| `operateurMm` | `string` | no |
| `actorDisplayName` | `string` | no |
| `photoFileId` | `string(uuid)` | no |

## EmployeeSkillResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `skillId` | `string(uuid)` | no |
| `niveauActuel` | `integer(int32)` | no |
| `niveauAttendu` | `integer(int32)` | no |
| `dateEvaluation` | `string(date)` | no |

## EnableMfaRequest

| Field | Type | Required |
|---|---|---|
| `channel` | `string` | yes |

## EnrollRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |

## EnrollmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `trainingId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `status` | `string` | no |
| `noteEvaluation` | `number` | no |
| `attestationFileId` | `string(uuid)` | no |

## EnsureActorFinancialProfileRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `role` | `string` | yes |
| `referenceCode` | `string` | no |
| `displayName` | `string` | no |

## EntitlementRequest

| Field | Type | Required |
|---|---|---|
| `ownerId` | `string(uuid)` | yes |
| `intangibleProductId` | `string(uuid)` | yes |
| `licensePolicyId` | `string(uuid)` | no |
| `validUntil` | `string(date-time)` | no |

## EntitlementView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `ownerId` | `string(uuid)` | no |
| `intangibleProductId` | `string(uuid)` | no |
| `status` | `string` | no |

## EntityStats

| Field | Type | Required |
|---|---|---|
| `entityId` | `string(uuid)` | no |
| `entityType` | `string` | no |
| `totalLikes` | `integer(int32)` | no |
| `totalDislikes` | `integer(int32)` | no |
| `likedUsers` | `string(uuid)[]` | no |
| `dislikedUsers` | `string(uuid)[]` | no |
| `tenantId` | `string(uuid)` | no |

## Entry

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `occurredAt` | `string(date-time)` | no |
| `actor` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `action` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `subject` | `string` | no |
| `productId` | `string(uuid)` | no |
| `quantityBefore` | `number` | no |
| `quantityAfter` | `number` | no |
| `reason` | `string` | no |

## EntryLine

| Field | Type | Required |
|---|---|---|
| `ordre` | `integer(int32)` | no |
| `lowerBound` | `number` | no |
| `upperBound` | `number` | no |
| `amount` | `number` | no |

## EntryLineRequest

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | yes |
| `debit` | `number` | yes |
| `credit` | `number` | yes |
| `label` | `string` | yes |

## EntryLineView

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | no |
| `debit` | `number` | no |
| `credit` | `number` | no |
| `label` | `string` | no |

## EntryRequest

| Field | Type | Required |
|---|---|---|
| `sectionId` | `string(uuid)` | no |
| `productOfferingId` | `string(uuid)` | yes |
| `displayOrder` | `integer(int32)` | no |

## EntryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productOfferingId` | `string(uuid)` | no |
| `displayOrder` | `integer(int32)` | no |
| `publicationStatus` | `string` | no |

## EscrowHoldRequest

| Field | Type | Required |
|---|---|---|
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `payerWalletId` | `string(uuid)` | no |
| `currency` | `string` | no |
| `shares` | `ShareDto[]` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |
| `orderId` | `string(uuid)` | no |

## EscrowResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `payerWalletId` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `refundedAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `statusReason` | `string` | no |
| `shares` | `ShareDto[]` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `settledAt` | `string(date-time)` | no |

## EtapeBloquee

| Field | Type | Required |
|---|---|---|
| `stepId` | `string(uuid)` | no |
| `label` | `string` | no |
| `productId` | `string(uuid)` | no |
| `required` | `number` | no |
| `available` | `number` | no |

## EtatDesManques

| Field | Type | Required |
|---|---|---|
| `blockedSteps` | `EtapeBloquee[]` | no |
| `toFinish` | `Manque[]` | no |

## EtatResponse

| Field | Type | Required |
|---|---|---|
| `status` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## EvaluateObjectiveRequest

| Field | Type | Required |
|---|---|---|
| `noteAtteinte` | `number` | yes |
| `commentaire` | `string` | no |

## EvidenceRequest

| Field | Type | Required |
|---|---|---|
| `kind` | `string` | no |
| `fileId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `description` | `string` | no |
| `sha256` | `string` | no |

## EvidenceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `submittedBy` | `string(uuid)` | no |
| `submitterRole` | `string` | no |
| `kind` | `string` | no |
| `fileId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `description` | `string` | no |
| `sha256` | `string` | no |
| `system` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## ExchangeRate

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceCurrencyId` | `string(uuid)` | no |
| `targetCurrencyId` | `string(uuid)` | no |
| `rate` | `number` | no |
| `effectiveDate` | `string(date-time)` | no |

## ExchangeRateView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceCurrency` | `string` | no |
| `targetCurrency` | `string` | no |
| `rate` | `number` | no |
| `rateDate` | `string(date)` | no |
| `createdAt` | `string(date-time)` | no |

## ExecutionView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `serviceId` | `string(uuid)` | no |
| `executionNumber` | `string` | no |
| `quantity` | `number` | no |
| `status` | `string` | no |

## ExecutiveSummaryDto

| Field | Type | Required |
|---|---|---|
| `bilan` | `ExecutiveSummaryItemDto[]` | no |
| `compteResultat` | `ExecutiveSummaryItemDto[]` | no |
| `fluxTresorerie` | `ExecutiveSummaryItemDto[]` | no |

## ExecutiveSummaryItemDto

| Field | Type | Required |
|---|---|---|
| `section` | `string` | no |
| `total` | `number` | no |
| `description` | `string` | no |

## ExpectedOutput

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `role` | `string` | no |
| `quantity` | `number` | no |
| `qualityRequired` | `boolean` | no |

## ExpenseLineResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `expenseReportId` | `string(uuid)` | no |
| `description` | `string` | no |
| `montant` | `number` | no |
| `categorie` | `string` | no |
| `justificatifFileId` | `string(uuid)` | no |

## ExpenseReportResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `totalMontant` | `number` | no |
| `motif` | `string` | no |
| `status` | `string` | no |
| `missionOrderId` | `string(uuid)` | no |

## FacilityRequest

| Field | Type | Required |
|---|---|---|
| `facilityType` | `string` | yes |

## FactureFournisseurResponse

| Field | Type | Required |
|---|---|---|
| `idFactureFournisseur` | `string(uuid)` | no |
| `numeroFacture` | `string` | no |
| `idFournisseur` | `string(uuid)` | no |
| `nomFournisseur` | `string` | no |
| `adresseFournisseur` | `string` | no |
| `emailFournisseur` | `string` | no |
| `telephoneFournisseur` | `string` | no |
| `lines` | `LineFactureFournisseur[]` | no |
| `montantHT` | `number` | no |
| `montantTVA` | `number` | no |
| `montantTTC` | `number` | no |
| `montantTotal` | `number` | no |
| `modeReglement` | `string` | no |
| `nbreEcheance` | `number` | no |
| `montantRestant` | `number` | no |
| `dateFacture` | `string(date-time)` | no |
| `dateEcheance` | `string(date-time)` | no |
| `statut` | `string` | no |
| `applyVat` | `boolean` | no |
| `devise` | `string` | no |
| `notes` | `string` | no |
| `pdfPath` | `string` | no |
| `createdBy` | `string(uuid)` | no |
| `idBonReception` | `string(uuid)` | no |
| `numeroBonReception` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `dateSysteme` | `string(date-time)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |

## FactureResponse

| Field | Type | Required |
|---|---|---|
| `idFacture` | `string(uuid)` | no |
| `numeroFacture` | `string` | no |
| `dateFacturation` | `string(date-time)` | no |
| `dateEcheance` | `string(date-time)` | no |
| `dateSysteme` | `string(date-time)` | no |
| `type` | `string` | no |
| `etat` | `string` | no |
| `idClient` | `string(uuid)` | no |
| `nomClient` | `string` | no |
| `adresseClient` | `string` | no |
| `emailClient` | `string` | no |
| `telephoneClient` | `string` | no |
| `lignesFacture` | `LigneFactureDto[]` | no |
| `montantHT` | `number` | no |
| `montantTVA` | `number` | no |
| `montantTTC` | `number` | no |
| `montantTotal` | `number` | no |
| `montantRestant` | `number` | no |
| `finalAmount` | `number` | no |
| `applyVat` | `boolean` | no |
| `devise` | `string` | no |
| `tauxChange` | `number` | no |
| `modeReglement` | `string` | no |
| `conditionsPaiement` | `string` | no |
| `nbreEcheance` | `integer(int32)` | no |
| `nosRef` | `string` | no |
| `vosRef` | `string` | no |
| `referenceCommande` | `string` | no |
| `idDevisOrigine` | `string` | no |
| `notes` | `string` | no |
| `pdfPath` | `string` | no |
| `envoyeParEmail` | `boolean` | no |
| `dateEnvoiEmail` | `string(date-time)` | no |
| `remiseGlobalePourcentage` | `number` | no |
| `remiseGlobaleMontant` | `number` | no |
| `referalClientId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `originType` | `string` | no |
| `sessionId` | `string(uuid)` | no |
| `createdBy` | `string(uuid)` | no |
| `validatedBy` | `string(uuid)` | no |
| `validatedAt` | `string(date-time)` | no |
| `version` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## FamilyRequest

| Field | Type | Required |
|---|---|---|
| `family` | `string` | no |

## Favorite

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `entityId` | `string(uuid)` | no |
| `contentType` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |

## FeedItemDTO

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `contentType` | `string` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `domain` | `string` | no |
| `freeTags` | `string[]` | no |
| `publishedAt` | `string(date-time)` | no |

## FieldStatus

| Field | Type | Required |
|---|---|---|
| `reviewId` | `string(uuid)` | no |
| `key` | `string` | no |
| `label` | `string` | no |
| `required` | `boolean` | no |
| `value` | `string` | no |
| `status` | `string` | no |
| `reason` | `string` | no |

## FinalSettlementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `departureDate` | `string(date)` | no |
| `reason` | `string` | no |
| `currency` | `string` | no |
| `seniorityYears` | `integer(int32)` | no |
| `proratedSalary` | `number` | no |
| `leaveCompensation` | `number` | no |
| `noticeIndemnity` | `number` | no |
| `severanceIndemnity` | `number` | no |
| `gratification` | `number` | no |
| `grossSettlement` | `number` | no |
| `loanDeducted` | `number` | no |
| `netSettlement` | `number` | no |
| `status` | `string` | no |

## FiscalYearResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `status` | `string` | no |
| `organizationId` | `string(uuid)` | no |

## FiscalYearView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `label` | `string` | no |
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |

## FixedAsset

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `designation` | `string` | no |
| `acquisitionDate` | `string(date-time)` | no |
| `acquisitionValue` | `number` | no |
| `depreciationType` | `string` | no |
| `lifeSpanYears` | `integer(int32)` | no |
| `assetAccount` | `string` | no |
| `depreciationAccount` | `string` | no |
| `expenseAccount` | `string` | no |
| `status` | `string` | no |

## FixedAssetView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `label` | `string` | no |
| `acquisitionCost` | `number` | no |
| `usefulLifeMonths` | `integer(int32)` | no |
| `accumulatedDepreciation` | `number` | no |
| `netBookValue` | `number` | no |
| `status` | `string` | no |
| `acquiredAt` | `string(date-time)` | no |
| `lastDepreciatedAt` | `string(date-time)` | no |

## FollowCountsView

| Field | Type | Required |
|---|---|---|
| `followers` | `integer(int64)` | no |
| `following` | `integer(int64)` | no |
| `isFollowing` | `boolean` | no |

## ForgotPasswordRequest

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | yes |

## ForgotPasswordResponse

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | no |
| `matchingAccountCount` | `integer(int64)` | no |
| `selectionToken` | `string` | no |
| `selectionTokenExpiresInSeconds` | `integer(int64)` | no |
| `contexts` | `PasswordResetContextResponse[]` | no |

## FormulaAuthorization

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `rootBomId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `mode` | `string` | no |
| `validFrom` | `string(date-time)` | no |
| `validUntil` | `string(date-time)` | no |
| `reason` | `string` | no |
| `grantedBy` | `string(uuid)` | no |
| `grantedAt` | `string(date-time)` | no |
| `revokedBy` | `string(uuid)` | no |
| `revokedAt` | `string(date-time)` | no |
| `revocationReason` | `string` | no |

## FormulaEvolution

| Field | Type | Required |
|---|---|---|
| `formulaId` | `string(uuid)` | no |
| `adoptedParentId` | `string(uuid)` | no |
| `parentId` | `string(uuid)` | no |
| `parentVersion` | `integer(int32)` | no |
| `differences` | `Difference[]` | no |

## FormulaJournalEntry

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `rootBomId` | `string(uuid)` | no |
| `bomId` | `string(uuid)` | no |
| `version` | `integer(int32)` | no |
| `action` | `string` | no |
| `reason` | `string` | no |
| `detail` | `string` | no |
| `actor` | `string(uuid)` | no |
| `at` | `string(date-time)` | no |

## FreeActivationRequest

| Field | Type | Required |
|---|---|---|
| `enabled` | `boolean` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## FulfillFundRequestRequest

| Field | Type | Required |
|---|---|---|
| `reference` | `string` | yes |

## FundRequestView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `cashierId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `status` | `string` | no |
| `reason` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## FundResponse

| Field | Type | Required |
|---|---|---|
| `walletId` | `string(uuid)` | no |
| `balance` | `number` | no |

## GarnishmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `beneficiary` | `string` | no |
| `reference` | `string` | no |
| `totalAmount` | `number` | no |
| `remainingBalance` | `number` | no |
| `monthlyAmount` | `number` | no |
| `status` | `string` | no |

## GenealogyRequest

| Field | Type | Required |
|---|---|---|
| `productionOrderId` | `string(uuid)` | yes |
| `inputLotId` | `string(uuid)` | yes |
| `outputLotId` | `string(uuid)` | yes |
| `inputQuantity` | `number` | yes |
| `inputUomId` | `string(uuid)` | yes |

## GenealogyView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `inputLotId` | `string(uuid)` | no |
| `outputLotId` | `string(uuid)` | no |
| `inputQuantity` | `number` | no |

## GeneralLedger

| Field | Type | Required |
|---|---|---|
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `accounts` | `GeneralLedgerAccount[]` | no |

## GeneralLedgerAccount

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | no |
| `accountLabel` | `string` | no |
| `openingBalance` | `number` | no |
| `closingBalance` | `number` | no |
| `totalDebit` | `number` | no |
| `totalCredit` | `number` | no |
| `lines` | `GeneralLedgerLine[]` | no |

## GeneralLedgerLine

| Field | Type | Required |
|---|---|---|
| `date` | `string(date-time)` | no |
| `label` | `string` | no |
| `journal` | `string` | no |
| `debit` | `number` | no |
| `credit` | `number` | no |
| `reference` | `string` | no |

## GeneralizedInventoryCampaignResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `supervisorActorId` | `string(uuid)` | no |
| `campaignCode` | `string` | no |
| `campaignType` | `string` | no |
| `status` | `string` | no |
| `approvalRequired` | `boolean` | no |
| `scopeType` | `string` | no |
| `scheduledAt` | `string(date-time)` | no |
| `startedAt` | `string(date-time)` | no |
| `completedAt` | `string(date-time)` | no |
| `variancePercent` | `number` | no |
| `notes` | `string` | no |

## GeneralizedInventoryView

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `catalogProductCount` | `integer(int32)` | no |
| `activeCatalogProductCount` | `integer(int32)` | no |
| `scopedProductCount` | `integer(int32)` | no |
| `validatedStockMovementCount` | `integer(int32)` | no |
| `draftStockMovementCount` | `integer(int32)` | no |
| `netQuantity` | `number` | no |
| `inventorySessionCount` | `integer(int32)` | no |
| `validatedInventorySessionCount` | `integer(int32)` | no |
| `draftInventorySessionCount` | `integer(int32)` | no |
| `transformationCount` | `integer(int32)` | no |
| `validatedTransformationCount` | `integer(int32)` | no |
| `draftTransformationCount` | `integer(int32)` | no |
| `warehouseTransferCount` | `integer(int32)` | no |
| `requestedWarehouseTransferCount` | `integer(int32)` | no |
| `completedWarehouseTransferCount` | `integer(int32)` | no |
| `physicalSpaceCount` | `integer(int32)` | no |
| `activePhysicalSpaceCount` | `integer(int32)` | no |
| `resourceCount` | `integer(int64)` | no |
| `assignedResourceCount` | `integer(int64)` | no |
| `reservedResourceCount` | `integer(int64)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |
| `documentCount` | `integer(int32)` | no |
| `stockMovementsByType` | `object` | no |
| `productPositions` | `ProductPositionView[]` | no |

## GeneralizedInventoryViewSnapshot

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `catalogProductCount` | `integer(int32)` | no |
| `activeCatalogProductCount` | `integer(int32)` | no |
| `scopedProductCount` | `integer(int32)` | no |
| `validatedStockMovementCount` | `integer(int32)` | no |
| `draftStockMovementCount` | `integer(int32)` | no |
| `netQuantity` | `number` | no |
| `inventorySessionCount` | `integer(int32)` | no |
| `validatedInventorySessionCount` | `integer(int32)` | no |
| `draftInventorySessionCount` | `integer(int32)` | no |
| `transformationCount` | `integer(int32)` | no |
| `validatedTransformationCount` | `integer(int32)` | no |
| `draftTransformationCount` | `integer(int32)` | no |
| `warehouseTransferCount` | `integer(int32)` | no |
| `requestedTransferCount` | `integer(int32)` | no |
| `completedTransferCount` | `integer(int32)` | no |
| `physicalSpaceCount` | `integer(int32)` | no |
| `activePhysicalSpaceCount` | `integer(int32)` | no |
| `totalResources` | `integer(int32)` | no |
| `assignedResources` | `integer(int64)` | no |
| `reservedResources` | `integer(int64)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |
| `documentCount` | `integer(int32)` | no |
| `movementCountsByType` | `object` | no |
| `productPositions` | `ProductPositionSnapshot[]` | no |

## GenerateAccountRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `accountType` | `string` | yes |
| `externalId` | `string(uuid)` | no |
| `notes` | `string` | no |

## GenerateEntryFromTemplateRequest

| Field | Type | Required |
|---|---|---|
| `amountTtc` | `number` | yes |
| `vatRate` | `number` | yes |
| `dynamicAccountId` | `string(uuid)` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `fiscalYearId` | `string(uuid)` | yes |
| `ledgerId` | `string(uuid)` | no |

## GenerateReportExportRequest

| Field | Type | Required |
|---|---|---|
| `reportType` | `string` | yes |
| `format` | `string` | yes |

## GenerateRequest

| Field | Type | Required |
|---|---|---|
| `fichierId` | `string(uuid)` | no |

## GeneratedWalletResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `label` | `string` | no |
| `publicKey` | `string` | no |
| `privateKey` | `string` | no |
| `fingerprint` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## GeoRequest

| Field | Type | Required |
|---|---|---|
| `latitude` | `number` | yes |
| `longitude` | `number` | yes |

## GovernanceActionRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## GrandLivreDto

| Field | Type | Required |
|---|---|---|
| `noCompte` | `string` | no |
| `libelleCompte` | `string` | no |
| `soldeOuverture` | `number` | no |
| `totalDebit` | `number` | no |
| `totalCredit` | `number` | no |
| `soldeCloture` | `number` | no |
| `lignes` | `LigneGrandLivreDto[]` | no |

## GrantRequest

| Field | Type | Required |
|---|---|---|
| `permissions` | `string[]` | no |

## GrantView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `clientApplicationId` | `string(uuid)` | no |
| `permissions` | `string[]` | no |
| `grantedBy` | `string(uuid)` | no |
| `grantedAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## HandoverRequest

| Field | Type | Required |
|---|---|---|
| `parcelId` | `string(uuid)` | no |
| `target` | `string` | no |
| `fromParty` | `string` | no |
| `toParty` | `string` | no |
| `latitude` | `number` | no |
| `longitude` | `number` | no |
| `photoFileId` | `string(uuid)` | no |
| `proofKind` | `string` | no |
| `code` | `string` | no |
| `collectedAmount` | `number` | no |

## HistoryResponse

| Field | Type | Required |
|---|---|---|
| `fromStatus` | `string` | no |
| `toStatus` | `string` | no |
| `actorId` | `string(uuid)` | no |
| `actorRole` | `string` | no |
| `note` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## HoldAmountRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |

## HoldChallenge

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## HoldResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `checkoutSessionId` | `string(uuid)` | no |
| `walletId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `releasedAmount` | `number` | no |
| `refundedAmount` | `number` | no |
| `remainingAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `refundable` | `boolean` | no |
| `expiresAt` | `string(date-time)` | no |
| `expiryAction` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |

## HoldSettleRequest

| Field | Type | Required |
|---|---|---|
| `releaseAmount` | `number` | no |
| `refundAmount` | `number` | no |

## HumanRequest

| Field | Type | Required |
|---|---|---|
| `employmentType` | `string` | yes |

## IdentifierView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productVariantId` | `string(uuid)` | no |
| `type` | `string` | no |
| `value` | `string` | no |
| `primary` | `boolean` | no |

## IdentifyAccountRequest

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | yes |

## IdentifyAccountResponse

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | no |
| `accountExists` | `boolean` | no |
| `nextStep` | `string` | no |
| `matchingAccountCount` | `integer(int64)` | no |

## IdentityDto

| Field | Type | Required |
|---|---|---|
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `birthDate` | `string(date)` | no |
| `address` | `string` | no |
| `emergencyContactName` | `string` | no |
| `emergencyContactPhone` | `string` | no |

## IdentityOnboardingGovernanceResponse

| Field | Type | Required |
|---|---|---|
| `userId` | `string(uuid)` | no |
| `onboardingStatus` | `string` | no |

## ImportStatementLinesRequest

| Field | Type | Required |
|---|---|---|
| `lines` | `LineEntry[]` | yes |

## IncomeStatement

| Field | Type | Required |
|---|---|---|
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `revenues` | `ReportLineItem[]` | no |
| `expenses` | `ReportLineItem[]` | no |
| `totalRevenues` | `number` | no |
| `totalExpenses` | `number` | no |
| `netResult` | `number` | no |

## InitiatePaymentRequest

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `serviceCode` | `string` | no |
| `idempotencyKey` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `description` | `string` | no |
| `callbackUrl` | `string` | no |

## InitiateRequestPayload

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `email` | `string(email)` | yes |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `phoneNumber` | `string` | no |
| `cnpsNumber` | `string` | yes |
| `matricule` | `string` | no |
| `requestedRoleCode` | `string` | no |
| `hireDate` | `string(date)` | yes |
| `department` | `string` | no |
| `jobTitle` | `string` | no |
| `category` | `string` | no |
| `echelon` | `string` | no |
| `contractType` | `string` | no |
| `baseSalary` | `number` | no |
| `paymentChannel` | `string` | no |
| `bankName` | `string` | no |
| `iban` | `string` | no |
| `mobileOperator` | `string` | no |
| `mobileNumber` | `string` | no |

## InputRequest

| Field | Type | Required |
|---|---|---|
| `inputOrganizationProductId` | `string(uuid)` | yes |
| `inputRole` | `string` | yes |
| `sequenceNumber` | `integer(int32)` | no |
| `requiredQuantity` | `number` | yes |
| `uomId` | `string(uuid)` | yes |
| `quantityBasis` | `string` | yes |

## InputView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sequenceNumber` | `integer(int32)` | no |
| `inputOrganizationProductId` | `string(uuid)` | no |
| `inputRole` | `string` | no |
| `requiredQuantity` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `quantityBasis` | `string` | no |

## InspectionRequest

| Field | Type | Required |
|---|---|---|
| `qualitySpecificationId` | `string(uuid)` | yes |
| `inspectionType` | `string` | yes |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |

## InspectionView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `status` | `string` | no |
| `decision` | `string` | no |

## IntangibleDetails

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `deliveryMode` | `string` | no |
| `accessMode` | `string` | no |
| `validityPeriodSeconds` | `integer(int64)` | no |
| `usageLimit` | `number` | no |
| `usageUnitId` | `string(uuid)` | no |
| `maximumConcurrentUsers` | `integer(int32)` | no |
| `activationRequired` | `boolean` | no |
| `regionRestricted` | `boolean` | no |

## IntangibleDetailsRequest

| Field | Type | Required |
|---|---|---|
| `deliveryMode` | `string` | yes |
| `accessMode` | `string` | yes |

## IntegrityReport

| Field | Type | Required |
|---|---|---|
| `scanned` | `integer(int64)` | no |
| `tampered` | `integer(int64)` | no |
| `missingHash` | `integer(int64)` | no |
| `tamperedIds` | `string(uuid)[]` | no |
| `scannedFrom` | `string(date-time)` | no |
| `scannedTo` | `string(date-time)` | no |
| `integrityEnabled` | `boolean` | no |

## InterviewResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `applicationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `dateHeure` | `string(date-time)` | no |
| `lieu` | `string` | no |
| `interviewerPartyId` | `string(uuid)` | no |
| `interviewerDisplayName` | `string` | no |
| `notes` | `string` | no |
| `resultat` | `string` | no |

## InventorySessionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `countedQuantity` | `number` | no |
| `status` | `string` | no |
| `countedByUserId` | `string(uuid)` | no |
| `countedByName` | `string` | no |
| `reason` | `string` | no |
| `note` | `string` | no |
| `theoreticalQuantity` | `number` | no |
| `variance` | `number` | no |

## InvitationRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `email` | `string` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `phoneNumber` | `string` | no |
| `cnpsNumber` | `string` | no |
| `matricule` | `string` | no |
| `requestedRoleCode` | `string` | no |
| `hireDate` | `string(date)` | no |
| `department` | `string` | no |
| `jobTitle` | `string` | no |
| `category` | `string` | no |
| `echelon` | `string` | no |
| `contractType` | `string` | no |
| `baseSalary` | `number` | no |
| `paymentChannel` | `string` | no |
| `bankName` | `string` | no |
| `iban` | `string` | no |
| `mobileOperator` | `string` | no |
| `mobileNumber` | `string` | no |
| `status` | `string` | no |
| `requestedByUserId` | `string(uuid)` | no |
| `requestedByActorId` | `string(uuid)` | no |
| `validatedByUserId` | `string(uuid)` | no |
| `rejectionReason` | `string` | no |
| `organizationMembershipId` | `string(uuid)` | no |
| `hrmEmployeeId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## InviteEmployeeRequest

| Field | Type | Required |
|---|---|---|
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `username` | `string` | no |
| `email` | `string(email)` | no |
| `password` | `string` | no |
| `roleId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `permissions` | `string[]` | no |
| `jobTitle` | `string` | no |
| `department` | `string` | no |
| `phoneNumber` | `string` | no |
| `employmentType` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |
| `identifier` | `string` | no |
| `agencyIds` | `string(uuid)[]` | no |
| `targetGiven` | `boolean` | no |

## InvoiceAccountingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `invoiceId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `customerAccountingAccount` | `string` | no |
| `accountingStatus` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## InvoiceLineResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `lineAmount` | `number` | no |
| `taxRate` | `number` | no |
| `taxAmount` | `number` | no |

## InvoiceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `invoiceNumber` | `string` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `totalQuantity` | `number` | no |
| `subtotalAmount` | `number` | no |
| `taxAmount` | `number` | no |
| `totalAmount` | `number` | no |
| `settledAmount` | `number` | no |
| `outstandingAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paymentStatus` | `string` | no |
| `lines` | `InvoiceLineResponse[]` | no |

## InvoiceSettlementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |
| `invoiceId` | `string(uuid)` | no |
| `settlementNumber` | `string` | no |
| `paymentMethod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |

## InvoiceSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `invoiceNumber` | `string` | no |
| `totalAmount` | `number` | no |
| `settledAmount` | `number` | no |
| `outstandingAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paymentStatus` | `string` | no |
| `taxAmount` | `number` | no |

## InvoiceUploadView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `filename` | `string` | no |
| `contentType` | `string` | no |
| `sizeBytes` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |

## IssueOtpRequest

| Field | Type | Required |
|---|---|---|
| `channel` | `string` | yes |
| `recipient` | `string` | yes |
| `purpose` | `string` | no |

## IssuePasswordResetRequest

| Field | Type | Required |
|---|---|---|
| `selectionToken` | `string` | yes |
| `contextId` | `string` | yes |

## IssueResponse

| Field | Type | Required |
|---|---|---|
| `sessionId` | `string(uuid)` | no |
| `status` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |

## IssueToCustomerRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `customerThirdPartyId` | `string(uuid)` | no |
| `reservationId` | `string(uuid)` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | yes |

## IssuedAuthChallengeResponse

| Field | Type | Required |
|---|---|---|
| `deliveryMode` | `string` | no |
| `challengeTokenPreview` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## ItemRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `payload` | `?` | yes |

## ItemResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `type` | `string` | no |
| `payload` | `?` | no |
| `version` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## ItemView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productOfferingId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `sortOrder` | `integer(int32)` | no |

## JobOfferResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `poste` | `string` | no |
| `departement` | `string` | no |
| `localisation` | `string` | no |
| `competencesRequises` | `string` | no |
| `dateLimite` | `string(date)` | no |
| `packageSalarial` | `string` | no |
| `status` | `string` | no |

## JoinRequest

| Field | Type | Required |
|---|---|---|
| `requestId` | `string(uuid)` | no |
| `groupId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## JournalAuditView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `action` | `string` | no |
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `details` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## JournalEntryResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `entryNumber` | `string` | no |
| `label` | `string` | no |
| `accountingDate` | `string(date)` | no |
| `status` | `string` | no |
| `totalDebit` | `number` | no |
| `totalCredit` | `number` | no |

## JournalSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `type` | `string` | no |
| `active` | `boolean` | no |

## JournalView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `type` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## JustifyReconciliationRequest

| Field | Type | Required |
|---|---|---|
| `justification` | `string` | yes |

## KernelAgencyView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `status` | `string` | no |
| `active` | `boolean` | no |

## KernelCashierResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `email` | `string` | no |
| `fullName` | `string` | no |
| `kind` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## KernelOrganizationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `status` | `string` | no |
| `active` | `boolean` | no |
| `services` | `string[]` | no |

## LauncherEntry

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `name` | `string` | no |
| `launchUrl` | `string` | no |
| `landingPageUrl` | `string` | no |
| `iconUri` | `string` | no |
| `accessServiceCodes` | `string[]` | no |
| `sso` | `boolean` | no |
| `family` | `string` | no |

## LayerRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `inventoryLotId` | `string(uuid)` | no |
| `receiptMovementId` | `string(uuid)` | yes |
| `valuationMethod` | `string` | yes |
| `quantity` | `number` | yes |
| `unitCost` | `number` | yes |
| `currency` | `string` | no |

## LeadTimeRequest

| Field | Type | Required |
|---|---|---|
| `leadTimeSeconds` | `integer(int64)` | yes |

## LeaveBalanceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `acquis` | `number` | no |
| `pris` | `number` | no |
| `soldeRestant` | `number` | no |
| `annee` | `integer(int32)` | no |

## LeaveResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `nbJours` | `number` | no |
| `status` | `string` | no |
| `motif` | `string` | no |
| `valideurPartyId` | `string(uuid)` | no |
| `valideurDisplayName` | `string` | no |
| `dateValidation` | `string(date-time)` | no |
| `commentaireValideur` | `string` | no |
| `justificatifFileId` | `string(uuid)` | no |

## LecteurResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `email` | `string` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `categories` | `CategorieResponse[]` | no |
| `createdAt` | `string(date-time)` | no |

## LedgerResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `type` | `string` | no |
| `organizationId` | `string(uuid)` | no |

## LegalDocumentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `slug` | `string` | no |
| `locale` | `string` | no |
| `title` | `string` | no |
| `version` | `string` | no |
| `content` | `string` | no |
| `updatedAt` | `string(date-time)` | no |

## LetteringView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `debitEntryId` | `string(uuid)` | no |
| `creditEntryId` | `string(uuid)` | no |
| `matchedAmount` | `number` | no |
| `createdAt` | `string(date-time)` | no |

## LicenseDto

| Field | Type | Required |
|---|---|---|
| `number` | `string` | no |
| `categories` | `string[]` | no |
| `issuedOn` | `string(date)` | no |
| `expiresOn` | `string(date)` | no |

## LicenseRequest

| Field | Type | Required |
|---|---|---|
| `intangibleProductId` | `string(uuid)` | yes |
| `licenseType` | `string` | yes |
| `seatLimit` | `integer(int32)` | no |
| `deviceLimit` | `integer(int32)` | no |

## LigneBalanceDto

| Field | Type | Required |
|---|---|---|
| `noCompte` | `string` | no |
| `libelle` | `string` | no |
| `soldeOuvertureDebit` | `number` | no |
| `soldeOuvertureCredit` | `number` | no |
| `mouvementDebit` | `number` | no |
| `mouvementCredit` | `number` | no |
| `soldeClotureDebit` | `number` | no |
| `soldeClotureCredit` | `number` | no |

## LigneFactureDto

| Field | Type | Required |
|---|---|---|
| `quantite` | `number(double)` | no |
| `description` | `string` | no |
| `debit` | `number` | no |
| `credit` | `number` | no |
| `isTaxLine` | `boolean` | no |
| `idProduit` | `string` | no |
| `nomProduit` | `string` | no |
| `prixUnitaire` | `number` | no |
| `montantTotal` | `number` | no |
| `remisePourcentage` | `number` | no |
| `remiseMontant` | `number` | no |

## LigneGrandLivreDto

| Field | Type | Required |
|---|---|---|
| `ecritureId` | `string(uuid)` | no |
| `date` | `string(date-time)` | no |
| `journal` | `string` | no |
| `reference` | `string` | no |
| `libelle` | `string` | no |
| `debit` | `number` | no |
| `credit` | `number` | no |

## Line

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `unitCost` | `number` | no |

## LineEntry

| Field | Type | Required |
|---|---|---|
| `operationDate` | `string(date)` | yes |
| `valueDate` | `string(date)` | no |
| `label` | `string` | yes |
| `amount` | `number` | yes |
| `direction` | `string` | yes |
| `referenceCode` | `string` | no |

## LineFactureFournisseur

| Field | Type | Required |
|---|---|---|
| `idLigne` | `string(uuid)` | no |
| `quantite` | `number(double)` | no |
| `description` | `string` | no |
| `debit` | `number(double)` | no |
| `credit` | `number(double)` | no |
| `isTaxLine` | `boolean` | no |
| `idProduit` | `string(uuid)` | no |
| `nomProduit` | `string` | no |
| `prixUnitaire` | `number(double)` | no |
| `montantTotal` | `number(double)` | no |
| `remisePourcentage` | `number(double)` | no |
| `remiseMontant` | `number(double)` | no |

## LineItemResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `poLineId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `productName` | `string` | no |
| `sku` | `string` | no |
| `orderedQty` | `integer(int32)` | no |
| `receivedQty` | `integer(int32)` | no |
| `note` | `string` | no |

## LineRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `inventoryLotId` | `string(uuid)` | no |
| `storageLocationId` | `string(uuid)` | yes |
| `systemQuantity` | `number` | yes |
| `uomId` | `string(uuid)` | yes |

## LineResponse

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `matricule` | `string` | no |
| `employeeName` | `string` | no |
| `socialSecurityNo` | `string` | no |
| `grossBase` | `number` | no |
| `employeeContribution` | `number` | no |
| `employerContribution` | `number` | no |

## LineView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationProductId` | `string(uuid)` | no |
| `systemQuantity` | `number` | no |
| `countedQuantity` | `number` | no |
| `varianceQuantity` | `number` | no |

## LinkAgencyDomainRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `domainId` | `string(uuid)` | yes |

## LinkBomRequest

| Field | Type | Required |
|---|---|---|
| `bomId` | `string(uuid)` | yes |

## LinkOrganizationActorRequest

| Field | Type | Required |
|---|---|---|
| `actorId` | `string(uuid)` | yes |
| `type` | `string` | no |

## LinkOrganizationDomainRequest

| Field | Type | Required |
|---|---|---|
| `domainId` | `string(uuid)` | yes |

## LinkPaidResponse

| Field | Type | Required |
|---|---|---|
| `status` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `trackingToken` | `string` | no |

## LinkPointOfInterestRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `poiId` | `string(uuid)` | yes |
| `distanceMeters` | `integer(int32)` | no |
| `description` | `string` | no |

## LoanAdvanceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `montant` | `number` | no |
| `soldeRestant` | `number` | no |
| `mensualite` | `number` | no |
| `status` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `nbEcheances` | `integer(int32)` | no |
| `motif` | `string` | no |
| `approvedBy` | `string(uuid)` | no |

## LoanRepaymentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `loanId` | `string(uuid)` | no |
| `runId` | `string(uuid)` | no |
| `period` | `string` | no |
| `montant` | `number` | no |
| `soldeApres` | `number` | no |
| `recordedAt` | `string(date-time)` | no |

## LocationRequest

| Field | Type | Required |
|---|---|---|
| `parentLocationId` | `string(uuid)` | no |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `locationType` | `string` | yes |

## LocationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `parentLocationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `locationType` | `string` | no |
| `status` | `string` | no |

## LoginRequest

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | yes |
| `password` | `string` | yes |

## LoginResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `username` | `string` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `profession` | `string` | no |
| `avatarId` | `string(uuid)` | no |
| `businessActorId` | `string(uuid)` | no |
| `businessActorStatus` | `string` | no |
| `email` | `string` | no |
| `recoveryEmail` | `string` | no |
| `phoneNumber` | `string` | no |
| `authProvider` | `string` | no |
| `externalSubject` | `string` | no |
| `status` | `string` | no |
| `plan` | `string` | no |
| `onboardingStatus` | `string` | no |
| `onboardingStep` | `integer(int32)` | no |
| `accountType` | `string` | no |
| `businessType` | `string` | no |
| `onboardingPayload` | `string` | no |
| `emailVerified` | `boolean` | no |
| `emailVerifiedAt` | `string(date-time)` | no |
| `phoneVerified` | `boolean` | no |
| `phoneVerifiedAt` | `string(date-time)` | no |
| `mfaEnabled` | `boolean` | no |
| `mfaChannel` | `string` | no |
| `accessToken` | `string` | no |
| `sessionToken` | `string` | no |
| `refreshToken` | `string` | no |
| `tokenType` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `refreshExpiresInSeconds` | `integer(int64)` | no |
| `refreshExpiresAt` | `string(date-time)` | no |
| `sharedSession` | `SharedSsoSessionResponse` | no |
| `authorities` | `string[]` | no |
| `organizations` | `UserOrganizationAccessResponse[]` | no |
| `platformAccess` | `PlatformAccessResponse[]` | no |

## LookupTableResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `countryCode` | `string` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |
| `active` | `boolean` | no |
| `entries` | `EntryLine[]` | no |

## LotDecisionResponse

| Field | Type | Required |
|---|---|---|
| `fromStatus` | `string` | no |
| `toStatus` | `string` | no |
| `reason` | `string` | no |
| `decidedBy` | `string(uuid)` | no |
| `decidedAt` | `string(date-time)` | no |

## LotHistoryResponse

| Field | Type | Required |
|---|---|---|
| `lot` | `LotResponse` | no |
| `movements` | `LotMovementResponse[]` | no |
| `decisions` | `LotDecisionResponse[]` | no |

## LotMovementResponse

| Field | Type | Required |
|---|---|---|
| `movementId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `movementType` | `string` | no |
| `quantity` | `number` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `occurredAt` | `string(date-time)` | no |
| `lot` | `LotResponse` | no |

## LotQualityRequest

| Field | Type | Required |
|---|---|---|
| `status` | `string` | yes |
| `reason` | `string` | yes |

## LotRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `lotNumber` | `string` | yes |
| `receivedAt` | `string(date-time)` | no |

## LotResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `code` | `string` | no |
| `origin` | `string` | no |
| `originReferenceType` | `string` | no |
| `originReferenceId` | `string(uuid)` | no |
| `supplierThirdPartyId` | `string(uuid)` | no |
| `receivedAt` | `string(date-time)` | no |
| `expiresAt` | `string(date-time)` | no |
| `qualityStatus` | `string` | no |

## LotStockResponse

| Field | Type | Required |
|---|---|---|
| `lot` | `LotResponse` | no |
| `onHandQuantity` | `number` | no |
| `reservedQuantity` | `number` | no |
| `usable` | `boolean` | no |
| `locationId` | `string(uuid)` | no |
| `locationLabel` | `string` | no |

## LotView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationProductId` | `string(uuid)` | no |
| `lotNumber` | `string` | no |
| `qualityStatus` | `string` | no |
| `inventoryStatus` | `string` | no |

## MaintenanceRecordResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `maintenanceType` | `string` | no |
| `description` | `string` | no |
| `status` | `string` | no |
| `completedAt` | `string(date-time)` | no |

## ManagerResponse

| Field | Type | Required |
|---|---|---|
| `managerUserId` | `string(uuid)` | no |
| `assignedByUserId` | `string(uuid)` | no |

## Manque

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `required` | `number` | no |
| `available` | `number` | no |

## ManualAssignRequest

| Field | Type | Required |
|---|---|---|
| `courierUserId` | `string(uuid)` | no |
| `courierActorId` | `string(uuid)` | no |
| `vehicleResourceId` | `string(uuid)` | no |
| `fleet` | `boolean` | no |

## ManualMatchRequest

| Field | Type | Required |
|---|---|---|
| `statementLineId` | `string(uuid)` | yes |
| `matchedEntityType` | `string` | yes |
| `matchedEntityId` | `string(uuid)` | yes |

## MarkInvitedPayload

| Field | Type | Required |
|---|---|---|
| `organizationMembershipId` | `string(uuid)` | no |
| `hrmEmployeeId` | `string(uuid)` | no |

## MarketRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `currencyCode` | `string` | yes |
| `serviceAreaWkt` | `string` | no |

## MarketView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `currencyCode` | `string` | no |
| `status` | `string` | no |

## MatchLinesRequest

| Field | Type | Required |
|---|---|---|
| `statementLineIds` | `string(uuid)[]` | yes |
| `bankTransactionId` | `string(uuid)` | yes |

## MatchWithNewTransactionRequest

| Field | Type | Required |
|---|---|---|
| `statementLineId` | `string(uuid)` | yes |
| `transactionTypeId` | `string(uuid)` | yes |
| `label` | `string` | no |
| `partnerName` | `string` | no |
| `notes` | `string` | no |

## MaterialActionRequest

| Field | Type | Required |
|---|---|---|
| `items` | `MaterialQuantityUpdate[]` | yes |
| `note` | `string` | no |

## MaterialProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `locationId` | `string(uuid)` | no |
| `locationLabel` | `string` | no |
| `updatedAt` | `string(date-time)` | no |

## MaterialQuantityUpdate

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `note` | `string` | no |

## MaterialRequestItemInput

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `note` | `string` | no |

## MaterialRequestItemResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantityRequested` | `number` | no |
| `quantityIssued` | `number` | no |
| `quantityReturned` | `number` | no |
| `note` | `string` | no |

## MaterialRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `departmentId` | `string(uuid)` | no |
| `status` | `string` | no |
| `reasonCode` | `string` | no |
| `reasonText` | `string` | no |
| `requestedBy` | `string` | no |
| `approvedBy` | `string` | no |
| `approvedAt` | `string(date-time)` | no |
| `issuedBy` | `string` | no |
| `issuedAt` | `string(date-time)` | no |
| `expectedReturnAt` | `string(date-time)` | no |
| `closedBy` | `string` | no |
| `closedAt` | `string(date-time)` | no |
| `closeReason` | `string` | no |
| `updatedAt` | `string(date-time)` | no |
| `items` | `MaterialRequestItemResponse[]` | no |

## MaterialResourceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `resourceCode` | `string` | no |
| `name` | `string` | no |
| `category` | `string` | no |
| `serialNumber` | `string` | no |
| `status` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## MaterialResourceSearchResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `resourceCode` | `string` | no |
| `name` | `string` | no |
| `category` | `string` | no |
| `serialNumber` | `string` | no |
| `status` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## MaterialSetProductLocationRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `locationId` | `string(uuid)` | no |
| `locationLabel` | `string` | yes |

## MaterialStockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `onHandQuantity` | `number` | no |
| `reservedQuantity` | `number` | no |
| `availableQuantity` | `number` | no |
| `averageUnitCost` | `number` | no |
| `currency` | `string` | no |
| `setAsideQuantity` | `number` | no |

## MaterialStockMovementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `movementType` | `string` | no |
| `quantity` | `number` | no |
| `unitCost` | `number` | no |
| `currency` | `string` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `counterpartyAgencyId` | `string(uuid)` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `occurredAt` | `string(date-time)` | no |
| `correctable` | `boolean` | no |

## MaterialStockReservationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `reservationType` | `string` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `reservedQuantity` | `number` | no |
| `consumedQuantity` | `number` | no |
| `remainingQuantity` | `number` | no |
| `status` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## MaterialStockTransferResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceAgencyId` | `string(uuid)` | no |
| `targetAgencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `referenceNumber` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `createdByUserId` | `string(uuid)` | no |
| `createdByName` | `string` | no |
| `receivedQuantity` | `number` | no |
| `discrepancyNote` | `string` | no |

## MaterialStockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `status` | `string` | no |
| `occurredAt` | `string(date-time)` | no |
| `inputs` | `Line[]` | no |
| `outputs` | `Line[]` | no |

## MeasurementRequest

| Field | Type | Required |
|---|---|---|
| `characteristicId` | `string(uuid)` | yes |
| `value` | `number` | yes |
| `unitId` | `string(uuid)` | no |

## MeasurementView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `characteristicId` | `string(uuid)` | no |
| `numericValue` | `number` | no |
| `passed` | `boolean` | no |

## MediaRequest

| Field | Type | Required |
|---|---|---|
| `mediaType` | `string` | yes |
| `uri` | `string` | yes |
| `sortOrder` | `integer(int32)` | no |

## MediaResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `url` | `string` | no |

## MediaView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `mediaType` | `string` | no |
| `uri` | `string` | no |
| `altText` | `string` | no |
| `sortOrder` | `integer(int32)` | no |
| `primary` | `boolean` | no |

## MedicalCertificateResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `typeCertificat` | `string` | no |
| `dateEmission` | `string(date)` | no |
| `dateExpiration` | `string(date)` | no |
| `statut` | `string` | no |
| `fichierId` | `string(uuid)` | no |

## MedicalConvocationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `visitType` | `string` | no |
| `dateConvocation` | `string(date)` | no |
| `motif` | `string` | no |
| `statut` | `string` | no |

## MedicalFitnessResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `visitType` | `string` | no |
| `dateVisite` | `string(date)` | no |
| `resultatAptitude` | `string` | no |
| `restrictions` | `string` | no |
| `prochaineEcheance` | `string(date)` | no |

## MedicalVisitResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `visitType` | `string` | no |
| `motif` | `string` | no |
| `dateVisite` | `string(date)` | no |
| `medecin` | `string` | no |
| `resultatAptitude` | `string` | no |
| `restrictions` | `string` | no |
| `prochaineEcheance` | `string(date)` | no |
| `certificatFileId` | `string(uuid)` | no |

## MessageRequest

| Field | Type | Required |
|---|---|---|
| `body` | `string` | no |
| `internal` | `boolean` | no |

## MessageResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `authorId` | `string(uuid)` | no |
| `authorRole` | `string` | no |
| `body` | `string` | no |
| `internal` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## MfaExemptionRequest

| Field | Type | Required |
|---|---|---|
| `exempt` | `boolean` | yes |
| `reason` | `string` | yes |

## MineBlockRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `chainCode` | `string` | no |
| `minedBy` | `string` | no |
| `difficulty` | `integer(int32)` | no |

## MissionOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `destination` | `string` | no |
| `objet` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `montantAvance` | `number` | no |
| `centreCout` | `string` | no |
| `status` | `string` | no |
| `parentOrderId` | `string(uuid)` | no |
| `decisionReason` | `string` | no |
| `decidedAt` | `string(date-time)` | no |

## MixLine

| Field | Type | Required |
|---|---|---|
| `bomId` | `string(uuid)` | no |
| `bomCode` | `string` | no |
| `outputProductId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `materialCostPerUnit` | `number` | no |
| `materialCost` | `number` | no |

## MontantRequest

| Field | Type | Required |
|---|---|---|
| `montant` | `number` | no |

## MovementLine

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyName` | `string` | no |
| `type` | `string` | no |
| `credit` | `boolean` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## MyClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `allowedServices` | `string[]` | no |
| `services` | `ServiceEntitlement[]` | no |

## MyLoanRequest

| Field | Type | Required |
|---|---|---|
| `montant` | `number` | yes |
| `nbEcheances` | `integer(int32)` | no |
| `motif` | `string` | no |

## MyPayslipDocumentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `fileId` | `string(uuid)` | no |
| `fileName` | `string` | no |
| `verificationCode` | `string` | no |

## MyPayslipResponse

| Field | Type | Required |
|---|---|---|
| `entryId` | `string(uuid)` | no |
| `runId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `runStatus` | `string` | no |
| `salaireBase` | `number` | no |
| `brut` | `number` | no |
| `net` | `number` | no |
| `totalDeductions` | `number` | no |
| `incomeTax` | `number` | no |
| `employerCharges` | `number` | no |
| `paymentStatus` | `string` | no |
| `paymentChannel` | `string` | no |
| `paymentDate` | `string(date-time)` | no |

## NestedAddressRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | yes |
| `addressLine1` | `string` | yes |
| `addressLine2` | `string` | no |
| `city` | `string` | no |
| `state` | `string` | no |
| `locality` | `string` | no |
| `countryId` | `string(uuid)` | no |
| `postalCode` | `string` | no |
| `poBox` | `string` | no |
| `isDefault` | `boolean` | no |
| `neighborhood` | `string` | no |
| `informalDescription` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |

## NestedContactRequest

| Field | Type | Required |
|---|---|---|
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `title` | `string` | no |
| `isEmailVerified` | `boolean` | no |
| `isPhoneNumberVerified` | `boolean` | no |
| `isFavorite` | `boolean` | no |
| `phoneNumber` | `string` | no |
| `secondaryPhoneNumber` | `string` | no |
| `faxNumber` | `string` | no |
| `email` | `string` | no |
| `secondaryEmail` | `string` | no |

## NewsletterContentCountResponse

| Field | Type | Required |
|---|---|---|
| `newsletterId` | `string(uuid)` | no |
| `count` | `integer(int64)` | no |

## NewsletterContentCreateRequest

| Field | Type | Required |
|---|---|---|
| `titre` | `string` | yes |
| `contenu` | `string` | no |

## NewsletterContentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `newsletterId` | `string(uuid)` | no |
| `newsletterTitre` | `string` | no |
| `titre` | `string` | no |
| `contenu` | `string` | no |
| `statut` | `string` | no |
| `coverId` | `string(uuid)` | no |
| `authorId` | `string(uuid)` | no |
| `authorNom` | `string` | no |
| `categories` | `CategorieResponse[]` | no |
| `createdAt` | `string(date-time)` | no |
| `publishedAt` | `string(date-time)` | no |

## NewsletterContentUpdateRequest

| Field | Type | Required |
|---|---|---|
| `titre` | `string` | no |
| `contenu` | `string` | no |

## NewsletterCreateRequest

| Field | Type | Required |
|---|---|---|
| `titre` | `string` | yes |
| `description` | `string` | no |
| `authorNom` | `string` | no |
| `authorPrenom` | `string` | no |
| `categorieIds` | `string(uuid)[]` | no |

## NewsletterResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `titre` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `authorNom` | `string` | no |
| `authorPrenom` | `string` | no |
| `statut` | `string` | no |
| `coverId` | `string(uuid)` | no |
| `categories` | `CategorieResponse[]` | no |
| `createdAt` | `string(date-time)` | no |
| `subscriptionToken` | `string(uuid)` | no |

## NotificationDelivery

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `recipientUserId` | `string(uuid)` | no |
| `recipientAddress` | `string` | no |
| `channel` | `string` | no |
| `templateCode` | `string` | no |
| `subject` | `string` | no |
| `body` | `string` | no |
| `variables` | `object` | no |
| `metadata` | `object` | no |
| `status` | `string` | no |
| `providerType` | `string` | no |
| `providerMessageId` | `string` | no |
| `errorMessage` | `string` | no |
| `requestedAt` | `string(date-time)` | no |
| `sentAt` | `string(date-time)` | no |
| `attempts` | `integer(int32)` | no |
| `lastAttemptAt` | `string(date-time)` | no |
| `readAt` | `string(date-time)` | no |

## NotificationPreference

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `channel` | `string` | no |
| `enabled` | `boolean` | no |
| `locale` | `string` | no |
| `updatedAt` | `string(date-time)` | no |
| `application` | `string` | no |
| `frequencyMinutes` | `integer(int32)` | no |

## NotificationProvider

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `channel` | `string` | no |
| `type` | `string` | no |
| `name` | `string` | no |
| `defaultProvider` | `boolean` | no |
| `active` | `boolean` | no |
| `configurationJson` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## NotificationReminder

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `templateCode` | `string` | no |
| `channel` | `string` | no |
| `recipientUserId` | `string(uuid)` | no |
| `recipientAddress` | `string` | no |
| `dueAt` | `string(date-time)` | no |
| `active` | `boolean` | no |
| `variables` | `object` | no |
| `metadata` | `object` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## NotificationTemplate

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `channel` | `string` | no |
| `locale` | `string` | no |
| `subjectTemplate` | `string` | no |
| `bodyTemplate` | `string` | no |
| `active` | `boolean` | no |
| `nature` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## NotificationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `category` | `string` | no |
| `message` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `acknowledgedAt` | `string(date-time)` | no |

## NotifyUnauthorizedRequest

| Field | Type | Required |
|---|---|---|
| `message` | `string` | yes |
| `endpoint` | `string` | no |

## ObjectiveResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `reviewId` | `string(uuid)` | no |
| `description` | `string` | no |
| `poids` | `number` | no |
| `noteAtteinte` | `number` | no |
| `commentaire` | `string` | no |

## OfferResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `courierUserId` | `string(uuid)` | no |
| `status` | `string` | no |
| `rank` | `integer(int32)` | no |

## OfferingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationProductId` | `string(uuid)` | no |
| `offeringCode` | `string` | no |
| `salesStatus` | `string` | no |

## OnboardingFlow

| Field | Type | Required |
|---|---|---|
| `steps` | `OnboardingStep[]` | no |

## OnboardingStep

| Field | Type | Required |
|---|---|---|
| `order` | `integer(int32)` | no |
| `description` | `string` | no |
| `endpoint` | `string` | no |
| `method` | `string` | no |

## OnboardingTaskResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `titre` | `string` | no |
| `description` | `string` | no |
| `assignedToPartyId` | `string(uuid)` | no |
| `echeance` | `string(date)` | no |
| `status` | `string` | no |

## OpenAccountingItemResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `balanceDue` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paymentStatus` | `string` | no |
| `direction` | `string` | no |

## OpenDisputeRequest

| Field | Type | Required |
|---|---|---|
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `reason` | `string` | no |
| `description` | `string` | no |
| `claimedAmount` | `number` | no |
| `openerRole` | `string` | no |

## OpenItemSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `balanceDue` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paymentStatus` | `string` | no |
| `direction` | `string` | no |

## OpenRateResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sentCount` | `integer(int64)` | no |
| `openedCount` | `integer(int64)` | no |
| `openRate` | `number(double)` | no |

## OpeningHoursExceptionRequest

| Field | Type | Required |
|---|---|---|
| `exceptionDate` | `string(date)` | yes |
| `label` | `string` | no |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## OpeningHoursExceptionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `exceptionDate` | `string(date)` | no |
| `label` | `string` | no |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## OpeningHoursExceptionView

| Field | Type | Required |
|---|---|---|
| `exceptionDate` | `string(date)` | no |
| `label` | `string` | no |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## OpeningHoursResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `dayOfWeek` | `string` | no |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## OpeningHoursView

| Field | Type | Required |
|---|---|---|
| `dayOfWeek` | `string` | no |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## OpeningPlan

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `targetType` | `string` | no |
| `coveredServiceCodes` | `string[]` | no |

## OpeningPlansResponse

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `name` | `string` | no |
| `plans` | `OpeningPlan[]` | no |
| `requiredServiceCodes` | `string[]` | no |

## OperationRequest

| Field | Type | Required |
|---|---|---|
| `sequenceNumber` | `integer(int32)` | no |
| `operationCode` | `string` | yes |
| `name` | `string` | yes |
| `operationType` | `string` | yes |
| `workCenterId` | `string(uuid)` | no |
| `setupDurationSeconds` | `integer(int64)` | no |
| `runDurationPerUnitSeconds` | `integer(int64)` | no |
| `durationMode` | `string` | no |
| `runCapacity` | `number` | no |
| `queueDurationSeconds` | `integer(int64)` | no |
| `qualityGateRequired` | `boolean` | no |
| `instructions` | `string` | no |
| `predecessorSequences` | `integer(int32)[]` | no |
| `consumedInputSequences` | `integer(int32)[]` | no |
| `consumedInputPercentages` | `number[]` | no |
| `producedOutputSequence` | `integer(int32)` | no |

## OperationTemplateResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `operationType` | `string` | no |

## OperationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sequenceNumber` | `integer(int32)` | no |
| `operationCode` | `string` | no |
| `name` | `string` | no |
| `operationType` | `string` | no |
| `workCenterId` | `string(uuid)` | no |
| `setupDurationSeconds` | `integer(int64)` | no |
| `runDurationPerUnitSeconds` | `integer(int64)` | no |
| `durationMode` | `string` | no |
| `runCapacity` | `number` | no |
| `queueDurationSeconds` | `integer(int64)` | no |
| `qualityGateRequired` | `boolean` | no |
| `instructions` | `string` | no |
| `predecessorSequences` | `integer(int32)[]` | no |
| `consumedInputSequences` | `integer(int32)[]` | no |
| `consumedInputPercentages` | `number[]` | no |
| `producedOutputSequence` | `integer(int32)` | no |

## OperationalComplianceOverview

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `totalAssets` | `integer(int32)` | no |
| `nonCompliantAssets` | `integer(int64)` | no |
| `retiredAssets` | `integer(int64)` | no |
| `pendingDocuments` | `integer(int64)` | no |
| `expiredDocuments` | `integer(int64)` | no |
| `pendingInventoryCampaigns` | `integer(int64)` | no |
| `unreadySites` | `integer(int64)` | no |

## OperationalPolicyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `assignmentRequiresApproval` | `boolean` | no |
| `allowCrossAgencyAssetAssignment` | `boolean` | no |
| `siteOpeningChecklistRequired` | `boolean` | no |
| `mandatoryDocumentApproval` | `boolean` | no |
| `inventoryVarianceTolerancePercent` | `integer(int32)` | no |
| `maintenanceAlertThresholdDays` | `integer(int32)` | no |
| `lowUtilizationThresholdPercent` | `integer(int32)` | no |
| `maxOpenInventoryCampaigns` | `integer(int32)` | no |
| `requireInventorySupervisorApproval` | `boolean` | no |
| `automaticLifecycleEvents` | `boolean` | no |
| `strictDocumentExpiry` | `boolean` | no |

## OperationalResponsibilityResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `responsibilityType` | `string` | no |
| `primaryResponsibility` | `boolean` | no |
| `active` | `boolean` | no |
| `notes` | `string` | no |

## OperationalSiteProfileResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `siteCategory` | `string` | no |
| `operatingModel` | `string` | no |
| `openingStatus` | `string` | no |
| `cashEnabled` | `boolean` | no |
| `warehouseEnabled` | `boolean` | no |
| `maintenanceEnabled` | `boolean` | no |
| `inventoryEnabled` | `boolean` | no |
| `documentComplianceRequired` | `boolean` | no |
| `defaultPhysicalSpaceId` | `string(uuid)` | no |
| `readinessNotes` | `string` | no |
| `commissionedAt` | `string(date-time)` | no |

## OperationalSiteProfileView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `siteCategory` | `string` | no |
| `operatingModel` | `string` | no |
| `openingStatus` | `string` | no |
| `cashEnabled` | `boolean` | no |
| `warehouseEnabled` | `boolean` | no |
| `maintenanceEnabled` | `boolean` | no |
| `inventoryEnabled` | `boolean` | no |
| `documentComplianceRequired` | `boolean` | no |
| `defaultPhysicalSpaceId` | `string(uuid)` | no |
| `readinessNotes` | `string` | no |
| `commissionedAt` | `string(date-time)` | no |

## OperationalSiteReadinessSnapshot

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `openingStatus` | `string` | no |
| `totalPhysicalSpaces` | `integer(int32)` | no |
| `activePhysicalSpaces` | `integer(int64)` | no |
| `totalResponsibilities` | `integer(int32)` | no |
| `primaryResponsibilities` | `integer(int64)` | no |
| `ready` | `boolean` | no |
| `readinessStatus` | `string` | no |

## OperationalSiteReadinessView

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `openingStatus` | `string` | no |
| `totalPhysicalSpaces` | `integer(int32)` | no |
| `activePhysicalSpaces` | `integer(int64)` | no |
| `totalResponsibilities` | `integer(int32)` | no |
| `primaryResponsibilities` | `integer(int64)` | no |
| `ready` | `boolean` | no |
| `readinessStatus` | `string` | no |

## OperationalSiteSnapshotView

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `openingStatus` | `string` | no |
| `ready` | `boolean` | no |
| `readinessStatus` | `string` | no |

## OperationalSiteView

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyType` | `string` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `city` | `string` | no |
| `country` | `string` | no |
| `location` | `string` | no |
| `active` | `boolean` | no |
| `warehouse` | `boolean` | no |
| `openingHours` | `OpeningHoursView[]` | no |
| `upcomingExceptions` | `OpeningHoursExceptionView[]` | no |
| `pointsOfInterest` | `PointOfInterestView[]` | no |
| `physicalLayout` | `PhysicalLayoutView` | no |
| `assetPortfolio` | `AssetPortfolioSnapshot` | no |
| `documents` | `SiteDocumentView` | no |
| `inventory` | `GeneralizedInventoryView` | no |
| `capabilities` | `string[]` | no |

## OperationalSiteViewSnapshot

| Field | Type | Required |
|---|---|---|
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyType` | `string` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `city` | `string` | no |
| `country` | `string` | no |
| `location` | `string` | no |
| `active` | `boolean` | no |
| `warehouse` | `boolean` | no |
| `physicalLayout` | `PhysicalLayoutSnapshot` | no |
| `assetPortfolio` | `AssetPortfolioSnapshot` | no |
| `documents` | `SiteDocumentSnapshot` | no |
| `inventory` | `GeneralizedInventoryViewSnapshot` | no |
| `capabilities` | `string[]` | no |

## OptionsView

| Field | Type | Required |
|---|---|---|
| `freeServiceActivation` | `boolean` | no |
| `updatedByUserId` | `string(uuid)` | no |
| `updatedAt` | `string(date-time)` | no |

## OrgProductView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `siteId` | `string(uuid)` | no |
| `productVariantId` | `string(uuid)` | no |
| `internalCode` | `string` | no |
| `purchasable` | `boolean` | no |
| `stockable` | `boolean` | no |
| `manufacturable` | `boolean` | no |
| `sellable` | `boolean` | no |
| `catalogEligible` | `boolean` | no |
| `status` | `string` | no |

## OrganizationActorResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `type` | `string` | no |

## OrganizationBrandingResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `organizationName` | `string` | no |
| `organizationLogoUri` | `string` | no |
| `organizationEmail` | `string` | no |
| `taxNumber` | `string` | no |
| `agencyCity` | `string` | no |
| `agencyAddress` | `string` | no |

## OrganizationCommercialSubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `planCode` | `string` | no |
| `addOnCodes` | `string[]` | no |
| `serviceCodes` | `string[]` | no |
| `serviceQuotas` | `CommercialServiceQuotaResponse[]` | no |
| `dependencyIssues` | `OrganizationServiceDependencyIssueResponse[]` | no |
| `entitlements` | `OrganizationServicesResponse` | no |

## OrganizationDomainResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `domainId` | `string(uuid)` | no |

## OrganizationOperationalPilotageView

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `operationalPolicyId` | `string(uuid)` | no |
| `assetPortfolio` | `AssetPortfolioSnapshot` | no |
| `advancedAssetOverview` | `AdvancedAssetOverviewSnapshot` | no |
| `generalizedInventory` | `GeneralizedInventoryViewSnapshot` | no |
| `documentHubOverview` | `DocumentHubOverviewSnapshot` | no |
| `documentGovernanceOverview` | `DocumentGovernanceOverviewSnapshot` | no |
| `campaignSummary` | `CampaignSummaryView` | no |
| `siteSnapshots` | `OperationalSiteSnapshotView[]` | no |

## OrganizationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `businessActorId` | `string(uuid)` | no |
| `governanceStatus` | `string` | no |
| `governedByUserId` | `string(uuid)` | no |
| `governedAt` | `string(date-time)` | no |
| `governanceReason` | `string` | no |
| `code` | `string` | no |
| `service` | `string` | no |
| `isIndividualBusiness` | `boolean` | no |
| `email` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `description` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `websiteUrl` | `string` | no |
| `socialNetwork` | `string` | no |
| `socialLinks` | `SocialLink[]` | no |
| `businessRegistrationNumber` | `string` | no |
| `taxNumber` | `string` | no |
| `capitalShare` | `number` | no |
| `ceoName` | `string` | no |
| `yearFounded` | `integer(int32)` | no |
| `keywords` | `string[]` | no |
| `numberOfEmployees` | `integer(int32)` | no |
| `legalForm` | `string` | no |
| `isActive` | `boolean` | no |
| `status` | `string` | no |
| `deletedAt` | `string(date-time)` | no |
| `legalName` | `string` | no |
| `displayName` | `string` | no |
| `organizationType` | `string` | no |

## OrganizationRoleResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `permissions` | `string[]` | no |

## OrganizationScopedResourceRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | yes |
| `resourceCode` | `string` | yes |
| `name` | `string` | yes |
| `category` | `string` | yes |
| `serialNumber` | `string` | yes |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## OrganizationSearchResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `businessActorId` | `string(uuid)` | no |
| `code` | `string` | no |
| `service` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `legalForm` | `string` | no |
| `isActive` | `boolean` | no |
| `status` | `string` | no |
| `legalName` | `string` | no |
| `displayName` | `string` | no |
| `organizationType` | `string` | no |

## OrganizationServiceCatalogResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `mandatory` | `boolean` | no |
| `subscribable` | `boolean` | no |
| `requiredDependencies` | `string[]` | no |
| `recommendedDependencies` | `string[]` | no |
| `packs` | `string[]` | no |
| `freeActivation` | `boolean` | no |

## OrganizationServiceDependencyIssueResponse

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `missingRequiredServices` | `string[]` | no |
| `missingRecommendedServices` | `string[]` | no |

## OrganizationServicePackResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `serviceCodes` | `string[]` | no |

## OrganizationServiceQuotaResponse

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## OrganizationServicesResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `subscribedServices` | `string[]` | no |
| `effectiveServices` | `string[]` | no |
| `serviceQuotas` | `OrganizationServiceQuotaResponse[]` | no |
| `dependencyIssues` | `OrganizationServiceDependencyIssueResponse[]` | no |

## OrganizationSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `status` | `string` | no |
| `isActive` | `boolean` | no |

## OtpChallengeResponse

| Field | Type | Required |
|---|---|---|
| `deliveryMode` | `string` | no |
| `challengeToken` | `string` | no |
| `codePreview` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## OtpVerificationResponse

| Field | Type | Required |
|---|---|---|
| `verified` | `boolean` | no |
| `channel` | `string` | no |
| `recipient` | `string` | no |
| `purpose` | `string` | no |

## Output

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `role` | `string` | no |
| `mode` | `string` | no |
| `value` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `groupCode` | `string` | no |
| `groupTotalPerBatch` | `number` | no |
| `groupUomId` | `string(uuid)` | no |
| `costSharePercent` | `number` | no |
| `stockUomId` | `string(uuid)` | no |
| `stockConversionFactor` | `number` | no |
| `groupConversionFactor` | `number` | no |
| `qualityRequired` | `boolean` | no |
| `qualityRecycleMode` | `string` | no |

## OutputLotRequest

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `lotNumber` | `string` | yes |
| `quantity` | `number` | yes |

## OutputRequest

| Field | Type | Required |
|---|---|---|
| `outputOrganizationProductId` | `string(uuid)` | yes |
| `outputRole` | `string` | yes |
| `sequenceNumber` | `integer(int32)` | no |
| `expectedQuantity` | `number` | yes |
| `uomId` | `string(uuid)` | yes |

## OutputRequirement

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `role` | `string` | no |
| `expectedQuantity` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `stockUomId` | `string(uuid)` | no |
| `expectedStockQuantity` | `number` | no |

## OutputView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sequenceNumber` | `integer(int32)` | no |
| `outputOrganizationProductId` | `string(uuid)` | no |
| `outputRole` | `string` | no |
| `expectedQuantity` | `number` | no |
| `uomId` | `string(uuid)` | no |

## Overview

| Field | Type | Required |
|---|---|---|
| `from` | `string(date-time)` | no |
| `to` | `string(date-time)` | no |
| `agencies` | `AgencyLine[]` | no |
| `balance` | `number` | no |
| `frozen` | `number` | no |
| `in` | `number` | no |
| `out` | `number` | no |
| `withdrawn` | `number` | no |
| `movements` | `MovementLine[]` | no |
| `movementCount` | `integer(int64)` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |

## OwnedSpaceNameRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |

## P2PTransferRequest

| Field | Type | Required |
|---|---|---|
| `fromCustomerId` | `string(uuid)` | yes |
| `toCustomerId` | `string(uuid)` | yes |
| `amount` | `number` | yes |
| `reference` | `string` | yes |

## Page

| Field | Type | Required |
|---|---|---|
| `content` | `Entry[]` | no |
| `totalElements` | `integer(int64)` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |

## PagedResultDayOrderResponse

| Field | Type | Required |
|---|---|---|
| `content` | `DayOrderResponse[]` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |
| `totalElements` | `integer(int64)` | no |

## PaiementResponse

| Field | Type | Required |
|---|---|---|
| `paymentUrl` | `string` | no |
| `qrCode` | `string` | no |
| `status` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |

## PartyRef

| Field | Type | Required |
|---|---|---|
| `partyType` | `string` | no |
| `partyId` | `string(uuid)` | no |

## PasskeyLoginRequest

| Field | Type | Required |
|---|---|---|
| `challengeId` | `string(uuid)` | no |
| `response` | `string` | no |

## PasskeyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `label` | `string` | no |
| `transports` | `string` | no |
| `userVerified` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `lastUsedAt` | `string(date-time)` | no |

## PasswordResetContextResponse

| Field | Type | Required |
|---|---|---|
| `contextId` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `username` | `string` | no |
| `email` | `string` | no |

## PastDemand

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `days` | `integer(int32)` | no |
| `issued` | `number` | no |
| `perDay` | `number` | no |

## PayBillRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | yes |
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |

## PayCommissionRequest

| Field | Type | Required |
|---|---|---|
| `paymentMethod` | `string` | yes |
| `reference` | `string` | no |
| `cashAccountId` | `string(uuid)` | no |
| `bankAccountId` | `string(uuid)` | no |

## PayElementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `category` | `string` | no |
| `method` | `string` | no |
| `baseReference` | `string` | no |
| `rate` | `number` | no |
| `ceiling` | `number` | no |
| `floor` | `number` | no |
| `exemptionThreshold` | `number` | no |
| `flatAmount` | `number` | no |
| `bracketTableCode` | `string` | no |
| `lookupTableCode` | `string` | no |
| `taxable` | `boolean` | no |
| `socialContributable` | `boolean` | no |
| `countryCode` | `string` | no |
| `displayOrder` | `integer(int32)` | no |
| `active` | `boolean` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |

## PayVariableResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `overtimeHoursDay` | `number` | no |
| `overtimeHoursNight` | `number` | no |
| `overtimeHoursSundayHoliday` | `number` | no |
| `bonuses` | `number` | no |
| `unpaidAbsenceDays` | `number` | no |
| `advances` | `number` | no |
| `workedDaysOverride` | `integer(int32)` | no |
| `locked` | `boolean` | no |

## PayerRequest

| Field | Type | Required |
|---|---|---|
| `phone` | `string` | no |
| `email` | `string` | no |

## PaymentChallengeRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |
| `reference` | `string` | no |

## PaymentChallengeResponse

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `codePreview` | `string` | no |

## PaymentLinkResponse

| Field | Type | Required |
|---|---|---|
| `deliveryId` | `string(uuid)` | no |
| `token` | `string` | no |
| `expiresAt` | `string(date-time)` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `paymentScope` | `string` | no |

## PaymentLinkView

| Field | Type | Required |
|---|---|---|
| `paymentScope` | `string` | no |
| `goodsAmount` | `number` | no |
| `deliveryFee` | `number` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## PaymentOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string` | no |
| `tenantId` | `string` | no |
| `clientId` | `string` | no |
| `serviceCode` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `status` | `string` | no |
| `providerReference` | `string` | no |
| `redirectUrl` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## PaymentScheduleRequest

| Field | Type | Required |
|---|---|---|
| `dueDate` | `string(date)` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | no |

## PaymentScheduleView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `lineIndex` | `integer(int32)` | no |
| `dueDate` | `string(date)` | no |
| `amount` | `number` | no |
| `paidAmount` | `number` | no |
| `remainingAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paidAt` | `string(date-time)` | no |

## PaymentView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `billingDocumentId` | `string(uuid)` | no |
| `invoiceId` | `string(uuid)` | no |
| `supplierInvoiceId` | `string(uuid)` | no |
| `counterparty` | `CounterpartySummaryView` | no |
| `reference` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `linkedServiceCode` | `string` | no |
| `linkedDocumentType` | `string` | no |
| `linkedDocumentId` | `string(uuid)` | no |
| `paidAt` | `string(date-time)` | no |

## PayoutNumberChallengeRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |

## PayoutNumberResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `maskedPhone` | `string` | no |
| `operator` | `string` | no |
| `status` | `string` | no |
| `codeExpiresAt` | `string(date-time)` | no |
| `verifiedAt` | `string(date-time)` | no |
| `createdAt` | `string(date-time)` | no |

## PayoutNumberWithdrawalRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |
| `currency` | `string` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## PayrollEmployeeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `matricule` | `string` | no |
| `displayName` | `string` | no |
| `email` | `string` | no |
| `socialSecurityNo` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `departmentCode` | `string` | no |
| `hireDate` | `string(date)` | no |
| `departureDate` | `string(date)` | no |
| `maritalStatus` | `string` | no |
| `dependentChildren` | `integer(int32)` | no |
| `baseSalary` | `number` | no |
| `benefitsInKind` | `number` | no |
| `position` | `string` | no |
| `paymentChannel` | `string` | no |
| `accountRef` | `string` | no |
| `active` | `boolean` | no |

## PayrollEntryResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `currency` | `string` | no |
| `salaireBase` | `number` | no |
| `brut` | `number` | no |
| `totalDeductions` | `number` | no |
| `incomeTax` | `number` | no |
| `employerCharges` | `number` | no |
| `net` | `number` | no |
| `paymentStatus` | `string` | no |
| `paymentChannel` | `string` | no |
| `accountRef` | `string` | no |

## PayrollOnboardingManifest

| Field | Type | Required |
|---|---|---|
| `module` | `string` | no |
| `version` | `string` | no |
| `requiredServiceCode` | `string` | no |
| `permissions` | `PermissionDescriptor[]` | no |
| `suggestedRoleTemplates` | `RoleTemplate[]` | no |
| `dataSourceModes` | `DataSourceMode[]` | no |
| `onboardingFlow` | `OnboardingFlow` | no |

## PayrollRunResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `periode` | `string` | no |
| `runType` | `string` | no |
| `status` | `string` | no |
| `currency` | `string` | no |
| `totalGross` | `number` | no |
| `totalEmployeeDeductions` | `number` | no |
| `totalIncomeTax` | `number` | no |
| `totalNet` | `number` | no |
| `totalEmployerCharges` | `number` | no |
| `nbEmployes` | `integer(int32)` | no |
| `calculatedAt` | `string(date-time)` | no |
| `validatedBy` | `string(uuid)` | no |
| `validatedAt` | `string(date-time)` | no |
| `approvedBy` | `string(uuid)` | no |
| `approvedAt` | `string(date-time)` | no |
| `paidAt` | `string(date-time)` | no |
| `closedAt` | `string(date-time)` | no |
| `rejectionReason` | `string` | no |
| `rejectedBy` | `string(uuid)` | no |
| `rejectedAt` | `string(date-time)` | no |

## PayslipLineResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `payElementCode` | `string` | no |
| `libelle` | `string` | no |
| `type` | `string` | no |
| `base` | `number` | no |
| `taux` | `number` | no |
| `montant` | `number` | no |
| `ordreAffichage` | `integer(int32)` | no |

## PendingPageView

| Field | Type | Required |
|---|---|---|
| `items` | `PendingReviewView[]` | no |
| `totalProfiles` | `integer(int32)` | no |
| `totalReviews` | `integer(int32)` | no |
| `page` | `integer(int32)` | no |
| `size` | `integer(int32)` | no |

## PendingResponse

| Field | Type | Required |
|---|---|---|
| `approvalId` | `string(uuid)` | no |
| `choices` | `string[]` | no |
| `fromIp` | `string` | no |
| `fromDevice` | `string` | no |
| `requestedAt` | `string(date-time)` | no |
| `expiresAt` | `string(date-time)` | no |

## PendingReviewView

| Field | Type | Required |
|---|---|---|
| `reviewId` | `string(uuid)` | no |
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `subjectName` | `string` | no |
| `fieldKey` | `string` | no |
| `fieldLabel` | `string` | no |
| `value` | `string` | no |
| `submittedAt` | `string(date-time)` | no |

## Permission

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |

## PermissionDeclaration

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `description` | `string` | no |
| `module` | `string` | no |
| `scope` | `string` | no |

## PermissionDescriptor

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `label` | `string` | no |
| `description` | `string` | no |

## PermissionInput

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |

## PersonalInfoResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `lieuNaissance` | `string` | no |
| `situationMatrimoniale` | `string` | no |
| `typePiece` | `string` | no |
| `numeroPiece` | `string` | no |
| `dateEmissionPiece` | `string(date)` | no |
| `niuFiscal` | `string` | no |
| `permisConduire` | `string` | no |
| `languesParlees` | `string` | no |
| `emailPersonnel` | `string` | no |
| `telephoneDomicile` | `string` | no |
| `whatsapp` | `string` | no |
| `adressePostale` | `string` | no |
| `adresseDomicile` | `string` | no |
| `ville` | `string` | no |
| `region` | `string` | no |
| `codePostal` | `string` | no |

## PhoneLoginChallengeResponse

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `codePreview` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## PhoneLoginConfirmRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |

## PhoneLoginRequest

| Field | Type | Required |
|---|---|---|
| `phoneNumber` | `string` | yes |
| `channel` | `string` | no |

## PhysicalLayoutSnapshot

| Field | Type | Required |
|---|---|---|
| `totalSpaces` | `integer(int32)` | no |
| `activeSpaces` | `integer(int32)` | no |
| `rootSpaces` | `integer(int32)` | no |

## PhysicalLayoutView

| Field | Type | Required |
|---|---|---|
| `totalSpaces` | `integer(int32)` | no |
| `activeSpaces` | `integer(int32)` | no |
| `rootSpaceCount` | `integer(int32)` | no |
| `tree` | `PhysicalSpaceNodeView[]` | no |

## PhysicalSpaceNodeView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `parentSpaceId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `spaceType` | `string` | no |
| `description` | `string` | no |
| `levelNumber` | `integer(int32)` | no |
| `capacity` | `integer(int32)` | no |
| `active` | `boolean` | no |
| `assignedResources` | `integer(int64)` | no |
| `reservedResources` | `integer(int64)` | no |
| `documentCount` | `integer(int32)` | no |
| `children` | `PhysicalSpaceNodeView[]` | no |

## PhysicalSpaceResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `parentSpaceId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `spaceType` | `string` | no |
| `description` | `string` | no |
| `levelNumber` | `integer(int32)` | no |
| `capacity` | `integer(int32)` | no |
| `active` | `boolean` | no |
| `children` | `PhysicalSpaceResponse[]` | no |

## PlaceLotRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `lotId` | `string(uuid)` | no |
| `fromLocationId` | `string(uuid)` | no |
| `toLocationId` | `string(uuid)` | no |
| `toLocationLabel` | `string` | no |
| `quantity` | `number` | yes |

## PlanAccountView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `accountClass` | `string` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## PlanCampaignRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `supervisorActorId` | `string(uuid)` | no |
| `campaignCode` | `string` | yes |
| `campaignType` | `string` | yes |
| `scopeType` | `string` | yes |
| `scheduledAt` | `string(date-time)` | yes |
| `notes` | `string` | no |

## PlanDemandRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | yes |
| `perDay` | `number` | yes |
| `validFrom` | `string(date)` | yes |
| `validTo` | `string(date)` | no |
| `workingDays` | `integer(int32)` | no |
| `source` | `string` | no |
| `note` | `string` | no |

## PlanMfaRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `mfaCode` | `string` | no |

## PlanRequest

| Field | Type | Required |
|---|---|---|
| `steps` | `StepRequest[]` | yes |

## PlanResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `price` | `number` | no |
| `currency` | `string` | no |
| `periodDays` | `integer(int32)` | no |
| `serviceCodes` | `string[]` | no |
| `active` | `boolean` | no |

## PlanTrainingRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `intitule` | `string` | yes |
| `organisme` | `string` | no |
| `dateDebut` | `string(date)` | yes |
| `dateFin` | `string(date)` | no |
| `cout` | `number` | no |
| `nbPlaces` | `integer(int32)` | no |
| `lieu` | `string` | no |
| `dateFinValid` | `boolean` | no |

## PlatformAccessResponse

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `subscribed` | `boolean` | no |
| `planCode` | `string` | no |
| `planName` | `string` | no |
| `planDescription` | `string` | no |
| `planPrice` | `number` | no |
| `planCurrency` | `string` | no |
| `planPeriodDays` | `integer(int32)` | no |
| `planPaidAt` | `string(date-time)` | no |
| `planPaidUntil` | `string(date-time)` | no |
| `planActive` | `boolean` | no |
| `planServiceCodes` | `string[]` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## PlatformView

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `permissions` | `Permission[]` | no |
| `roles` | `DefaultRole[]` | no |

## PodcastCreateDTO

| Field | Type | Required |
|---|---|---|
| `title` | `string` | yes |
| `authorId` | `string(uuid)` | yes |
| `tenantId` | `string(uuid)` | yes |
| `description` | `string` | yes |
| `tags` | `string[]` | yes |
| `transcript` | `string` | yes |
| `domain` | `string` | yes |
| `categories` | `string[]` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `mediaIds` | `string(uuid)[]` | no |

## PodcastEntity

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `publishedAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `contentType` | `string` | no |
| `domain` | `string` | no |
| `ressourceId` | `string(uuid)` | no |
| `audioDuration` | `string` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `audioUrl` | `string` | no |
| `transcript` | `string` | no |
| `listenCount` | `integer(int32)` | no |

## PointOfInterestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `name` | `string` | no |
| `poiType` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |

## PointOfInterestView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `name` | `string` | no |
| `poiType` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `distanceMeters` | `integer(int32)` | no |
| `linkDescription` | `string` | no |

## PointingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `accountId` | `string(uuid)` | no |
| `entryId` | `string(uuid)` | no |
| `notes` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## Policy

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `ceiling` | `number` | no |
| `usedLast24Hours` | `number` | no |
| `approver` | `boolean` | no |

## PolicyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `targetType` | `string` | no |
| `documentCategory` | `string` | no |
| `mandatory` | `boolean` | no |
| `approvalRequired` | `boolean` | no |
| `expiryDays` | `integer(int32)` | no |
| `reviewerResponsibilityType` | `string` | no |

## PortalProfileUpdateRequest

| Field | Type | Required |
|---|---|---|
| `phoneNumber` | `string` | no |
| `website` | `string` | no |
| `preferredChannel` | `string` | no |
| `address` | `string` | no |
| `addressComplement` | `string` | no |
| `postalCode` | `string` | no |
| `city` | `string` | no |
| `country` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `logoUri` | `string` | no |
| `logoUrl` | `string` | no |

## PositionRequest

| Field | Type | Required |
|---|---|---|
| `latitude` | `number` | yes |
| `longitude` | `number` | yes |

## Post

| Field | Type | Required |
|---|---|---|
| `postId` | `string(uuid)` | no |
| `authorId` | `string(uuid)` | no |
| `authorName` | `string` | no |
| `groupId` | `string(uuid)` | no |
| `content` | `string` | no |
| `creationDate` | `string(date-time)` | no |
| `modificationDate` | `string(date-time)` | no |
| `suppressionDate` | `string(date-time)` | no |
| `categoriesIds` | `string(uuid)[]` | no |
| `postLikes` | `string(uuid)[]` | no |
| `postDislikes` | `string(uuid)[]` | no |
| `numberOfLikes` | `integer(int32)` | no |
| `numberOfDislikes` | `integer(int32)` | no |
| `commentCount` | `integer(int64)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## Preparation

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `bomId` | `string(uuid)` | no |
| `bomCode` | `string` | no |
| `required` | `number` | no |
| `fromStock` | `number` | no |
| `launchQuantity` | `number` | no |
| `surplus` | `number` | no |

## PrepareInventoryCampaignRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `warehouseId` | `string(uuid)` | no |
| `physicalSpaceId` | `string(uuid)` | no |
| `supervisorActorId` | `string(uuid)` | no |
| `campaignCode` | `string` | yes |
| `campaignType` | `string` | yes |
| `scopeType` | `string` | yes |
| `scheduledAt` | `string(date-time)` | yes |
| `notes` | `string` | no |

## PresentationView

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `landingPageUrl` | `string` | no |
| `iconId` | `string(uuid)` | no |
| `iconUri` | `string` | no |
| `launchUrl` | `string` | no |
| `pendingLandingPageUrl` | `string` | no |
| `pendingIconId` | `string(uuid)` | no |
| `pendingIconUri` | `string` | no |
| `pendingLaunchUrl` | `string` | no |
| `awaitsReview` | `boolean` | no |
| `reviewNote` | `string` | no |
| `published` | `boolean` | no |
| `publishedAt` | `string(date-time)` | no |
| `lastReachStatus` | `integer(int32)` | no |
| `lastReachableAt` | `string(date-time)` | no |
| `family` | `string` | no |
| `pendingFamily` | `string` | no |

## PriceCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `movementId` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `unitCostBefore` | `number` | no |
| `unitCostAfter` | `number` | no |
| `currency` | `string` | no |
| `averageCostBefore` | `number` | no |
| `averageCostAfter` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `correctedBy` | `string(uuid)` | no |
| `correctedAt` | `string(date-time)` | no |

## PriceListRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `currencyCode` | `string` | yes |
| `priceListType` | `string` | yes |
| `priority` | `integer(int32)` | no |

## ProductLocationResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `locationId` | `string(uuid)` | no |
| `locationLabel` | `string` | no |
| `updatedAt` | `string(date-time)` | no |

## ProductPositionSnapshot

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `sku` | `string` | no |
| `name` | `string` | no |
| `variantLabel` | `string` | no |
| `quantity` | `number` | no |

## ProductPositionView

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `sku` | `string` | no |
| `name` | `string` | no |
| `variantLabel` | `string` | no |
| `onHandQuantity` | `number` | no |

## ProductReqRequest

| Field | Type | Required |
|---|---|---|
| `requiredOrganizationProductId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `uomId` | `string(uuid)` | yes |
| `usageType` | `string` | yes |

## ProductSearchResult

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sku` | `string` | no |
| `name` | `string` | no |
| `familyCode` | `string` | no |
| `variantLabel` | `string` | no |
| `barcode` | `string` | no |
| `description` | `string` | no |
| `unitPrice` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |

## ProductSummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |

## ProductTransformationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `sourceProductId` | `string(uuid)` | no |
| `targetProductId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `sourceQuantity` | `number` | no |
| `targetQuantity` | `number` | no |
| `status` | `string` | no |

## ProductView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `globalCode` | `string` | no |
| `name` | `string` | no |
| `shortDescription` | `string` | no |
| `longDescription` | `string` | no |
| `nature` | `string` | no |
| `articleKind` | `string` | no |
| `lifecycleStatus` | `string` | no |
| `defaultUomId` | `string(uuid)` | no |
| `categoryId` | `string(uuid)` | no |
| `launchDate` | `string(date)` | no |
| `discontinueDate` | `string(date)` | no |

## ProductionCapacity

| Field | Type | Required |
|---|---|---|
| `bomId` | `string(uuid)` | no |
| `bomCode` | `string` | no |
| `outputProductId` | `string(uuid)` | no |
| `maxQuantity` | `number` | no |
| `limitingComponentId` | `string(uuid)` | no |
| `components` | `ComponentCapacity[]` | no |
| `maxWithPreparations` | `number` | no |
| `limitingWithPreparations` | `string(uuid)[]` | no |
| `exact` | `boolean` | no |
| `workshop` | `WorkshopLimit` | no |

## ProductionFeasibility

| Field | Type | Required |
|---|---|---|
| `bomId` | `string(uuid)` | no |
| `outputProductId` | `string(uuid)` | no |
| `requestedQuantity` | `number` | no |
| `feasible` | `boolean` | no |
| `components` | `ComponentRequirement[]` | no |
| `outputs` | `OutputRequirement[]` | no |
| `launchQuantity` | `number` | no |
| `preparations` | `Preparation[]` | no |
| `materials` | `ComponentRequirement[]` | no |
| `feasibleWithPreparations` | `boolean` | no |
| `planFingerprint` | `string` | no |

## ProductionMix

| Field | Type | Required |
|---|---|---|
| `strategy` | `string` | no |
| `valuation` | `string` | no |
| `lines` | `MixLine[]` | no |
| `remaining` | `RemainingMaterial[]` | no |
| `totalUnits` | `number` | no |
| `totalMaterialCost` | `number` | no |
| `note` | `string` | no |

## ProductionOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `bomId` | `string(uuid)` | no |
| `outputProductId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `plannedQuantity` | `number` | no |
| `producedQuantity` | `number` | no |
| `status` | `string` | no |
| `materialCost` | `number` | no |
| `conversionCost` | `number` | no |
| `totalCost` | `number` | no |
| `outputUnitCost` | `number` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## ProductionOutputCorrectionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `lotId` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `quantityBefore` | `number` | no |
| `quantityAfter` | `number` | no |
| `unitCostBefore` | `number` | no |
| `unitCostAfter` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `correctedBy` | `string(uuid)` | no |
| `correctedAt` | `string(date-time)` | no |

## ProductionOutputLotResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productionOrderId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `role` | `string` | no |
| `lotNumber` | `string` | no |
| `quantity` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `stockUomId` | `string(uuid)` | no |
| `stockQuantity` | `number` | no |
| `costSharePercent` | `number` | no |
| `allocatedCost` | `number` | no |
| `unitCost` | `number` | no |
| `qualityStatus` | `string` | no |
| `qualityAssessedAt` | `string(date-time)` | no |
| `qualityComment` | `string` | no |
| `recycledProductId` | `string(uuid)` | no |
| `recycledStockQuantity` | `number` | no |
| `createdAt` | `string(date-time)` | no |

## ProductionProgram

| Field | Type | Required |
|---|---|---|
| `articles` | `Preparation[]` | no |
| `preparations` | `Preparation[]` | no |
| `materials` | `ComponentRequirement[]` | no |
| `feasible` | `boolean` | no |

## ProductionProgramRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `lines` | `Line[]` | yes |

## ProfileStatusView

| Field | Type | Required |
|---|---|---|
| `subjectType` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `displayName` | `string` | no |
| `ownerActorId` | `string(uuid)` | no |
| `fields` | `FieldStatus[]` | no |
| `complete` | `boolean` | no |
| `missingRequired` | `string[]` | no |
| `rejected` | `string[]` | no |
| `deadlineAt` | `string(date-time)` | no |
| `blocked` | `boolean` | no |

## ProjectionSnapshot

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `note` | `string` | no |
| `takenBy` | `string(uuid)` | no |
| `takenAt` | `string(date-time)` | no |
| `projection` | `StockProjection` | no |

## ProposePresentationRequest

| Field | Type | Required |
|---|---|---|
| `landingPageUrl` | `string` | no |
| `iconId` | `string(uuid)` | no |
| `launchUrl` | `string` | no |
| `family` | `string` | no |

## ProposedActivityResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `name` | `string` | no |
| `rate` | `number` | no |
| `description` | `string` | no |

## ProspectStats

| Field | Type | Required |
|---|---|---|
| `conversionProbability` | `integer(int32)` | no |
| `potential` | `string` | no |
| `source` | `string` | no |
| `converted` | `boolean` | no |

## ProvisionSellableProductRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `globalCode` | `string` | yes |
| `name` | `string` | yes |
| `shortDescription` | `string` | no |
| `productNature` | `string` | no |
| `uomCode` | `string` | no |
| `variantName` | `string` | no |
| `barcode` | `string` | no |
| `imageUri` | `string` | no |
| `unitPrice` | `number` | no |
| `currency` | `string` | no |
| `cost` | `number` | no |
| `quantity` | `number` | no |
| `familyCode` | `string` | no |
| `categoryCode` | `string` | no |
| `minStockLevel` | `integer(int32)` | no |
| `maxStockLevel` | `integer(int32)` | no |
| `allowedSaleSizes` | `SaleSize[]` | no |

## ProvisionedClientApplicationResponse

| Field | Type | Required |
|---|---|---|
| `clientApplication` | `ClientApplicationResponse` | no |
| `clientSecret` | `string` | no |

## PublicClientApplication

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `name` | `string` | no |
| `accessServiceCode` | `string` | no |
| `accessServiceCodes` | `string[]` | no |
| `signInTitle` | `string` | no |
| `signInMessage` | `string` | no |

## PublicContentInfo

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `contentType` | `string` | no |
| `domain` | `string` | no |
| `publishedAt` | `string(date-time)` | no |

## PublicNewsletterResponse

| Field | Type | Required |
|---|---|---|
| `titre` | `string` | no |
| `description` | `string` | no |
| `authorNom` | `string` | no |
| `authorPrenom` | `string` | no |

## PublicOrganizationBrandingResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `name` | `string` | no |
| `logoUrl` | `string` | no |

## PublicSignUpRequest

| Field | Type | Required |
|---|---|---|
| `tenantId` | `string(uuid)` | no |
| `signUpSelectionToken` | `string` | no |
| `contextId` | `string` | no |
| `firstName` | `string` | yes |
| `lastName` | `string` | yes |
| `username` | `string` | yes |
| `email` | `string` | yes |
| `phoneNumber` | `string` | no |
| `password` | `string` | no |
| `socialProvider` | `string` | no |
| `externalSubject` | `string` | no |
| `captchaVerificationToken` | `string` | no |
| `accountType` | `string` | no |
| `businessType` | `string` | no |
| `onboardingData` | `object` | no |

## PurchaseOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `poNumber` | `string` | no |
| `supplierId` | `string(uuid)` | no |
| `supplierName` | `string` | no |
| `supplierAddress` | `string` | no |
| `status` | `string` | no |
| `notes` | `string` | no |
| `lines` | `LineItemResponse[]` | no |
| `totalHt` | `number` | no |
| `totalTva` | `number` | no |
| `totalTtc` | `number` | no |
| `retenueAir` | `number` | no |
| `retenueIr` | `number` | no |
| `netAPayer` | `number` | no |

## PurchaseRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `challengeToken` | `string` | no |
| `mfaCode` | `string` | no |

## QrCompleteRequest

| Field | Type | Required |
|---|---|---|
| `secret` | `string` | no |

## QualityCharacteristic

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `label` | `string` | no |
| `kind` | `string` | no |
| `unit` | `string` | no |
| `minimum` | `number` | no |
| `maximum` | `number` | no |
| `required` | `boolean` | no |
| `active` | `boolean` | no |

## QualityMeasurement

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `lotId` | `string(uuid)` | no |
| `characteristicId` | `string(uuid)` | no |
| `label` | `string` | no |
| `unit` | `string` | no |
| `minimum` | `number` | no |
| `maximum` | `number` | no |
| `value` | `number` | no |
| `conforming` | `boolean` | no |
| `note` | `string` | no |
| `measuredBy` | `string(uuid)` | no |
| `measuredAt` | `string(date-time)` | no |

## QuestionRequest

| Field | Type | Required |
|---|---|---|
| `productOfferingId` | `string(uuid)` | yes |
| `question` | `string` | yes |

## RankRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | yes |
| `rank` | `integer(int32)` | no |
| `reason` | `string` | yes |

## RatingRequest

| Field | Type | Required |
|---|---|---|
| `direction` | `string` | no |
| `score` | `integer(int32)` | no |
| `feedback` | `string` | no |

## Ratings

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `entityType` | `string` | no |
| `userId` | `string(uuid)` | no |
| `likeCount` | `integer(int32)` | no |
| `dislikeCount` | `integer(int32)` | no |
| `score` | `integer(int32)` | no |
| `entityId` | `string(uuid)` | no |
| `feedback` | `string` | no |
| `evaluationDate` | `string(date-time)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## ReactionResponse

| Field | Type | Required |
|---|---|---|
| `likes` | `integer(int32)` | no |
| `dislike` | `integer(int32)` | no |

## ReasonRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## Receipt

| Field | Type | Required |
|---|---|---|
| `kind` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |

## ReceiptCorrection

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `kind` | `string` | no |
| `subjectId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `quantityBefore` | `number` | no |
| `quantityAfter` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `correctedBy` | `string(uuid)` | no |
| `correctedAt` | `string(date-time)` | no |

## ReceiptResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `receiptNumber` | `string` | no |
| `poId` | `string(uuid)` | no |
| `poNumber` | `string` | no |
| `agencyId` | `string(uuid)` | no |
| `supplierName` | `string` | no |
| `status` | `string` | no |
| `stockPosted` | `boolean` | no |
| `receivedAt` | `string(date)` | no |
| `note` | `string` | no |
| `lines` | `LineItemResponse[]` | no |

## ReceiveCodeAnnouncementResponse

| Field | Type | Required |
|---|---|---|
| `walletId` | `string(uuid)` | no |
| `recipientName` | `string` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |
| `expiresAt` | `string(date-time)` | no |
| `amountFixed` | `boolean` | no |

## ReceiveCodeRequest

| Field | Type | Required |
|---|---|---|
| `validitySeconds` | `integer(int32)` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |

## ReceiveCodeResponse

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `expiresAt` | `string(date-time)` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |

## ReceiveFromSupplierRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `unitCost` | `number` | no |
| `currency` | `string` | no |
| `supplierThirdPartyId` | `string(uuid)` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | yes |
| `expiresAt` | `string(date-time)` | no |
| `lotCode` | `string` | no |

## ReceiveTransferRequest

| Field | Type | Required |
|---|---|---|
| `countedQuantity` | `number` | no |
| `note` | `string` | no |

## ReconciliationMatchResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `statementLineId` | `string(uuid)` | no |
| `matchedEntityType` | `string` | no |
| `matchedEntityId` | `string(uuid)` | no |
| `matchDate` | `string(date-time)` | no |
| `matchType` | `string` | no |
| `matchedBy` | `string(uuid)` | no |
| `unmatchedAt` | `string(date-time)` | no |
| `active` | `boolean` | no |

## ReconciliationSuggestionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `matchedEntityType` | `string` | no |
| `matchedEntityId` | `string(uuid)` | no |
| `matchedEntityReference` | `string` | no |
| `matchedEntityLabel` | `string` | no |
| `amount` | `number` | no |
| `matchedAt` | `string(date)` | no |
| `direction` | `string` | no |
| `confidenceScore` | `integer(int32)` | no |
| `matchReasons` | `string[]` | no |

## ReconciliationSummary

| Field | Type | Required |
|---|---|---|
| `statementId` | `string(uuid)` | no |
| `totalLines` | `integer(int32)` | no |
| `unmatchedCount` | `integer(int32)` | no |
| `matchedCount` | `integer(int32)` | no |
| `ignoredCount` | `integer(int32)` | no |
| `unmatchedAmount` | `number` | no |
| `matchedAmount` | `number` | no |

## RecordBankSettlementRequest

| Field | Type | Required |
|---|---|---|
| `bankAccountId` | `string(uuid)` | yes |
| `settlementNumber` | `string` | no |
| `paymentMethod` | `string` | no |
| `amount` | `number` | yes |
| `reference` | `string` | no |
| `paidAt` | `string(date-time)` | no |

## RecordCashierPaymentRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | yes |
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `syncAccountingSettlement` | `boolean` | no |

## RecordLocationObservationRequest

| Field | Type | Required |
|---|---|---|
| `latitude` | `number(double)` | yes |
| `longitude` | `number(double)` | yes |

## RecordMaintenanceRequest

| Field | Type | Required |
|---|---|---|
| `maintenanceType` | `string` | yes |
| `description` | `string` | yes |
| `status` | `string` | no |

## RecordMovementRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `movementType` | `string` | yes |
| `quantity` | `number` | yes |
| `unitCost` | `number` | no |
| `currency` | `string` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | yes |
| `lotId` | `string(uuid)` | no |
| `lotCode` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## RecordNetworkObservationRequest

| Field | Type | Required |
|---|---|---|
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## RecordResultsRequest

| Field | Type | Required |
|---|---|---|
| `results` | `ResultRequest[]` | yes |

## RecordStockMovementRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `thirdPartyId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `sourceDocumentType` | `string` | no |
| `sourceDocumentNumber` | `string` | no |
| `movementType` | `string` | yes |
| `quantity` | `number` | yes |

## RecordTransformationRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `sourceProductId` | `string(uuid)` | yes |
| `targetProductId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | no |
| `sourceQuantity` | `number` | yes |
| `targetQuantity` | `number` | yes |

## RecoveryCodesResponse

| Field | Type | Required |
|---|---|---|
| `recoveryCodes` | `string[]` | no |

## RecoveryRequest

| Field | Type | Required |
|---|---|---|
| `principal` | `string` | no |
| `password` | `string` | no |

## RecoveryResponse

| Field | Type | Required |
|---|---|---|
| `unlocksAt` | `string(date-time)` | no |

## Redacteur

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `email` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `processedAt` | `string(date-time)` | no |
| `rejectionReason` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |

## RedacteurCreationRequest

| Field | Type | Required |
|---|---|---|
| `nom` | `string` | yes |
| `prenom` | `string` | yes |
| `email` | `string(email)` | yes |

## RedacteurRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `email` | `string` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `processedAt` | `string(date-time)` | no |
| `rejectionReason` | `string` | no |

## RedacteurResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `email` | `string` | no |
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `password` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## RedirectUrisResponse

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `redirectUris` | `string[]` | no |
| `pendingRedirectUris` | `string[]` | no |

## RedirectUrisView

| Field | Type | Required |
|---|---|---|
| `clientApplicationId` | `string(uuid)` | no |
| `clientId` | `string` | no |
| `name` | `string` | no |
| `status` | `string` | no |
| `redirectUris` | `string[]` | no |
| `pendingRedirectUris` | `string[]` | no |

## RefreshTokenRequest

| Field | Type | Required |
|---|---|---|
| `refreshToken` | `string` | yes |

## RefreshTokenResponse

| Field | Type | Required |
|---|---|---|
| `accessToken` | `string` | no |
| `refreshToken` | `string` | no |
| `tokenType` | `string` | no |
| `accessExpiresInSeconds` | `integer(int64)` | no |
| `refreshExpiresInSeconds` | `integer(int64)` | no |
| `refreshExpiresAt` | `string(date-time)` | no |

## RegisterAccountConnectorTypeRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |

## RegisterAccountSubTypeRequest

| Field | Type | Required |
|---|---|---|
| `accountTypeId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `libelle` | `string` | yes |
| `description` | `string` | no |
| `peutEmettreCheques` | `boolean` | no |
| `peutRecevoirCheques` | `boolean` | no |
| `peutTransactionsEspeces` | `boolean` | no |
| `decouvertAutorise` | `boolean` | no |
| `ordreAffichage` | `integer(int32)` | no |

## RegisterAccountTypeRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `libelle` | `string` | yes |
| `description` | `string` | no |
| `peutEmettreCheques` | `boolean` | no |
| `peutRecevoirCheques` | `boolean` | no |
| `peutTransactionsEspeces` | `boolean` | no |
| `decouvertAutorise` | `boolean` | no |
| `decouvertParDefaut` | `number` | no |
| `ordreAffichage` | `integer(int32)` | no |

## RegisterBankAccountRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankThirdPartyId` | `string(uuid)` | no |
| `ownerThirdPartyId` | `string(uuid)` | no |
| `bankName` | `string` | yes |
| `accountNumber` | `string` | yes |
| `iban` | `string` | yes |
| `currency` | `string` | yes |
| `label` | `string` | no |

## RegisterBankRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `swiftCode` | `string` | no |
| `bankCode` | `string` | no |
| `country` | `string` | no |
| `address` | `string` | no |
| `bankCategoryId` | `string(uuid)` | no |

## RegisterBankStatementRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `statementNumber` | `string` | no |
| `statementDate` | `string(date)` | yes |
| `openingBalance` | `number` | yes |
| `closingBalance` | `number` | yes |

## RegisterBankTransactionRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | no |
| `transactionType` | `string` | yes |
| `transactionDate` | `string(date)` | yes |
| `amount` | `number` | yes |
| `description` | `string` | yes |
| `valueDate` | `string(date)` | no |
| `externalReference` | `string` | no |
| `partnerId` | `string(uuid)` | no |
| `partnerName` | `string` | no |

## RegisterCheckPaymentRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `checkType` | `string` | no |
| `checkNumber` | `string` | no |
| `amount` | `number` | yes |
| `currency` | `string` | no |
| `partnerName` | `string` | no |
| `partnerId` | `string(uuid)` | no |
| `issueDate` | `string(date)` | no |
| `dueDate` | `string(date)` | no |
| `receiptDate` | `string(date)` | no |
| `issuerBank` | `string` | no |
| `imageUrl` | `string` | no |
| `description` | `string` | no |
| `checkbookId` | `string(uuid)` | no |

## RegisterCheckbookRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `prefix` | `string` | yes |
| `type` | `string` | no |
| `startNumber` | `integer(int64)` | no |
| `numberOfPages` | `integer(int32)` | no |

## RegisterExternalServiceRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |

## RegisterInvoiceSettlementRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `bankAccountId` | `string(uuid)` | yes |
| `invoiceId` | `string(uuid)` | yes |
| `settlementNumber` | `string` | no |
| `paymentMethod` | `string` | yes |
| `amount` | `number` | yes |
| `operationDate` | `string(date)` | no |

## RegisterMaterialResourceRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `resourceCode` | `string` | yes |
| `name` | `string` | yes |
| `category` | `string` | yes |
| `serialNumber` | `string` | yes |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## RegisterRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `supplierCode` | `string` | yes |

## RegisterSalesReturnRequest

| Field | Type | Required |
|---|---|---|
| `lines` | `Line[]` | yes |
| `reason` | `string` | no |

## RegisterTransactionTypeRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `inbound` | `boolean` | no |
| `category` | `string` | no |
| `description` | `string` | no |

## RegisterUserRequest

| Field | Type | Required |
|---|---|---|
| `actorId` | `string(uuid)` | no |
| `username` | `string` | yes |
| `email` | `string` | yes |
| `phoneNumber` | `string` | no |
| `password` | `string` | no |
| `authProvider` | `string` | yes |
| `externalSubject` | `string` | no |

## RegistrationRequest

| Field | Type | Required |
|---|---|---|
| `challengeId` | `string(uuid)` | no |
| `response` | `string` | no |
| `label` | `string` | no |

## RegularOpeningHoursRequest

| Field | Type | Required |
|---|---|---|
| `rules` | `UpsertOpeningHoursRequest[]` | yes |

## RejectLeaveRequest

| Field | Type | Required |
|---|---|---|
| `commentaire` | `string` | no |

## RejectLoanRequest

| Field | Type | Required |
|---|---|---|
| `motif` | `string` | no |

## RejectMaterialRequestRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## RejectPayload

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## RejectRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## RejectRunRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## RejectTimesheetRequest

| Field | Type | Required |
|---|---|---|
| `comment` | `string` | no |

## RejectTrainingRequestRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | yes |

## RejectionRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## RelationRequest

| Field | Type | Required |
|---|---|---|
| `sourceProductId` | `string(uuid)` | yes |
| `targetProductId` | `string(uuid)` | yes |
| `relationType` | `string` | yes |

## RelationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sourceProductId` | `string(uuid)` | no |
| `targetProductId` | `string(uuid)` | no |
| `relationType` | `string` | no |
| `priority` | `integer(int32)` | no |

## ReleaseProductionOrderRequest

| Field | Type | Required |
|---|---|---|
| `planFingerprint` | `string` | no |

## RemainingMaterial

| Field | Type | Required |
|---|---|---|
| `componentProductId` | `string(uuid)` | no |
| `remaining` | `number` | no |

## RememberApplicationRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `url` | `string` | yes |
| `organizationId` | `string(uuid)` | no |
| `organizationName` | `string` | no |

## RemitRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## RenameRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | no |

## RenewContractRequest

| Field | Type | Required |
|---|---|---|
| `newDateFin` | `string(date)` | no |

## RenewalOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceOrderId` | `string(uuid)` | no |
| `planCode` | `string` | no |
| `addOnCodes` | `string[]` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `expiresAt` | `string(date-time)` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `status` | `string` | no |
| `upcomingNotificationSentAt` | `string(date-time)` | no |
| `finalNotificationSentAt` | `string(date-time)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## RenewalProcessResult

| Field | Type | Required |
|---|---|---|
| `inspected` | `integer(int32)` | no |
| `due` | `integer(int32)` | no |
| `created` | `integer(int32)` | no |
| `refreshed` | `integer(int32)` | no |
| `activated` | `integer(int32)` | no |
| `failed` | `integer(int32)` | no |
| `skipped` | `integer(int32)` | no |

## ReorderRequest

| Field | Type | Required |
|---|---|---|
| `sortOrder` | `integer(int32)` | no |

## ReplaceRedirectUrisRequest

| Field | Type | Required |
|---|---|---|
| `redirectUris` | `string[]` | no |

## ReplaceRolePermissionsRequest

| Field | Type | Required |
|---|---|---|
| `permissions` | `string[]` | yes |

## ReponseResponse

| Field | Type | Required |
|---|---|---|
| `status` | `string` | no |

## ReportExportView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `reportType` | `string` | no |
| `format` | `string` | no |
| `status` | `string` | no |
| `generatedAt` | `string(date-time)` | no |
| `content` | `string` | no |

## ReportItemDto

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `description` | `string` | no |
| `debit` | `number` | no |
| `credit` | `number` | no |
| `solde` | `number` | no |

## ReportLineItem

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `balance` | `number` | no |

## RequalifyArticleRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `target` | `string` | yes |
| `referenceNumber` | `string` | no |

## RequestLoanAdvanceRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | yes |
| `montant` | `number` | yes |
| `nbEcheances` | `integer(int32)` | no |
| `motif` | `string` | no |

## RequestOwnClientApplicationRequest

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `services` | `string[]` | no |

## RequestRedirectUris

| Field | Type | Required |
|---|---|---|
| `redirectUris` | `string[]` | no |

## RequestTransferRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `sourceAgencyId` | `string(uuid)` | yes |
| `targetAgencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `referenceNumber` | `string` | no |

## RequiredMaterial

| Field | Type | Required |
|---|---|---|
| `inputOrganizationProductId` | `string(uuid)` | no |
| `uomId` | `string(uuid)` | no |
| `requiredQuantity` | `number` | no |

## ReserveMaterialResourceRequest

| Field | Type | Required |
|---|---|---|
| `reserveeType` | `string` | yes |
| `reserveeId` | `string(uuid)` | yes |
| `reason` | `string` | yes |

## ReserveStockRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `reservationType` | `string` | yes |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `quantity` | `number` | yes |
| `expiresAt` | `string(date-time)` | no |

## ReservedMaterial

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |

## ResetPasswordRequest

| Field | Type | Required |
|---|---|---|
| `resetToken` | `string` | yes |
| `newPassword` | `string` | yes |

## ResolveInternalCounterpartyRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `partyType` | `string` | yes |
| `partyId` | `string(uuid)` | yes |

## ResolveRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `productOfferingId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `segmentId` | `string(uuid)` | no |
| `channelId` | `string(uuid)` | no |

## ResolvedPriceView

| Field | Type | Required |
|---|---|---|
| `priceRuleId` | `string(uuid)` | no |
| `priceListId` | `string(uuid)` | no |
| `unitPrice` | `number` | no |
| `currency` | `string` | no |

## ResourceAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `assigneeType` | `string` | no |
| `assigneeId` | `string(uuid)` | no |
| `assignedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `unassignedAt` | `string(date-time)` | no |

## ResourceLocationObservationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `observedAt` | `string(date-time)` | no |

## ResourceNetworkObservationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |
| `observedAt` | `string(date-time)` | no |

## ResourceReqRequest

| Field | Type | Required |
|---|---|---|
| `operationalResourceTypeId` | `string(uuid)` | yes |
| `requiredQuantity` | `number` | yes |

## ResourceReservationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `resourceId` | `string(uuid)` | no |
| `reserveeType` | `string` | no |
| `reserveeId` | `string(uuid)` | no |
| `reason` | `string` | no |
| `reservedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `releasedAt` | `string(date-time)` | no |

## ResourceView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `siteId` | `string(uuid)` | no |
| `resourceCode` | `string` | no |
| `name` | `string` | no |
| `resourceType` | `string` | no |
| `status` | `string` | no |
| `latitude` | `number` | no |
| `longitude` | `number` | no |

## ResultRequest

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | yes |
| `characteristicId` | `string(uuid)` | yes |
| `value` | `number` | no |
| `passed` | `boolean` | no |
| `note` | `string` | no |

## RetireAssetRequest

| Field | Type | Required |
|---|---|---|
| `notes` | `string` | yes |

## RetroactiveResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `originPeriod` | `string` | no |
| `targetPeriod` | `string` | no |
| `reason` | `string` | no |
| `currency` | `string` | no |
| `oldGross` | `number` | no |
| `newGross` | `number` | no |
| `deltaGross` | `number` | no |
| `oldNet` | `number` | no |
| `newNet` | `number` | no |
| `deltaNet` | `number` | no |
| `status` | `string` | no |

## ReviewClientApplicationRequest

| Field | Type | Required |
|---|---|---|
| `note` | `string` | no |

## ReviewDocumentRequest

| Field | Type | Required |
|---|---|---|
| `reviewStatus` | `string` | yes |
| `expiresAt` | `string(date-time)` | no |
| `notes` | `string` | no |

## ReviewNoteRequest

| Field | Type | Required |
|---|---|---|
| `reviewNote` | `string` | no |

## ReviewReconciliationRequest

| Field | Type | Required |
|---|---|---|
| `review` | `string` | yes |

## ReviewRequest

| Field | Type | Required |
|---|---|---|
| `productOfferingId` | `string(uuid)` | yes |
| `rating` | `integer(int32)` | no |
| `title` | `string` | no |
| `comment` | `string` | no |
| `verifiedPurchase` | `boolean` | no |

## ReviewResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `evaluateurPartyId` | `string(uuid)` | no |
| `evaluateurDisplayName` | `string` | no |
| `periode` | `string` | no |
| `noteGlobale` | `number` | no |
| `commentaires` | `string` | no |
| `planAction` | `string` | no |
| `status` | `string` | no |

## ReviewView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productOfferingId` | `string(uuid)` | no |
| `rating` | `integer(int32)` | no |
| `moderationStatus` | `string` | no |

## ReviseSellableProductRequest

| Field | Type | Required |
|---|---|---|
| `unitPrice` | `number` | no |
| `currency` | `string` | no |
| `cost` | `number` | no |
| `familyCode` | `string` | no |
| `categoryCode` | `string` | no |

## RevokeRedirectUrisRequest

| Field | Type | Required |
|---|---|---|
| `redirectUris` | `string[]` | no |

## RhKpiSnapshotResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `effectifTotal` | `integer(int32)` | no |
| `effectifActif` | `integer(int32)` | no |
| `tauxTurnover` | `number` | no |
| `tauxAbsenteisme` | `number` | no |
| `masseSalariale` | `number` | no |
| `couvertureCompetences` | `number` | no |

## RoleInput

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `permissions` | `string[]` | no |

## RoleRef

| Field | Type | Required |
|---|---|---|
| `assignmentId` | `string(uuid)` | no |
| `roleId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `scopeType` | `string` | no |

## RoleResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |
| `organizationId` | `string(uuid)` | no |

## RoleTemplate

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |

## RoleView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationProductId` | `string(uuid)` | no |
| `siteId` | `string(uuid)` | no |
| `roleType` | `string` | no |
| `primary` | `boolean` | no |
| `priority` | `integer(int32)` | no |
| `status` | `string` | no |

## RotateClientApplicationSecretRequest

| Field | Type | Required |
|---|---|---|
| `clientSecret` | `string` | no |

## RoutingPlanRequest

| Field | Type | Required |
|---|---|---|
| `specificationId` | `string(uuid)` | yes |
| `startAt` | `string(date-time)` | no |

## RuleRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `productOfferingId` | `string(uuid)` | yes |
| `priceType` | `string` | yes |
| `unitPrice` | `number` | yes |
| `currency` | `string` | no |

## RunPayrollRequest

| Field | Type | Required |
|---|---|---|
| `period` | `string` | yes |
| `agencyId` | `string(uuid)` | no |
| `runType` | `string` | no |
| `employeeIds` | `string(uuid)[]` | no |

## SaleConfigResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `allowedSaleSizes` | `string[]` | no |
| `vatApplicable` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## SaleSize

| Field | Type | Required |
|---|---|---|
| `size` | `string` | no |
| `unitPrice` | `number` | no |
| `unitPriceWithTax` | `number` | no |
| `minQuantity` | `number` | no |
| `active` | `boolean` | no |
| `isNegotiable` | `boolean` | no |
| `minNegotiationPercentage` | `number` | no |

## SalesAgentCommissionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `salesAgentThirdPartyId` | `string(uuid)` | no |
| `sourceType` | `string` | no |
| `sourceId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `baseAmount` | `number` | no |
| `commissionRate` | `number` | no |
| `commissionAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `paidAt` | `string(date-time)` | no |
| `paymentMethod` | `string` | no |
| `paymentReference` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## SalesAgentProfile

| Field | Type | Required |
|---|---|---|
| `thirdPartyId` | `string(uuid)` | no |
| `agentType` | `string` | no |
| `matricule` | `string` | no |
| `coveredZones` | `string` | no |
| `specializations` | `string` | no |
| `commissionRate` | `number` | no |
| `contractStartDate` | `string(date)` | no |
| `contractEndDate` | `string(date)` | no |
| `empty` | `boolean` | no |

## SalesAgentProfileRequest

| Field | Type | Required |
|---|---|---|
| `agentType` | `string` | no |
| `matricule` | `string` | no |
| `coveredZones` | `string` | no |
| `specializations` | `string` | no |
| `commissionRate` | `number` | no |
| `contractStartDate` | `string(date)` | no |
| `contractEndDate` | `string(date)` | no |

## SalesOrderLineResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `lineAmount` | `number` | no |

## SalesOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `salesAgentThirdPartyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `orderNumber` | `string` | no |
| `quantity` | `number` | no |
| `unitPrice` | `number` | no |
| `totalQuantity` | `number` | no |
| `subtotalAmount` | `number` | no |
| `totalAmount` | `number` | no |
| `currency` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `lines` | `SalesOrderLineResponse[]` | no |

## SalesPointResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `salesPointName` | `string` | no |
| `status` | `string` | no |
| `currency` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## SalesReturnResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `salesOrderId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `customerThirdPartyId` | `string(uuid)` | no |
| `currency` | `string` | no |
| `totalQuantity` | `number` | no |
| `creditAmount` | `number` | no |
| `reason` | `string` | no |
| `returnedAt` | `string(date-time)` | no |
| `lines` | `Line[]` | no |

## SaveClientApplicationPlanRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `allowedServices` | `string[]` | no |

## SaveCommercialPlanRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `targetType` | `string` | no |
| `packCodes` | `string[]` | no |
| `serviceCodes` | `string[]` | no |
| `compatibleAddOnCodes` | `string[]` | no |
| `serviceQuotas` | `CommercialServiceQuota[]` | no |
| `commissionPolicies` | `CommercialCommissionPolicy[]` | no |

## SavePlanRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `price` | `number` | no |
| `currency` | `string` | no |
| `periodDays` | `integer(int32)` | no |
| `serviceCodes` | `string[]` | no |
| `active` | `boolean` | no |
| `challengeToken` | `string` | no |
| `mfaCode` | `string` | no |

## SavePreferenceRequest

| Field | Type | Required |
|---|---|---|
| `userId` | `string(uuid)` | yes |
| `channel` | `string` | yes |
| `enabled` | `boolean` | no |
| `locale` | `string` | no |
| `application` | `string` | no |
| `frequencyMinutes` | `integer(int32)` | no |

## SaveProviderRequest

| Field | Type | Required |
|---|---|---|
| `channel` | `string` | yes |
| `type` | `string` | yes |
| `name` | `string` | yes |
| `defaultProvider` | `boolean` | no |
| `active` | `boolean` | no |
| `configurationJson` | `string` | no |

## SaveReminderRequest

| Field | Type | Required |
|---|---|---|
| `templateCode` | `string` | yes |
| `channel` | `string` | yes |
| `recipientUserId` | `string(uuid)` | no |
| `recipientAddress` | `string` | no |
| `dueAt` | `string(date-time)` | yes |
| `active` | `boolean` | no |
| `variables` | `object` | no |
| `metadata` | `object` | no |

## SaveTemplateRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `channel` | `string` | yes |
| `locale` | `string` | no |
| `subjectTemplate` | `string` | no |
| `bodyTemplate` | `string` | yes |
| `active` | `boolean` | no |
| `nature` | `string` | no |

## ScheduleInterviewRequest

| Field | Type | Required |
|---|---|---|
| `applicationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `dateHeure` | `string(date-time)` | no |
| `lieu` | `string` | no |
| `interviewerPartyId` | `string(uuid)` | no |
| `interviewerDisplayName` | `string` | no |

## SecretRequest

| Field | Type | Required |
|---|---|---|
| `secret` | `string` | yes |

## SectionRequest

| Field | Type | Required |
|---|---|---|
| `parentSectionId` | `string(uuid)` | no |
| `code` | `string` | yes |
| `name` | `string` | yes |
| `displayOrder` | `integer(int32)` | no |

## SecurityEvent

| Field | Type | Required |
|---|---|---|
| `at` | `string(date-time)` | no |
| `action` | `string` | no |
| `label` | `string` | no |
| `remoteIp` | `string` | no |

## SecurityOverview

| Field | Type | Required |
|---|---|---|
| `mfaEnabled` | `boolean` | no |
| `mfaChannel` | `string` | no |
| `recoveryCodesLeft` | `integer(int64)` | no |
| `emailVerified` | `boolean` | no |
| `phoneVerified` | `boolean` | no |
| `openSessions` | `integer(int32)` | no |
| `devices` | `string[]` | no |
| `connectedApplications` | `integer(int64)` | no |
| `lastSignInAt` | `string(date-time)` | no |
| `conseils` | `string[]` | no |

## SelectLoginContextRequest

| Field | Type | Required |
|---|---|---|
| `selectionToken` | `string` | yes |
| `contextId` | `string` | yes |
| `organizationId` | `string(uuid)` | no |

## SelectableSignUpContextResponse

| Field | Type | Required |
|---|---|---|
| `contextId` | `string` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `organizationCode` | `string` | no |
| `organizationName` | `string` | no |
| `organizationType` | `string` | no |

## SellableProduct

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `globalCode` | `string` | no |
| `name` | `string` | no |
| `shortDescription` | `string` | no |
| `variantName` | `string` | no |
| `barcode` | `string` | no |
| `familyCode` | `string` | no |
| `categoryCode` | `string` | no |
| `unitPrice` | `number` | no |
| `currency` | `string` | no |
| `cost` | `number` | no |
| `quantity` | `number` | no |
| `minStockLevel` | `integer(int32)` | no |
| `maxStockLevel` | `integer(int32)` | no |
| `imageUri` | `string` | no |
| `uomCode` | `string` | no |
| `allowedSaleSizes` | `SaleSize[]` | no |
| `lifecycleStatus` | `string` | no |
| `productNature` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## SellerListItemResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `username` | `string` | no |
| `email` | `string` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `role` | `string` | no |
| `agency` | `string` | no |
| `salePoint` | `string` | no |
| `profileImageUrl` | `string` | no |
| `permissions` | `string[]` | no |
| `permittedSaleSizes` | `string[]` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `salesPointId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |

## SendNotificationRequest

| Field | Type | Required |
|---|---|---|
| `recipientUserId` | `string(uuid)` | no |
| `recipientAddress` | `string` | no |
| `channel` | `string` | yes |
| `templateCode` | `string` | no |
| `subject` | `string` | no |
| `body` | `string` | yes |
| `variables` | `object` | no |
| `metadata` | `object` | no |
| `application` | `string` | no |

## ServiceBundleCheckoutRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `clientId` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `idempotencyKey` | `string` | no |

## ServiceBundleCheckoutResponse

| Field | Type | Required |
|---|---|---|
| `orderId` | `string(uuid)` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `status` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `redirectUrl` | `string` | no |
| `providerReference` | `string` | no |

## ServiceBundleOrderResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## ServiceBundleQuoteRequest

| Field | Type | Required |
|---|---|---|
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |

## ServiceBundleQuoteResponse

| Field | Type | Required |
|---|---|---|
| `billingPeriod` | `string` | no |
| `lines` | `ServicePriceResponse[]` | no |
| `subtotal` | `number` | no |
| `discountPercent` | `number` | no |
| `discountAmount` | `number` | no |
| `total` | `number` | no |
| `currency` | `string` | no |

## ServiceEntitlement

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |

## ServicePriceRequest

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `active` | `boolean` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## ServicePriceResponse

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |

## ServicePriceView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `serviceCode` | `string` | no |
| `billingPeriod` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `active` | `boolean` | no |
| `updatedAt` | `string(date-time)` | no |

## ServiceView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `serviceCode` | `string` | no |
| `name` | `string` | no |
| `serviceType` | `string` | no |
| `composite` | `boolean` | no |

## ServiceWorkspaceView

| Field | Type | Required |
|---|---|---|
| `workspaceCode` | `string` | no |
| `displayName` | `string` | no |
| `description` | `string` | no |
| `organizationId` | `string(uuid)` | no |
| `requiredServiceCodes` | `string[]` | no |
| `subscribedServiceCodes` | `string[]` | no |
| `missingServiceCodes` | `string[]` | no |
| `activeAgencyCount` | `integer(int32)` | no |
| `activeOperationalAgencyCount` | `integer(int32)` | no |
| `activeWarehouseCount` | `integer(int32)` | no |
| `assets` | `WorkspaceAssetSummary` | no |
| `inventory` | `WorkspaceInventorySummary` | no |
| `physicalLayout` | `WorkspacePhysicalLayoutSummary` | no |
| `documents` | `WorkspaceDocumentSummary` | no |
| `readiness` | `WorkspaceReadiness` | no |

## SessionCreeeResponse

| Field | Type | Required |
|---|---|---|
| `sessionId` | `string(uuid)` | no |
| `scanUri` | `string` | no |
| `qrPng` | `string` | no |
| `scanSecret` | `string` | no |
| `pollSecret` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## SessionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `salesPointId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `sellerId` | `string(uuid)` | no |
| `type` | `string` | no |
| `status` | `string` | no |
| `openingAmount` | `number` | no |
| `closingAmount` | `number` | no |
| `startTime` | `string(date-time)` | no |
| `endTime` | `string(date-time)` | no |
| `loginTime` | `string(date-time)` | no |
| `logoutTime` | `string(date-time)` | no |
| `locked` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## SetAccessServiceRequest

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | no |
| `serviceCodes` | `string[]` | no |

## SetEmployeePhotoRequest

| Field | Type | Required |
|---|---|---|
| `fileId` | `string(uuid)` | no |

## SetProductLocationRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `locationId` | `string(uuid)` | no |
| `locationLabel` | `string` | yes |

## SetSaleConfigRequest

| Field | Type | Required |
|---|---|---|
| `allowedSaleSizes` | `string[]` | no |
| `vatApplicable` | `boolean` | no |

## ShareDto

| Field | Type | Required |
|---|---|---|
| `role` | `string` | no |
| `walletId` | `string(uuid)` | no |
| `amount` | `number` | no |

## SharedSsoSessionResponse

| Field | Type | Required |
|---|---|---|
| `token` | `string` | no |
| `tokenType` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |

## ShowcaseRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | no |

## ShowcasedProductResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `showcasedAt` | `string(date-time)` | no |

## SignInTextBody

| Field | Type | Required |
|---|---|---|
| `title` | `string` | no |
| `message` | `string` | no |

## SignPayloadRequest

| Field | Type | Required |
|---|---|---|
| `privateKey` | `string` | no |
| `payload` | `string` | no |

## SignatureResponse

| Field | Type | Required |
|---|---|---|
| `signature` | `string` | no |

## SignedUrlResponse

| Field | Type | Required |
|---|---|---|
| `url` | `string` | no |

## SigningPayloadResponse

| Field | Type | Required |
|---|---|---|
| `payload` | `string` | no |

## SiteDocumentSnapshot

| Field | Type | Required |
|---|---|---|
| `totalDocuments` | `integer(int32)` | no |
| `countsByCategory` | `object` | no |

## SiteDocumentView

| Field | Type | Required |
|---|---|---|
| `totalDocuments` | `integer(int32)` | no |
| `countsByCategory` | `object` | no |

## SkillResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `name` | `string` | no |
| `categorie` | `string` | no |
| `description` | `string` | no |

## SnapshotRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `from` | `string(date)` | no |
| `horizonDays` | `integer(int32)` | yes |
| `withDrafts` | `boolean` | no |
| `note` | `string` | no |

## SocialDeclarationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `type` | `string` | no |
| `periode` | `string` | no |
| `format` | `string` | no |
| `statut` | `string` | no |
| `fichierId` | `string(uuid)` | no |
| `generatedAt` | `string(date-time)` | no |
| `submittedAt` | `string(date-time)` | no |

## SocialLink

| Field | Type | Required |
|---|---|---|
| `network` | `string` | no |
| `url` | `string` | no |

## SpecRequest

| Field | Type | Required |
|---|---|---|
| `organizationProductId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |

## SpecView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `specificationType` | `string` | no |
| `status` | `string` | no |
| `standardBatchSize` | `number` | no |
| `revisionNumber` | `integer(int32)` | no |
| `bomId` | `string(uuid)` | no |

## StartClosingRunRequest

| Field | Type | Required |
|---|---|---|
| `periodLabel` | `string` | yes |

## StartRequest

| Field | Type | Required |
|---|---|---|
| `latitude` | `number` | no |
| `longitude` | `number` | no |

## StartSynchronizationJobRequest

| Field | Type | Required |
|---|---|---|
| `domain` | `string` | yes |

## StatementLineResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `statementId` | `string(uuid)` | no |
| `lineNumber` | `integer(int32)` | no |
| `reference` | `string` | no |
| `transactionDate` | `string(date)` | no |
| `valueDate` | `string(date)` | no |
| `amount` | `number` | no |
| `direction` | `string` | no |
| `description` | `string` | no |
| `partnerName` | `string` | no |
| `partnerAccount` | `string` | no |
| `balanceAfter` | `number` | no |
| `reconciliationStatus` | `string` | no |
| `ignoredReason` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## StatementLineView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `statementId` | `string(uuid)` | no |
| `reference` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `direction` | `string` | no |
| `status` | `string` | no |
| `reconciled` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## StatementUploadResponse

| Field | Type | Required |
|---|---|---|
| `statement` | `BankStatementResponse` | no |
| `linesImported` | `integer(int32)` | no |
| `lines` | `StatementLineResponse[]` | no |
| `closingBalanceVerified` | `boolean` | no |

## StepLossRequest

| Field | Type | Required |
|---|---|---|
| `lossId` | `string(uuid)` | yes |
| `stepId` | `string(uuid)` | yes |
| `productId` | `string(uuid)` | yes |
| `destination` | `string` | yes |
| `quantity` | `number` | yes |
| `reason` | `string` | yes |
| `observedAt` | `string(date-time)` | no |

## StepLossResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `orderId` | `string(uuid)` | no |
| `stepId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `destination` | `string` | no |
| `quantity` | `number` | no |
| `cost` | `number` | no |
| `reason` | `string` | no |
| `observedAt` | `string(date-time)` | no |
| `recordedBy` | `string(uuid)` | no |
| `recordedAt` | `string(date-time)` | no |

## StepMaterial

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `plannedQuantity` | `number` | no |
| `percentage` | `number` | no |

## StepRequest

| Field | Type | Required |
|---|---|---|
| `sequence` | `integer(int32)` | no |
| `label` | `string` | yes |
| `plannedStart` | `string(date-time)` | no |
| `plannedEnd` | `string(date-time)` | no |

## StepView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `sequence` | `integer(int32)` | no |
| `label` | `string` | no |
| `plannedStart` | `string(date-time)` | no |
| `plannedEnd` | `string(date-time)` | no |
| `resourceId` | `string(uuid)` | no |
| `status` | `string` | no |
| `predecessorStepIds` | `string(uuid)[]` | no |
| `startedAt` | `string(date-time)` | no |
| `pausedAt` | `string(date-time)` | no |
| `accumulatedPauseSeconds` | `integer(int64)` | no |
| `activeElapsedSeconds` | `integer(int64)` | no |
| `progressPercent` | `integer(int32)` | no |
| `pausedByOrder` | `boolean` | no |
| `outputProductId` | `string(uuid)` | no |
| `plannedOutputQuantity` | `number` | no |
| `materials` | `StepMaterial[]` | no |

## StockBalanceResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `onHandQuantity` | `number` | no |
| `reservedQuantity` | `number` | no |
| `availableQuantity` | `number` | no |
| `averageUnitCost` | `number` | no |
| `currency` | `string` | no |
| `setAsideQuantity` | `number` | no |

## StockLevelsRequest

| Field | Type | Required |
|---|---|---|
| `minStockLevel` | `integer(int32)` | no |
| `maxStockLevel` | `integer(int32)` | no |

## StockMovementPostingView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `movementReference` | `string` | no |
| `movementType` | `string` | no |
| `valuationAmount` | `number` | no |
| `currency` | `string` | no |
| `createdAt` | `string(date-time)` | no |

## StockMovementResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `movementType` | `string` | no |
| `quantity` | `number` | no |
| `unitCost` | `number` | no |
| `currency` | `string` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `counterpartyAgencyId` | `string(uuid)` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `occurredAt` | `string(date-time)` | no |
| `expiresAt` | `string(date-time)` | no |
| `correctable` | `boolean` | no |

## StockProjection

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `from` | `string(date)` | no |
| `horizonDays` | `integer(int32)` | no |
| `fingerprint` | `string` | no |
| `lines` | `Line[]` | no |

## StockReservationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `reservationType` | `string` | no |
| `referenceType` | `string` | no |
| `referenceId` | `string(uuid)` | no |
| `reservedQuantity` | `number` | no |
| `consumedQuantity` | `number` | no |
| `remainingQuantity` | `number` | no |
| `status` | `string` | no |
| `expiresAt` | `string(date-time)` | no |

## StockRuleRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | no |
| `stockStep` | `number` | no |
| `lotRequired` | `boolean` | no |
| `shelfLifeDays` | `integer(int32)` | no |
| `controlOnReceipt` | `boolean` | no |

## StockRuleResponse

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `own` | `StockRuleValues` | no |
| `effective` | `StockRuleValues` | no |

## StockRuleValues

| Field | Type | Required |
|---|---|---|
| `stockStep` | `number` | no |
| `lotRequired` | `boolean` | no |
| `shelfLifeDays` | `number` | no |
| `controlOnReceipt` | `boolean` | no |

## StockTransferResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceAgencyId` | `string(uuid)` | no |
| `targetAgencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `quantity` | `number` | no |
| `referenceNumber` | `string` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `createdByUserId` | `string(uuid)` | no |
| `createdByName` | `string` | no |
| `receivedQuantity` | `number` | no |
| `discrepancyNote` | `string` | no |

## StockTransformationResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `status` | `string` | no |
| `occurredAt` | `string(date-time)` | no |
| `inputs` | `Line[]` | no |
| `outputs` | `Line[]` | no |

## StoredFile

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `publicUrl` | `string` | no |
| `fileName` | `string` | no |
| `contentType` | `string` | no |
| `size` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |
| `analysisStatus` | `string` | no |
| `analysisReason` | `string` | no |
| `fileDocumentType` | `string` | no |

## StoredFileResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `uploadedByUserId` | `string(uuid)` | no |
| `fileName` | `string` | no |
| `contentType` | `string` | no |
| `size` | `integer(int64)` | no |
| `documentType` | `string` | no |
| `analysisStatus` | `string` | no |
| `analysisReason` | `string` | no |
| `visibility` | `string` | no |

## SubServiceRequest

| Field | Type | Required |
|---|---|---|
| `requiredServiceId` | `string(uuid)` | yes |
| `quantity` | `integer(int32)` | no |
| `executionMode` | `string` | yes |

## SubServiceView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `requiredServiceId` | `string(uuid)` | no |
| `quantity` | `integer(int32)` | no |
| `executionMode` | `string` | no |

## SubmissionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `platformCode` | `string` | no |
| `platformName` | `string` | no |
| `clientApplicationId` | `string(uuid)` | no |
| `clientApplicationName` | `string` | no |
| `submittedBy` | `string(uuid)` | no |
| `status` | `string` | no |
| `permissions` | `Permission[]` | no |
| `roles` | `DefaultRole[]` | no |
| `submittedAt` | `string(date-time)` | no |
| `reviewedAt` | `string(date-time)` | no |
| `reviewNote` | `string` | no |

## SubmitCampaignRequest

| Field | Type | Required |
|---|---|---|
| `variancePercent` | `number` | yes |

## SubmitChangeRequest

| Field | Type | Required |
|---|---|---|
| `action` | `string` | no |
| `payload` | `string` | no |

## SubmitLeaveRequest

| Field | Type | Required |
|---|---|---|
| `employeeId` | `string(uuid)` | no |
| `type` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `motif` | `string` | no |
| `justificatifFileId` | `string(uuid)` | no |

## SubmitMyCertificateRequest

| Field | Type | Required |
|---|---|---|
| `typeCertificat` | `string` | yes |
| `dateEmission` | `string(date)` | yes |
| `dateExpiration` | `string(date)` | yes |
| `fichierId` | `string(uuid)` | no |

## SubmitRequest

| Field | Type | Required |
|---|---|---|
| `platformCode` | `string` | yes |
| `platformName` | `string` | yes |
| `permissions` | `PermissionInput[]` | no |
| `roles` | `RoleInput[]` | no |

## SubmitReviewRequest

| Field | Type | Required |
|---|---|---|
| `noteGlobale` | `number` | yes |
| `commentaires` | `string` | no |
| `planAction` | `string` | no |

## SubscribeOrganizationServiceRequest

| Field | Type | Required |
|---|---|---|
| `serviceCode` | `string` | yes |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## SubscribeRequest

| Field | Type | Required |
|---|---|---|
| `email` | `string(email)` | yes |

## SubscribeToApplicationRequest

| Field | Type | Required |
|---|---|---|
| `clientId` | `string` | yes |
| `planCode` | `string` | no |

## SubscriptionDetailsRequest

| Field | Type | Required |
|---|---|---|
| `billingPeriod` | `string` | yes |
| `billingInterval` | `integer(int32)` | no |
| `autoRenew` | `boolean` | no |
| `trialPeriodSeconds` | `integer(int64)` | no |
| `gracePeriodSeconds` | `integer(int64)` | no |
| `seatLimit` | `integer(int32)` | no |
| `usageQuota` | `number` | no |
| `cancellationMode` | `string` | yes |

## SubscriptionProductDetails

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `billingPeriod` | `string` | no |
| `billingInterval` | `integer(int32)` | no |
| `autoRenew` | `boolean` | no |
| `trialPeriodSeconds` | `integer(int64)` | no |
| `gracePeriodSeconds` | `integer(int64)` | no |
| `seatLimit` | `integer(int32)` | no |
| `usageQuota` | `number` | no |
| `cancellationMode` | `string` | no |
| `seatLimited` | `boolean` | no |

## SubscriptionResponse

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `planCode` | `string` | no |
| `paidAt` | `string(date-time)` | no |
| `paidUntil` | `string(date-time)` | no |
| `active` | `boolean` | no |

## SubscriptionView

| Field | Type | Required |
|---|---|---|
| `organizationName` | `string` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |

## SupplierStats

| Field | Type | Required |
|---|---|---|
| `paymentMode` | `string` | no |
| `mainProductType` | `string` | no |
| `deliveryLeadTime` | `string` | no |
| `certification` | `string` | no |

## SupplierView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `supplierCode` | `string` | no |
| `status` | `string` | no |
| `leadTimeSeconds` | `integer(int64)` | no |

## SupplyPriority

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `rank` | `integer(int32)` | no |
| `reason` | `string` | no |
| `decidedBy` | `string(uuid)` | no |
| `decidedAt` | `string(date-time)` | no |

## SupportPlanRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `name` | `string` | yes |
| `supportLevel` | `string` | yes |

## SuspendRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## SwitchContextRequest

| Field | Type | Required |
|---|---|---|
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `clientId` | `string` | no |

## SyncDocumentToAccountingRequest

| Field | Type | Required |
|---|---|---|
| `invoiceNumber` | `string` | no |
| `postInvoice` | `boolean` | no |

## SyncTokenResponse

| Field | Type | Required |
|---|---|---|
| `token` | `string` | no |

## SynchronizationJobView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `domain` | `string` | no |
| `status` | `string` | no |
| `startedAt` | `string(date-time)` | no |
| `completedAt` | `string(date-time)` | no |
| `summary` | `string` | no |

## SystemAuditEntry

Type: `object`

## SystemAuditResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `actorUserId` | `string(uuid)` | no |
| `action` | `string` | no |
| `targetType` | `string` | no |
| `targetId` | `string` | no |
| `payloadSummary` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `requestId` | `string` | no |
| `clientApplicationId` | `string` | no |
| `remoteIp` | `string` | no |
| `httpMethod` | `string` | no |
| `httpPath` | `string` | no |
| `integrityHash` | `string` | no |

## TagCreateDTO

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |
| `description` | `string` | no |
| `categoryId` | `string(uuid)` | no |

## TagEntity

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `name` | `string` | no |
| `description` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `categoryId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |

## TangibleDetails

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `netWeight` | `number` | no |
| `grossWeight` | `number` | no |
| `weightUomId` | `string(uuid)` | no |
| `length` | `number` | no |
| `width` | `number` | no |
| `height` | `number` | no |
| `dimensionUomId` | `string(uuid)` | no |
| `countryOfOrigin` | `string` | no |
| `shelfLifeSeconds` | `integer(int64)` | no |
| `perishabilityType` | `string` | no |
| `hazardousMaterial` | `boolean` | no |
| `recyclable` | `boolean` | no |

## TangibleDetailsRequest

| Field | Type | Required |
|---|---|---|
| `netWeight` | `number` | no |
| `grossWeight` | `number` | no |
| `weightUomId` | `string(uuid)` | no |
| `length` | `number` | no |
| `width` | `number` | no |
| `height` | `number` | no |
| `dimensionUomId` | `string(uuid)` | no |
| `countryOfOrigin` | `string` | no |
| `shelfLifeSeconds` | `integer(int64)` | no |
| `perishabilityType` | `string` | no |
| `hazardousMaterial` | `boolean` | no |
| `recyclable` | `boolean` | no |

## TargetView

| Field | Type | Required |
|---|---|---|
| `targetType` | `string` | no |
| `targetId` | `string(uuid)` | no |
| `at` | `string(date-time)` | no |
| `status` | `string` | no |

## Tax

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `rate` | `number` | no |
| `accountingAccount` | `string` | no |
| `active` | `boolean` | no |

## TaxBracketTableResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `countryCode` | `string` | no |
| `effectiveFrom` | `string(date)` | no |
| `effectiveTo` | `string(date)` | no |
| `active` | `boolean` | no |
| `brackets` | `BracketLine[]` | no |

## TaxDeclarationView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `taxType` | `string` | no |
| `periodLabel` | `string` | no |
| `taxableBase` | `number` | no |
| `taxAmount` | `number` | no |
| `status` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `submittedAt` | `string(date-time)` | no |

## TaxDefinitionView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `rate` | `number` | no |
| `active` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## TerminateContractRequest

| Field | Type | Required |
|---|---|---|
| `motif` | `string` | no |

## TerminateEmployeeRequest

| Field | Type | Required |
|---|---|---|
| `terminationDate` | `string(date)` | no |
| `reason` | `string` | no |

## TextRequest

| Field | Type | Required |
|---|---|---|
| `text` | `string` | no |

## ThirdParty

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `partyRef` | `PartyRef` | no |
| `code` | `string` | no |
| `roles` | `string[]` | no |
| `prospect` | `boolean` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `lastContactedAt` | `string(date-time)` | no |
| `nextFollowUpAt` | `string(date-time)` | no |
| `followUpStatus` | `string` | no |
| `active` | `boolean` | no |
| `convertedAt` | `string(date-time)` | no |
| `type` | `string` | no |
| `legalForm` | `string` | no |
| `uniqueIdentificationNumber` | `string` | no |
| `tradeRegistrationNumber` | `string` | no |
| `name` | `string` | no |
| `acronym` | `string` | no |
| `longName` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `accountingAccountNumbers` | `string[]` | no |
| `authorizedPaymentMethods` | `string[]` | no |
| `authorizedCreditLimit` | `number` | no |
| `maxDiscountRate` | `number` | no |
| `vatSubject` | `boolean` | no |
| `operationsBalance` | `number` | no |
| `openingBalance` | `number` | no |
| `payTermNumber` | `integer(int32)` | no |
| `payTermType` | `string` | no |
| `thirdPartyFamily` | `string` | no |
| `classification` | `string` | no |
| `taxNumber` | `string` | no |
| `loyaltyPoints` | `integer(int32)` | no |
| `loyaltyPointsUsed` | `integer(int32)` | no |
| `loyaltyPointsExpired` | `integer(int32)` | no |
| `deletedAt` | `string(date-time)` | no |
| `shortName` | `string` | no |
| `description` | `string` | no |
| `accountingAccount` | `string` | no |
| `bankAccountNumber` | `string` | no |
| `tradeRegistryNumber` | `string` | no |
| `vatNumber` | `string` | no |
| `businessSector` | `string` | no |
| `companySize` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `website` | `string` | no |
| `preferredChannel` | `string` | no |
| `logoUrl` | `string` | no |
| `notes` | `string` | no |
| `fax` | `string` | no |
| `contact` | `string` | no |
| `address` | `string` | no |
| `addressComplement` | `string` | no |
| `postalCode` | `string` | no |
| `city` | `string` | no |
| `country` | `string` | no |
| `linkedMemberId` | `string(uuid)` | no |
| `linkedOrganizationId` | `string(uuid)` | no |
| `qualificationManual` | `boolean` | no |
| `salesAgentProfile` | `SalesAgentProfile` | no |
| `internal` | `boolean` | no |

## ThirdPartyBankAccountRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |
| `bankName` | `string` | yes |
| `iban` | `string` | yes |
| `swiftBic` | `string` | no |
| `currency` | `string` | no |
| `primary` | `boolean` | no |

## ThirdPartyBankAccountResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `thirdPartyId` | `string(uuid)` | no |
| `label` | `string` | no |
| `bankName` | `string` | no |
| `iban` | `string` | no |
| `swiftBic` | `string` | no |
| `currency` | `string` | no |
| `primary` | `boolean` | no |

## ThirdPartyFollowUpRequest

| Field | Type | Required |
|---|---|---|
| `contactedAt` | `string(date-time)` | no |
| `nextFollowUpAt` | `string(date-time)` | no |

## ThirdPartyQualificationRequest

| Field | Type | Required |
|---|---|---|
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |

## ThirdPartyResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `partyType` | `string` | no |
| `partyId` | `string(uuid)` | no |
| `code` | `string` | no |
| `enabled` | `boolean` | no |
| `referenceCode` | `string` | no |
| `displayName` | `string` | no |
| `roles` | `string[]` | no |
| `prospect` | `boolean` | no |
| `accountingAccount` | `string` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `lastContactedAt` | `string(date-time)` | no |
| `nextFollowUpAt` | `string(date-time)` | no |
| `followUpStatus` | `string` | no |
| `active` | `boolean` | no |
| `convertedAt` | `string(date-time)` | no |
| `type` | `string` | no |
| `legalForm` | `string` | no |
| `uniqueIdentificationNumber` | `string` | no |
| `tradeRegistrationNumber` | `string` | no |
| `name` | `string` | no |
| `acronym` | `string` | no |
| `longName` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `accountingAccountNumbers` | `string[]` | no |
| `authorizedPaymentMethods` | `string[]` | no |
| `authorizedCreditLimit` | `number` | no |
| `maxDiscountRate` | `number` | no |
| `vatSubject` | `boolean` | no |
| `operationsBalance` | `number` | no |
| `openingBalance` | `number` | no |
| `payTermNumber` | `integer(int32)` | no |
| `payTermType` | `string` | no |
| `thirdPartyFamily` | `string` | no |
| `classification` | `string` | no |
| `taxNumber` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `loyaltyPoints` | `integer(int32)` | no |
| `loyaltyPointsUsed` | `integer(int32)` | no |
| `loyaltyPointsExpired` | `integer(int32)` | no |
| `deletedAt` | `string(date-time)` | no |
| `salesAgentProfile` | `SalesAgentProfileRequest` | no |
| `website` | `string` | no |
| `notes` | `string` | no |
| `vatNumber` | `string` | no |
| `businessSector` | `string` | no |
| `companySize` | `string` | no |
| `preferredChannel` | `string` | no |
| `fax` | `string` | no |
| `contact` | `string` | no |

## ThirdPartySearchResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `partyType` | `string` | no |
| `partyId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `type` | `string` | no |
| `longName` | `string` | no |
| `roles` | `string[]` | no |
| `prospect` | `boolean` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `enabled` | `boolean` | no |
| `followUpStatus` | `string` | no |
| `referenceCode` | `string` | no |
| `displayName` | `string` | no |
| `active` | `boolean` | no |

## ThirdPartyStatisticsResponse

| Field | Type | Required |
|---|---|---|
| `totalCount` | `integer(int64)` | no |
| `activeCount` | `integer(int64)` | no |
| `inactiveCount` | `integer(int64)` | no |
| `prospectCount` | `integer(int64)` | no |
| `convertedCount` | `integer(int64)` | no |
| `withBankAccountCount` | `integer(int64)` | no |

## ThirdPartySummaryView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `type` | `string` | no |
| `enabled` | `boolean` | no |
| `accountingAccount` | `string` | no |
| `accountingAccountNumbers` | `string[]` | no |

## TicketRequest

| Field | Type | Required |
|---|---|---|
| `channels` | `string[]` | no |

## TicketResponse

| Field | Type | Required |
|---|---|---|
| `webSocketUrl` | `string` | no |
| `ticketExpiresAt` | `string(date-time)` | no |
| `connectionExpiresAt` | `string(date-time)` | no |
| `channels` | `string[]` | no |

## TicketView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `subject` | `string` | no |
| `priority` | `string` | no |
| `status` | `string` | no |

## TierDocument

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `tierId` | `string(uuid)` | no |
| `documentType` | `string` | no |
| `label` | `string` | no |
| `storedFileId` | `string(uuid)` | no |
| `file` | `StoredFile` | no |
| `uploadedBy` | `string(uuid)` | no |
| `uploadedAt` | `string(date-time)` | no |
| `verificationStatus` | `string` | no |
| `verificationReason` | `string` | no |

## TierImportError

| Field | Type | Required |
|---|---|---|
| `rowNumber` | `integer(int32)` | no |
| `field` | `string` | no |
| `message` | `string` | no |
| `rawValue` | `string` | no |

## TierImportResult

| Field | Type | Required |
|---|---|---|
| `totalRows` | `integer(int32)` | no |
| `created` | `integer(int32)` | no |
| `skipped` | `integer(int32)` | no |
| `errors` | `TierImportError[]` | no |

## TierPortalStatistics

| Field | Type | Required |
|---|---|---|
| `tierId` | `string(uuid)` | no |
| `tierName` | `string` | no |
| `role` | `string` | no |
| `active` | `boolean` | no |
| `hasEmail` | `boolean` | no |
| `hasPhoneNumber` | `boolean` | no |
| `hasAddress` | `boolean` | no |
| `hasBankAccount` | `boolean` | no |
| `hasAccountingAccount` | `boolean` | no |
| `hasLogoUrl` | `boolean` | no |
| `profileCompletenessPercent` | `integer(int32)` | no |
| `bankAccountCount` | `integer(int32)` | no |
| `memberSince` | `string(date-time)` | no |
| `lastUpdated` | `string(date-time)` | no |
| `organizationName` | `string` | no |
| `organizationLogoUrl` | `string` | no |
| `organizationId` | `string(uuid)` | no |
| `customerStats` | `CustomerStats` | no |
| `supplierStats` | `SupplierStats` | no |
| `prospectStats` | `ProspectStats` | no |
| `agentStats` | `AgentStats` | no |

## TimelineEntryView

| Field | Type | Required |
|---|---|---|
| `occurredAt` | `string(date-time)` | no |
| `sourceType` | `string` | no |
| `domainType` | `string` | no |
| `action` | `string` | no |
| `aggregateType` | `string` | no |
| `aggregateId` | `string` | no |
| `summary` | `string` | no |

## TimelineEventResponse

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `date` | `string(date)` | no |
| `title` | `string` | no |
| `detail` | `string` | no |

## TimesheetResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `periode` | `string` | no |
| `heuresNormales` | `number` | no |
| `heuresSupplementaires` | `number` | no |
| `heuresNuit` | `number` | no |
| `heuresWeekend` | `number` | no |
| `absencesNonJustifiees` | `number` | no |
| `status` | `string` | no |
| `rejectionComment` | `string` | no |

## TotpCodeRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |

## TotpEnrollmentResponse

| Field | Type | Required |
|---|---|---|
| `secret` | `string` | no |
| `provisioningUri` | `string` | no |
| `digits` | `integer(int32)` | no |
| `periodSeconds` | `integer(int32)` | no |

## TotpSetupRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | no |

## TotpStatusResponse

| Field | Type | Required |
|---|---|---|
| `available` | `boolean` | no |
| `enabled` | `boolean` | no |
| `remainingRecoveryCodes` | `integer(int64)` | no |

## TrackingResponse

| Field | Type | Required |
|---|---|---|
| `deliveryId` | `string(uuid)` | no |
| `status` | `string` | no |
| `positionVisible` | `boolean` | no |
| `latitude` | `number` | no |
| `longitude` | `number` | no |

## TrainingBudgetResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `annee` | `integer(int32)` | no |
| `montantAlloue` | `number` | no |
| `montantEngage` | `number` | no |
| `montantRealise` | `number` | no |

## TrainingRequestRequest

| Field | Type | Required |
|---|---|---|
| `trainingId` | `string(uuid)` | yes |
| `employeeId` | `string(uuid)` | yes |
| `motivation` | `string` | no |

## TrainingRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `employeeId` | `string(uuid)` | no |
| `trainingId` | `string(uuid)` | no |
| `motivation` | `string` | no |
| `status` | `string` | no |
| `decisionReason` | `string` | no |
| `enrollmentId` | `string(uuid)` | no |
| `decidedAt` | `string(date-time)` | no |

## TrainingResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `intitule` | `string` | no |
| `organisme` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `cout` | `number` | no |
| `nbPlaces` | `integer(int32)` | no |
| `lieu` | `string` | no |
| `status` | `string` | no |

## TransactionRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `chainCode` | `string` | no |
| `transactionType` | `string` | no |
| `sourceService` | `string` | no |
| `sourceReference` | `string` | no |
| `payload` | `string` | no |
| `payloadHash` | `string` | no |
| `senderPublicKey` | `string` | no |
| `signature` | `string` | no |

## TransactionResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `chainCode` | `string` | no |
| `transactionType` | `string` | no |
| `sourceService` | `string` | no |
| `sourceReference` | `string` | no |
| `payloadHash` | `string` | no |
| `senderFingerprint` | `string` | no |
| `transactionHash` | `string` | no |
| `status` | `string` | no |
| `blockId` | `string(uuid)` | no |
| `blockHeight` | `integer(int64)` | no |
| `createdAt` | `string(date-time)` | no |
| `minedAt` | `string(date-time)` | no |

## TransactionTypeResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `inbound` | `boolean` | no |
| `category` | `string` | no |
| `description` | `string` | no |
| `active` | `boolean` | no |

## TransactionTypeView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `code` | `string` | no |
| `label` | `string` | no |
| `inbound` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |

## TransferChallengeRequest

| Field | Type | Required |
|---|---|---|
| `recipientCode` | `string` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |

## TransferRequest

| Field | Type | Required |
|---|---|---|
| `recipientCode` | `string` | no |
| `amount` | `number` | no |
| `reference` | `string` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## TransformStockRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `referenceNumber` | `string` | yes |
| `inputs` | `TransformationLineRequest[]` | yes |
| `outputs` | `TransformationLineRequest[]` | yes |

## TransformationLineRequest

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | yes |
| `quantity` | `number` | yes |
| `costWeight` | `number` | no |

## TreasuryAccessResponse

| Field | Type | Required |
|---|---|---|
| `canRead` | `boolean` | no |
| `canManage` | `boolean` | no |
| `canSettleInvoices` | `boolean` | no |

## TrialBalance

| Field | Type | Required |
|---|---|---|
| `startDate` | `string(date)` | no |
| `endDate` | `string(date)` | no |
| `lines` | `TrialBalanceLine[]` | no |
| `totalMovementDebit` | `number` | no |
| `totalMovementCredit` | `number` | no |

## TrialBalanceLine

| Field | Type | Required |
|---|---|---|
| `accountNumber` | `string` | no |
| `label` | `string` | no |
| `openingDebit` | `number` | no |
| `openingCredit` | `number` | no |
| `movementDebit` | `number` | no |
| `movementCredit` | `number` | no |
| `closingDebit` | `number` | no |
| `closingCredit` | `number` | no |

## UIPermissionsRequest

| Field | Type | Required |
|---|---|---|
| `sectionSalesManagement` | `boolean` | no |
| `salesQuotations` | `boolean` | no |
| `salesProformaInvoice` | `boolean` | no |
| `salesSalesOrders` | `boolean` | no |
| `salesInvoices` | `boolean` | no |
| `salesDeliveryNote` | `boolean` | no |
| `salesCreditNotes` | `boolean` | no |
| `salesBackOrders` | `boolean` | no |
| `sectionPurchasingLogistics` | `boolean` | no |
| `purchasingPurchaseOrder` | `boolean` | no |
| `purchasingGoodsReceiptNote` | `boolean` | no |
| `purchasingSupplierInvoice` | `boolean` | no |
| `sectionAccountingJournals` | `boolean` | no |
| `journalsQuotation` | `boolean` | no |
| `journalsSaleOrder` | `boolean` | no |
| `journalsPurchaseOrder` | `boolean` | no |
| `journalsClientInvoice` | `boolean` | no |
| `journalsSupplierInvoice` | `boolean` | no |
| `sectionOrganization` | `boolean` | no |
| `organizationAgencies` | `boolean` | no |
| `organizationSellers` | `boolean` | no |
| `organizationCustomers` | `boolean` | no |
| `organizationSuppliers` | `boolean` | no |
| `organizationSalePoints` | `boolean` | no |
| `organizationSessions` | `boolean` | no |
| `organizationProducts` | `boolean` | no |
| `sectionSettings` | `boolean` | no |
| `settingsPreferences` | `boolean` | no |

## UIPermissionsResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `sellerId` | `string(uuid)` | no |
| `sectionSalesManagement` | `boolean` | no |
| `salesQuotations` | `boolean` | no |
| `salesProformaInvoice` | `boolean` | no |
| `salesSalesOrders` | `boolean` | no |
| `salesInvoices` | `boolean` | no |
| `salesDeliveryNote` | `boolean` | no |
| `salesCreditNotes` | `boolean` | no |
| `salesBackOrders` | `boolean` | no |
| `sectionPurchasingLogistics` | `boolean` | no |
| `purchasingPurchaseOrder` | `boolean` | no |
| `purchasingGoodsReceiptNote` | `boolean` | no |
| `purchasingSupplierInvoice` | `boolean` | no |
| `sectionAccountingJournals` | `boolean` | no |
| `journalsQuotation` | `boolean` | no |
| `journalsSaleOrder` | `boolean` | no |
| `journalsPurchaseOrder` | `boolean` | no |
| `journalsClientInvoice` | `boolean` | no |
| `journalsSupplierInvoice` | `boolean` | no |
| `sectionOrganization` | `boolean` | no |
| `organizationAgencies` | `boolean` | no |
| `organizationSellers` | `boolean` | no |
| `organizationCustomers` | `boolean` | no |
| `organizationSuppliers` | `boolean` | no |
| `organizationSalePoints` | `boolean` | no |
| `organizationSessions` | `boolean` | no |
| `organizationProducts` | `boolean` | no |
| `sectionSettings` | `boolean` | no |
| `settingsPreferences` | `boolean` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## UnassignMaterialResourceRequest

| Field | Type | Required |
|---|---|---|
| `assigneeType` | `string` | no |

## UnitCourse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `title` | `string` | no |
| `description` | `string` | no |
| `authorId` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `publishedAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |
| `status` | `string` | no |
| `contentType` | `string` | no |
| `domain` | `string` | no |
| `ressourceId` | `string(uuid)` | no |
| `audioDuration` | `string` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `trainerName` | `string` | no |
| `duration` | `string` | no |
| `level` | `string` | no |
| `idUnitCourse` | `string(uuid)` | no |
| `idCours` | `string(uuid)` | no |
| `unit` | `integer(int32)` | no |

## UnitCourseCreateDTO

| Field | Type | Required |
|---|---|---|
| `title` | `string` | yes |
| `authorId` | `string(uuid)` | yes |
| `tenantId` | `string(uuid)` | yes |
| `description` | `string` | no |
| `domain` | `string` | yes |
| `unit` | `integer(int32)` | no |
| `freeTags` | `string[]` | no |
| `freeCategories` | `string[]` | no |
| `customDomain` | `string` | no |
| `mediaIds` | `string(uuid)[]` | no |

## UomView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `symbol` | `string` | no |
| `dimension` | `string` | no |
| `baseFactor` | `number` | no |
| `base` | `boolean` | no |

## UpdateAccountRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |
| `accountType` | `string` | yes |
| `active` | `boolean` | no |
| `notes` | `string` | no |

## UpdateAccountTypeRequest

| Field | Type | Required |
|---|---|---|
| `libelle` | `string` | yes |
| `description` | `string` | no |
| `peutEmettreCheques` | `boolean` | no |
| `peutRecevoirCheques` | `boolean` | no |
| `peutTransactionsEspeces` | `boolean` | no |
| `decouvertAutorise` | `boolean` | no |
| `decouvertParDefaut` | `number` | no |
| `ordreAffichage` | `integer(int32)` | no |

## UpdateActionRequest

| Field | Type | Required |
|---|---|---|
| `title` | `string` | no |
| `content` | `string` | no |
| `status` | `string` | no |
| `scheduledDate` | `string(date-time)` | no |
| `notificationMethod` | `string` | no |
| `assignedUserId` | `string(uuid)` | no |

## UpdateActorRequest

| Field | Type | Required |
|---|---|---|
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `phoneNumber` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |

## UpdateAdministrativeGeneralOptionsRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `negotiateSellingPrice` | `boolean` | no |
| `sellingPriceIncludeVat` | `boolean` | no |
| `authorizeExceptionalDiscount` | `boolean` | no |
| `grantableDiscountRate` | `number` | no |
| `printLogo` | `boolean` | no |
| `paperFormat` | `string` | no |
| `lengthOfVatInvoiceNumber` | `integer(int32)` | no |
| `prefixOfVatInvoiceNumber` | `string` | no |
| `lowStockAlert` | `boolean` | no |
| `preventiveMaintenanceAlert` | `boolean` | no |
| `defaultCurrency` | `string` | no |
| `legalIdentity` | `string` | no |
| `taxIdentifier` | `string` | no |
| `requireSalesOrderApproval` | `boolean` | no |
| `requireReturnApproval` | `boolean` | no |

## UpdateAdministrativePlatformOptionsRequest

| Field | Type | Required |
|---|---|---|
| `requireBusinessActorApproval` | `boolean` | no |
| `requireOrganizationApproval` | `boolean` | no |
| `allowOrganizationSelfServiceCreation` | `boolean` | no |
| `allowAgencySelfServiceCreation` | `boolean` | no |
| `allowRoleCloning` | `boolean` | no |
| `allowAgencyScopedCustomRoles` | `boolean` | no |
| `allowOrganizationAdminsToGovernAgencies` | `boolean` | no |
| `allowBusinessActorSelfReactivation` | `boolean` | no |

## UpdateAdministrativeRoleRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |

## UpdateAgencyRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `ownerId` | `string(uuid)` | no |
| `managerId` | `string(uuid)` | no |
| `name` | `string` | yes |
| `location` | `string` | no |
| `description` | `string` | no |
| `transferable` | `boolean` | no |
| `active` | `boolean` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `isIndividualBusiness` | `boolean` | no |
| `isHeadquarter` | `boolean` | no |
| `country` | `string` | no |
| `city` | `string` | no |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `openTime` | `string` | no |
| `closeTime` | `string` | no |
| `phone` | `string` | no |
| `email` | `string` | no |
| `whatsapp` | `string` | no |
| `greetingMessage` | `string` | no |
| `averageRevenue` | `number` | no |
| `capitalShare` | `number` | no |
| `registrationNumber` | `string` | no |
| `socialNetwork` | `string` | no |
| `taxNumber` | `string` | no |
| `keywords` | `string[]` | no |
| `isPublic` | `boolean` | no |
| `isBusiness` | `boolean` | no |
| `totalAffiliatedCustomers` | `integer(int32)` | no |
| `agencyType` | `string` | no |

## UpdateAppBusinessSettingsRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `negotiateSellingPrice` | `boolean` | no |
| `sellingPriceIncludeVat` | `boolean` | no |
| `authorizeExceptionalDiscount` | `boolean` | no |
| `grantableDiscountRate` | `number` | no |
| `printLogo` | `boolean` | no |
| `paperFormat` | `string` | yes |
| `lengthOfVatInvoiceNumber` | `integer(int32)` | no |
| `prefixOfVatInvoiceNumber` | `string` | yes |
| `lowStockAlert` | `boolean` | no |
| `preventiveMaintenanceAlert` | `boolean` | no |
| `defaultCurrency` | `string` | no |
| `legalIdentity` | `string` | no |
| `taxIdentifier` | `string` | no |
| `requireSalesOrderApproval` | `boolean` | no |
| `requireReturnApproval` | `boolean` | no |

## UpdateAvatarRequest

| Field | Type | Required |
|---|---|---|
| `avatarId` | `string(uuid)` | no |

## UpdateBankCategoryRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |

## UpdateBankRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `swiftCode` | `string` | no |
| `bankCode` | `string` | no |
| `country` | `string` | no |
| `address` | `string` | no |
| `bankCategoryId` | `string(uuid)` | no |

## UpdateBomRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |
| `outputProductId` | `string(uuid)` | no |
| `outputQuantity` | `number` | no |
| `uomId` | `string(uuid)` | no |
| `components` | `BomComponentRequest[]` | yes |
| `outputs` | `BomOutputRequest[]` | no |
| `batchPolicy` | `BatchPolicyRequest` | no |
| `expectedRevision` | `integer(int32)` | no |

## UpdateCashRegisterRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `label` | `string` | yes |
| `agencyId` | `string(uuid)` | no |
| `status` | `string` | yes |

## UpdateCashierProfileRequest

| Field | Type | Required |
|---|---|---|
| `kernelUserId` | `string(uuid)` | no |
| `email` | `string(email)` | no |
| `fullName` | `string` | yes |
| `agencyId` | `string(uuid)` | no |
| `kind` | `string` | yes |
| `active` | `boolean` | no |

## UpdateCategoriesRequest

| Field | Type | Required |
|---|---|---|
| `categorieIds` | `string(uuid)[]` | yes |

## UpdateCategoryRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `description` | `string` | no |

## UpdateClientApplicationRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |
| `description` | `string` | no |
| `planCode` | `string` | no |
| `allowedServices` | `string[]` | no |
| `requestQuotaLimit` | `integer(int64)` | no |
| `requestQuotaWindowSeconds` | `integer(int64)` | no |

## UpdateContractRequest

| Field | Type | Required |
|---|---|---|
| `type` | `string` | no |
| `position` | `string` | no |
| `dateDebut` | `string(date)` | no |
| `dateFin` | `string(date)` | no |
| `salaireBase` | `number` | no |
| `avantagesNature` | `number` | no |
| `periodeEssai` | `integer(int32)` | no |

## UpdateDepartmentRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | no |
| `active` | `boolean` | no |

## UpdateEmergencyContactRequest

| Field | Type | Required |
|---|---|---|
| `nom` | `string` | no |
| `prenom` | `string` | no |
| `relation` | `string` | no |
| `telephone` | `string` | no |
| `email` | `string` | no |
| `priorite` | `integer(int32)` | no |

## UpdateEmployeeMembershipRequest

| Field | Type | Required |
|---|---|---|
| `roleId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `jobTitle` | `string` | no |
| `department` | `string` | no |
| `phoneNumber` | `string` | no |
| `employmentType` | `string` | no |
| `photoUri` | `string` | no |
| `photoId` | `string(uuid)` | no |

## UpdateEmployeeRequest

| Field | Type | Required |
|---|---|---|
| `numCnps` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `departmentCode` | `string` | no |
| `modePaiement` | `string` | no |
| `compteBancaire` | `string` | no |
| `numMobileMoney` | `string` | no |
| `operateurMm` | `string` | no |
| `managerId` | `string(uuid)` | no |

## UpdateEntryRequest

| Field | Type | Required |
|---|---|---|
| `reference` | `string` | yes |
| `entryDate` | `string(date-time)` | yes |
| `lines` | `EntryLineRequest[]` | yes |

## UpdateIdentityOnboardingRequest

| Field | Type | Required |
|---|---|---|
| `accountType` | `string` | yes |
| `businessType` | `string` | no |
| `step` | `integer(int32)` | no |
| `status` | `string` | no |
| `data` | `object` | no |

## UpdateJournalRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |
| `type` | `string` | yes |
| `active` | `boolean` | no |

## UpdateMyProfileRequest

| Field | Type | Required |
|---|---|---|
| `displayName` | `string` | yes |
| `email` | `string(email)` | no |

## UpdateOnboardingRequest

| Field | Type | Required |
|---|---|---|
| `step` | `integer(int32)` | no |
| `status` | `string` | no |

## UpdateOperationRequest

| Field | Type | Required |
|---|---|---|
| `sequenceNumber` | `integer(int32)` | no |
| `operationCode` | `string` | no |
| `name` | `string` | no |
| `operationType` | `string` | no |
| `workCenterId` | `string(uuid)` | no |
| `setupDurationSeconds` | `integer(int64)` | no |
| `runDurationPerUnitSeconds` | `integer(int64)` | no |
| `durationMode` | `string` | no |
| `runCapacity` | `number` | no |
| `queueDurationSeconds` | `integer(int64)` | no |
| `qualityGateRequired` | `boolean` | no |
| `instructions` | `string` | no |
| `predecessorSequences` | `integer(int32)[]` | no |
| `consumedInputSequences` | `integer(int32)[]` | no |
| `consumedInputPercentages` | `number[]` | no |
| `producedOutputSequence` | `integer(int32)` | no |

## UpdateOrganizationRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `service` | `string` | yes |
| `isIndividualBusiness` | `boolean` | no |
| `email` | `string(email)` | no |
| `shortName` | `string` | yes |
| `longName` | `string` | yes |
| `description` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `websiteUrl` | `string` | no |
| `socialNetwork` | `string` | no |
| `socialLinks` | `SocialLink[]` | no |
| `businessRegistrationNumber` | `string` | no |
| `taxNumber` | `string` | no |
| `capitalShare` | `number` | no |
| `ceoName` | `string` | no |
| `yearFounded` | `integer(int32)` | no |
| `keywords` | `string[]` | no |
| `numberOfEmployees` | `integer(int32)` | no |
| `legalForm` | `string` | no |
| `isActive` | `boolean` | no |
| `status` | `string` | no |

## UpdateOrganizationServiceQuotaRequest

| Field | Type | Required |
|---|---|---|
| `requestQuotaLimit` | `integer(int64)` | yes |
| `requestQuotaWindowSeconds` | `integer(int64)` | yes |

## UpdateOwnClientApplicationServicesRequest

| Field | Type | Required |
|---|---|---|
| `services` | `string[]` | no |

## UpdatePaymentRequest

| Field | Type | Required |
|---|---|---|
| `billingDocumentId` | `string(uuid)` | no |
| `invoiceId` | `string(uuid)` | no |
| `supplierInvoiceId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |
| `reference` | `string` | yes |
| `amount` | `number` | yes |
| `currency` | `string` | yes |
| `status` | `string` | no |
| `paidAt` | `string(date-time)` | no |

## UpdatePlanRequest

| Field | Type | Required |
|---|---|---|
| `plan` | `string` | yes |

## UpdateProductRequest

| Field | Type | Required |
|---|---|---|
| `name` | `string` | yes |
| `globalCode` | `string` | no |
| `shortDescription` | `string` | no |
| `longDescription` | `string` | no |
| `defaultUomId` | `string(uuid)` | no |
| `launchDate` | `string(date)` | no |
| `discontinueDate` | `string(date)` | no |

## UpdateSalesPointRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `salesPointName` | `string` | yes |
| `status` | `string` | no |
| `currency` | `string` | no |

## UpdateSellerPermissionsRequest

| Field | Type | Required |
|---|---|---|
| `permissions` | `string[]` | no |
| `permittedSaleSizes` | `string[]` | no |

## UpdateSellerPhotoRequest

| Field | Type | Required |
|---|---|---|
| `profileImageUrl` | `string` | yes |

## UpdateSessionRequest

| Field | Type | Required |
|---|---|---|
| `openingAmount` | `number` | no |
| `locked` | `boolean` | no |

## UpdateStatusRequest

| Field | Type | Required |
|---|---|---|
| `status` | `string` | yes |

## UpdateStepRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | no |
| `plannedStart` | `string(date-time)` | no |
| `plannedEnd` | `string(date-time)` | no |

## UpdateThirdPartyRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |
| `roles` | `string[]` | yes |
| `accountingAccount` | `string` | no |
| `segment` | `string` | no |
| `qualificationScore` | `integer(int32)` | no |
| `enabled` | `boolean` | no |
| `prospect` | `boolean` | no |
| `type` | `string` | no |
| `legalForm` | `string` | no |
| `uniqueIdentificationNumber` | `string` | no |
| `tradeRegistrationNumber` | `string` | no |
| `acronym` | `string` | no |
| `longName` | `string` | no |
| `logoUri` | `string` | no |
| `logoId` | `string(uuid)` | no |
| `accountingAccountNumbers` | `string[]` | no |
| `authorizedPaymentMethods` | `string[]` | no |
| `authorizedCreditLimit` | `number` | no |
| `maxDiscountRate` | `number` | no |
| `vatSubject` | `boolean` | no |
| `operationsBalance` | `number` | no |
| `openingBalance` | `number` | no |
| `payTermNumber` | `integer(int32)` | no |
| `payTermType` | `string` | no |
| `thirdPartyFamily` | `string` | no |
| `classification` | `string` | no |
| `taxNumber` | `string` | no |
| `email` | `string` | no |
| `phoneNumber` | `string` | no |
| `salesAgentProfile` | `SalesAgentProfileRequest` | no |
| `website` | `string` | no |
| `notes` | `string` | no |
| `vatNumber` | `string` | no |
| `businessSector` | `string` | no |
| `companySize` | `string` | no |
| `preferredChannel` | `string` | no |
| `fax` | `string` | no |
| `contact` | `string` | no |

## UpdateTransactionTypeRequest

| Field | Type | Required |
|---|---|---|
| `label` | `string` | yes |
| `inbound` | `boolean` | no |
| `category` | `string` | no |
| `description` | `string` | no |

## UpdateWarehouseRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `name` | `string` | yes |

## UpdatedClientResponse

| Field | Type | Required |
|---|---|---|
| `idClient` | `string(uuid)` | no |
| `username` | `string` | no |
| `categorie` | `string` | no |
| `siteWeb` | `string` | no |
| `adresse` | `string` | no |
| `telephone` | `string` | no |
| `email` | `string` | no |
| `typeClient` | `string` | no |
| `raisonSociale` | `string` | no |
| `numeroTva` | `string` | no |
| `codeClient` | `string` | no |
| `limiteCredit` | `number(double)` | no |
| `soldeCourant` | `number(double)` | no |
| `actif` | `boolean` | no |
| `createdAt` | `string` | no |
| `updatedAt` | `string` | no |
| `ntva` | `boolean` | no |
| `allowedSaleSizes` | `string[]` | no |

## UpsertAssetProfileRequest

| Field | Type | Required |
|---|---|---|
| `physicalSpaceId` | `string(uuid)` | no |
| `ownerActorId` | `string(uuid)` | no |
| `supplierThirdPartyId` | `string(uuid)` | no |
| `assetClass` | `string` | yes |
| `criticality` | `string` | yes |
| `lifecyclePhase` | `string` | yes |
| `complianceStatus` | `string` | yes |
| `acquisitionCost` | `number` | no |
| `currentValue` | `number` | no |
| `depreciationMethod` | `string` | yes |
| `acquisitionDate` | `string(date-time)` | no |
| `warrantyUntil` | `string(date-time)` | no |
| `expectedRenewalDate` | `string(date-time)` | no |
| `lastComplianceCheckAt` | `string(date-time)` | no |
| `nextComplianceCheckAt` | `string(date-time)` | no |
| `maintenanceContractReference` | `string` | no |
| `notes` | `string` | no |

## UpsertDocumentSequenceRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | no |
| `agencyId` | `string(uuid)` | no |
| `documentType` | `string` | yes |
| `prefix` | `string` | no |
| `suffix` | `string` | no |
| `paddingWidth` | `integer(int32)` | no |
| `nextNumber` | `integer(int64)` | no |

## UpsertLegalDocumentRequest

| Field | Type | Required |
|---|---|---|
| `locale` | `string` | no |
| `title` | `string` | no |
| `version` | `string` | no |
| `content` | `string` | yes |

## UpsertOpeningHoursRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | yes |
| `dayOfWeek` | `string` | yes |
| `opensAt` | `string` | no |
| `closesAt` | `string` | no |
| `closed` | `boolean` | no |

## UpsertOperationalPolicyRequest

| Field | Type | Required |
|---|---|---|
| `assignmentRequiresApproval` | `boolean` | no |
| `allowCrossAgencyAssetAssignment` | `boolean` | no |
| `siteOpeningChecklistRequired` | `boolean` | no |
| `mandatoryDocumentApproval` | `boolean` | no |
| `inventoryVarianceTolerancePercent` | `integer(int32)` | no |
| `maintenanceAlertThresholdDays` | `integer(int32)` | no |
| `lowUtilizationThresholdPercent` | `integer(int32)` | no |
| `maxOpenInventoryCampaigns` | `integer(int32)` | no |
| `requireInventorySupervisorApproval` | `boolean` | no |
| `automaticLifecycleEvents` | `boolean` | no |
| `strictDocumentExpiry` | `boolean` | no |

## UpsertOperationalSiteProfileRequest

| Field | Type | Required |
|---|---|---|
| `siteCategory` | `string` | yes |
| `operatingModel` | `string` | yes |
| `openingStatus` | `string` | yes |
| `cashEnabled` | `boolean` | no |
| `warehouseEnabled` | `boolean` | no |
| `maintenanceEnabled` | `boolean` | no |
| `inventoryEnabled` | `boolean` | no |
| `documentComplianceRequired` | `boolean` | no |
| `defaultPhysicalSpaceId` | `string(uuid)` | no |
| `readinessNotes` | `string` | no |
| `commissionedAt` | `string(date-time)` | no |

## UpsertPayrollEmployeeRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `agencyId` | `string(uuid)` | no |
| `matricule` | `string` | yes |
| `displayName` | `string` | yes |
| `email` | `string` | no |
| `socialSecurityNo` | `string` | no |
| `categorie` | `integer(int32)` | no |
| `echelon` | `string` | no |
| `departmentCode` | `string` | no |
| `hireDate` | `string(date)` | yes |
| `maritalStatus` | `string` | no |
| `dependentChildren` | `integer(int32)` | no |
| `baseSalary` | `number` | yes |
| `benefitsInKind` | `number` | no |
| `position` | `string` | no |
| `paymentChannel` | `string` | no |
| `accountRef` | `string` | no |

## UpsertPersonalInfoRequest

| Field | Type | Required |
|---|---|---|
| `lieuNaissance` | `string` | no |
| `situationMatrimoniale` | `string` | no |
| `typePiece` | `string` | no |
| `numeroPiece` | `string` | no |
| `dateEmissionPiece` | `string(date)` | no |
| `niuFiscal` | `string` | no |
| `permisConduire` | `string` | no |
| `languesParlees` | `string` | no |
| `emailPersonnel` | `string` | no |
| `telephoneDomicile` | `string` | no |
| `whatsapp` | `string` | no |
| `adressePostale` | `string` | no |
| `adresseDomicile` | `string` | no |
| `ville` | `string` | no |
| `region` | `string` | no |
| `codePostal` | `string` | no |

## UpsertPolicyRequest

| Field | Type | Required |
|---|---|---|
| `mandatory` | `boolean` | no |
| `approvalRequired` | `boolean` | no |
| `expiryDays` | `integer(int32)` | no |
| `reviewerResponsibilityType` | `string` | no |

## UpsertProductLocationRequest

| Field | Type | Required |
|---|---|---|
| `binCode` | `string` | yes |
| `quantity` | `number` | no |
| `note` | `string` | no |

## UpsertSettingRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | yes |
| `value` | `string` | yes |

## UserAccountResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `actorId` | `string(uuid)` | no |
| `username` | `string` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `profession` | `string` | no |
| `email` | `string` | no |
| `recoveryEmail` | `string` | no |
| `phoneNumber` | `string` | no |
| `authProvider` | `string` | no |
| `externalSubject` | `string` | no |
| `status` | `string` | no |
| `plan` | `string` | no |
| `onboardingStatus` | `string` | no |
| `onboardingStep` | `integer(int32)` | no |
| `accountType` | `string` | no |
| `businessType` | `string` | no |
| `onboardingPayload` | `string` | no |
| `emailVerified` | `boolean` | no |
| `emailVerifiedAt` | `string(date-time)` | no |
| `phoneVerified` | `boolean` | no |
| `phoneVerifiedAt` | `string(date-time)` | no |
| `mfaEnabled` | `boolean` | no |
| `mfaChannel` | `string` | no |
| `avatarId` | `string(uuid)` | no |
| `businessActorId` | `string(uuid)` | no |
| `businessActorStatus` | `string` | no |
| `organizations` | `UserOrganizationAccessResponse[]` | no |

## UserMembershipResponse

| Field | Type | Required |
|---|---|---|
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `organizationCode` | `string` | no |
| `organizationName` | `string` | no |
| `organizationLogoUri` | `string` | no |
| `roleCode` | `string` | no |
| `roleName` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |
| `spaceName` | `string` | no |

## UserOrganizationAccessResponse

| Field | Type | Required |
|---|---|---|
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `organizationCode` | `string` | no |
| `shortName` | `string` | no |
| `longName` | `string` | no |
| `displayName` | `string` | no |
| `legalName` | `string` | no |
| `services` | `string[]` | no |

## UserPublicProfile

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `firstName` | `string` | no |
| `lastName` | `string` | no |
| `biography` | `string` | no |
| `photoId` | `string(uuid)` | no |
| `followersCount` | `integer(int64)` | no |
| `followingCount` | `integer(int64)` | no |
| `isFollowing` | `boolean` | no |
| `contents` | `PublicContentInfo[]` | no |

## UserRoleAssignmentResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `userId` | `string(uuid)` | no |
| `roleId` | `string(uuid)` | no |
| `scopeType` | `string` | no |
| `scopeId` | `string(uuid)` | no |
| `scope` | `string` | no |

## UserWorkspaceResponse

| Field | Type | Required |
|---|---|---|
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `organizationCode` | `string` | no |
| `organizationName` | `string` | no |
| `organizationLogoUri` | `string` | no |
| `roleCode` | `string` | no |
| `roleName` | `string` | no |
| `scopeType` | `string` | no |
| `permissions` | `string[]` | no |
| `serviceCode` | `string` | no |
| `accessGranted` | `boolean` | no |
| `accessDeniedReason` | `string` | no |

## UsernameMigrationChallengeRequest

| Field | Type | Required |
|---|---|---|
| `recoveryEmail` | `string` | yes |
| `password` | `string` | yes |

## UsernameMigrationConfirmRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |
| `username` | `string` | yes |

## ValidateInventorySessionRequest

| Field | Type | Required |
|---|---|---|
| `reason` | `string` | no |

## VariantView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `sku` | `string` | no |
| `variantName` | `string` | no |
| `status` | `string` | no |

## VerifyCaptchaRequest

| Field | Type | Required |
|---|---|---|
| `captchaToken` | `string` | yes |
| `answer` | `string` | yes |

## VerifyOtpRequest

| Field | Type | Required |
|---|---|---|
| `challengeToken` | `string` | yes |
| `code` | `string` | yes |
| `purpose` | `string` | no |

## VerifyPayoutNumberRequest

| Field | Type | Required |
|---|---|---|
| `code` | `string` | no |

## ViewResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `status` | `string` | no |
| `merchantName` | `string` | no |
| `merchantAgencyName` | `string` | no |
| `items` | `CheckoutItem[]` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `reference` | `string` | no |
| `returnUrl` | `string` | no |
| `expiresAt` | `string(date-time)` | no |
| `beneficiaryName` | `string` | no |
| `subscription` | `SubscriptionView` | no |

## VirtualCreditDetailsRequest

| Field | Type | Required |
|---|---|---|
| `issuerId` | `string(uuid)` | yes |
| `denomination` | `string` | yes |
| `faceValue` | `number` | no |
| `transferable` | `boolean` | no |
| `divisible` | `boolean` | no |
| `expiryPolicy` | `string` | yes |

## VirtualCreditProductDetails

| Field | Type | Required |
|---|---|---|
| `productId` | `string(uuid)` | no |
| `issuerId` | `string(uuid)` | no |
| `denomination` | `string` | no |
| `faceValue` | `number` | no |
| `transferable` | `boolean` | no |
| `divisible` | `boolean` | no |
| `expiryPolicy` | `string` | no |

## VisibleWalletResponse

| Field | Type | Required |
|---|---|---|
| `scope` | `string` | no |
| `agencyId` | `string(uuid)` | no |
| `agencyName` | `string` | no |
| `wallet` | `WalletResponse` | no |

## WalletCheckoutChallengeResponse

| Field | Type | Required |
|---|---|---|
| `checkoutId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `challengeToken` | `string` | no |
| `expiresInSeconds` | `integer(int64)` | no |
| `codePreview` | `string` | no |

## WalletCheckoutConfirmRequest

| Field | Type | Required |
|---|---|---|
| `checkoutId` | `string(uuid)` | no |
| `services` | `string[]` | no |
| `billingPeriod` | `string` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## WalletHoldsResponse

| Field | Type | Required |
|---|---|---|
| `frozenAmount` | `number` | no |
| `holds` | `HoldResponse[]` | no |

## WalletRechargeRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |
| `currency` | `string` | no |
| `clientId` | `string` | no |
| `provider` | `string` | no |
| `method` | `string` | no |
| `payerReference` | `string` | no |
| `idempotencyKey` | `string` | no |

## WalletRechargeResponse

| Field | Type | Required |
|---|---|---|
| `orderId` | `string(uuid)` | no |
| `walletId` | `string(uuid)` | no |
| `paymentOrderId` | `string(uuid)` | no |
| `transactionId` | `string(uuid)` | no |
| `status` | `string` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `redirectUrl` | `string` | no |
| `providerReference` | `string` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## WalletResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `ownerId` | `string(uuid)` | no |
| `ownerType` | `string` | no |
| `ownerName` | `string` | no |
| `balance` | `number` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## WalletWithdrawal

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `walletId` | `string(uuid)` | no |
| `amount` | `number` | no |
| `currency` | `string` | no |
| `operator` | `string` | no |
| `maskedPhone` | `string` | no |
| `status` | `string` | no |
| `providerReference` | `string` | no |
| `message` | `string` | no |
| `debitTransactionId` | `string(uuid)` | no |
| `createdAt` | `string(date-time)` | no |
| `updatedAt` | `string(date-time)` | no |

## WarehouseLayoutRequest

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `type` | `string` | yes |
| `width` | `integer(int32)` | no |
| `height` | `integer(int32)` | no |
| `layout` | `?` | no |

## WarehouseLayoutResponse

| Field | Type | Required |
|---|---|---|
| `agencyId` | `string(uuid)` | no |
| `type` | `string` | no |
| `width` | `integer(int32)` | no |
| `height` | `integer(int32)` | no |
| `layout` | `?` | no |

## WarehouseScopedResourceRequest

| Field | Type | Required |
|---|---|---|
| `resourceCode` | `string` | yes |
| `name` | `string` | yes |
| `category` | `string` | yes |
| `serialNumber` | `string` | yes |
| `latitude` | `number(double)` | no |
| `longitude` | `number(double)` | no |
| `ipAddress` | `string` | no |
| `macAddress` | `string` | no |

## WarehouseTransferResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `tenantId` | `string(uuid)` | no |
| `organizationId` | `string(uuid)` | no |
| `sourceAgencyId` | `string(uuid)` | no |
| `targetAgencyId` | `string(uuid)` | no |
| `productId` | `string(uuid)` | no |
| `referenceNumber` | `string` | no |
| `quantity` | `number` | no |
| `status` | `string` | no |

## WarehouseView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `siteId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `warehouseType` | `string` | no |
| `latitude` | `number` | no |
| `longitude` | `number` | no |
| `status` | `string` | no |

## WarrantyRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `name` | `string` | yes |
| `warrantyType` | `string` | yes |
| `durationSeconds` | `integer(int64)` | no |

## WithdrawClientApplicationServicesRequest

| Field | Type | Required |
|---|---|---|
| `serviceCodes` | `string[]` | no |
| `reviewNote` | `string` | no |

## WithdrawRequest

| Field | Type | Required |
|---|---|---|
| `accountId` | `string(uuid)` | yes |
| `amount` | `number` | yes |
| `reference` | `string` | yes |
| `sessionId` | `string(uuid)` | no |
| `registerId` | `string(uuid)` | no |
| `counterpartyActorId` | `string(uuid)` | no |
| `counterpartyThirdPartyId` | `string(uuid)` | no |

## WithdrawalAvailabilityResponse

| Field | Type | Required |
|---|---|---|
| `available` | `boolean` | no |

## WithdrawalChallengeRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |
| `phoneNumber` | `string` | no |

## WithdrawalRequest

| Field | Type | Required |
|---|---|---|
| `amount` | `number` | no |
| `currency` | `string` | no |
| `phoneNumber` | `string` | no |
| `method` | `string` | no |
| `recipientName` | `string` | no |
| `challengeToken` | `string` | no |
| `code` | `string` | no |

## WorkCenterRequest

| Field | Type | Required |
|---|---|---|
| `organizationId` | `string(uuid)` | yes |
| `siteId` | `string(uuid)` | yes |
| `code` | `string` | yes |
| `name` | `string` | yes |

## WorkCenterView

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `siteId` | `string(uuid)` | no |
| `code` | `string` | no |
| `name` | `string` | no |
| `status` | `string` | no |

## WorkflowRequestResponse

| Field | Type | Required |
|---|---|---|
| `id` | `string(uuid)` | no |
| `type` | `string` | no |
| `status` | `string` | no |
| `requestedBy` | `string` | no |
| `approvedBy` | `string` | no |
| `approvedAt` | `string(date-time)` | no |
| `payloadJson` | `string` | no |
| `updatedAt` | `string(date-time)` | no |

## WorkshopLimit

| Field | Type | Required |
|---|---|---|
| `maxQuantity` | `number` | no |
| `achievableQuantity` | `number` | no |
| `limitingOperation` | `string` | no |
| `limitingResourceId` | `string(uuid)` | no |
| `from` | `string(date-time)` | no |
| `until` | `string(date-time)` | no |
| `openingHoursKnown` | `boolean` | no |
| `capped` | `boolean` | no |

## WorkspaceAssetSummary

| Field | Type | Required |
|---|---|---|
| `totalResources` | `integer(int64)` | no |
| `assignedResources` | `integer(int64)` | no |
| `reservedResources` | `integer(int64)` | no |
| `openMaintenanceCount` | `integer(int64)` | no |

## WorkspaceDocumentSummary

| Field | Type | Required |
|---|---|---|
| `totalDocuments` | `integer(int32)` | no |
| `countsByTargetType` | `object` | no |
| `countsByCategory` | `object` | no |

## WorkspaceInventorySummary

| Field | Type | Required |
|---|---|---|
| `catalogProductCount` | `integer(int32)` | no |
| `activeCatalogProductCount` | `integer(int32)` | no |
| `scopedProductCount` | `integer(int32)` | no |
| `validatedStockMovementCount` | `integer(int32)` | no |
| `inventorySessionCount` | `integer(int32)` | no |
| `warehouseTransferCount` | `integer(int32)` | no |

## WorkspacePhysicalLayoutSummary

| Field | Type | Required |
|---|---|---|
| `totalSpaces` | `integer(int32)` | no |
| `activeSpaces` | `integer(int32)` | no |
| `rootSpaceCount` | `integer(int32)` | no |

## WorkspaceReadiness

| Field | Type | Required |
|---|---|---|
| `organizationReady` | `boolean` | no |
| `servicesReady` | `boolean` | no |
| `agenciesReady` | `boolean` | no |
| `warehousesReady` | `boolean` | no |
| `productsReady` | `boolean` | no |
| `assetsReady` | `boolean` | no |
| `physicalLayoutReady` | `boolean` | no |
| `documentsReady` | `boolean` | no |
| `ready` | `boolean` | no |
| `missingCapabilities` | `string[]` | no |
