package com.yowyob.tiibntick.core.roles.domain.model;

import java.util.Set;

import static com.yowyob.tiibntick.core.roles.domain.model.TntPermission.*;

/**
 * Canonical enumeration of all TiiBnTick business roles.
 *
 * <p>Each entry carries:
 * <ul>
 *   <li>{@code code} — unique string identifier stored in the Kernel DB (Role.code)</li>
 *   <li>{@code label} — human-readable display name</li>
 *   <li>{@code scopeType} — Kernel scope this role must be assigned within</li>
 *   <li>{@code defaultPermissions} — canonical permission set granted to this role</li>
 *   <li>{@code systemRole} — true if this role cannot be deleted or modified by tenants</li>
 * </ul>
 *
 * <p>These definitions are the authoritative source used by:
 * <ul>
 *   <li>{@link com.yowyob.tiibntick.core.roles.application.service.TntRoleDefinitionRegistry}
 *       to expose role definitions to other modules</li>
 *   <li>{@code tnt-administration-core} to provision default roles when a new tenant is created</li>
 *   <li>{@link com.yowyob.tiibntick.core.roles.application.service.TntRoleInitializationService}
 *       to verify/seed system-level roles at startup</li>
 * </ul>
 *
 * @author MANFOUO Braun
 */
public enum TntRole {

    /**
     * Manages a full agency: staff, missions, billing, reports.
     * Scope: per-agency.
     */
    AGENCY_MANAGER(
            "AGENCY_MANAGER",
            "Agency Manager",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    DELIVERY_CANCEL_ORDER,
                    // D-179 route permissions
                    DELIVERER_READ, MISSION_RELEASE, FREELANCER_LIST, FREELANCER_ORG_READ,
                    FREELANCER_ORG_SEARCH, FREELANCER_ORG_ASSIGN, HUB_READ, HUB_SEARCH,
                    HUB_MANAGE, HUB_OCCUPANCY, GEOFENCE_CHECK, POI_MANAGE,
                    DELIVERY_VIEW_OPS, DELIVERY_LIST_SENDER, DELIVERY_LIST_COURIER, DELIVERY_LIST_STATUS,
                    DELIVERY_FAIL, NOTIFICATION_SEND,
                    MISSION_ASSIGN,
                    DELIVERY_CANCEL, DELIVERY_CREATE_DIRECT,
                    AGENCY_READ, AGENCY_WRITE, AGENCY_MANAGE,
                    BRANCH_READ, BRANCH_WRITE, BRANCH_MANAGE,
                    ACTOR_READ, RATING_READ, ACTOR_WRITE, ACTOR_APPROVE,
                    RATING_CREATE, LOYALTY_READ,
                    BILLING_READ, BILLING_WRITE,
                    INVOICE_READ, INVOICE_ISSUE,
                    WALLET_READ,
                    REPORT_READ, REPORT_EXPORT,
                    ANNOUNCEMENT_RESPOND, ANNOUNCEMENT_ELECT,
                    DISPUTE_READ, DISPUTE_RESOLVE,
                    INCIDENT_READ, INCIDENT_MANAGE,
                    TRUST_READ, TRUST_VERIFY,
                    RESOURCE_READ, RESOURCE_WRITE, RESOURCE_RESERVE,

                    ROUTE_COMPUTE,
                    ORGANIZATION_DELIVERY_SETTINGS_READ, ORGANIZATION_DELIVERY_SETTINGS_WRITE
            )
    ),

    /**
     * Manages a branch (antenne) under an agency: daily operations, local staff.
     * Scope: per-agency (branch-level context managed in application).
     */
    BRANCH_MANAGER(
            "BRANCH_MANAGER",
            "Branch Manager",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    // D-179 route permissions
                    DELIVERER_READ, MISSION_RELEASE, HUB_READ, DELIVERY_VIEW_OPS,
                    DELIVERY_LIST_STATUS, NOTIFICATION_SEND,
                    MISSION_ASSIGN,
                    DELIVERY_CANCEL, DELIVERY_CREATE_DIRECT,
                    AGENCY_READ,
                    BRANCH_READ, BRANCH_WRITE, BRANCH_MANAGE,
                    ACTOR_READ, RATING_READ, ACTOR_WRITE,
                    RATING_CREATE, LOYALTY_READ,
                    BILLING_READ,
                    INVOICE_READ,
                    REPORT_READ,
                    ANNOUNCEMENT_RESPOND,
                    DISPUTE_READ,
                    INCIDENT_READ, INCIDENT_MANAGE,
                    TRUST_READ,
                    RESOURCE_READ,
                    ORGANIZATION_DELIVERY_SETTINGS_READ
            )
    ),

    /**
     * Salaried deliverer permanently attached to an agency.
     * Can start and complete missions assigned to them.
     * Scope: per-agency.
     */
    PERMANENT_DELIVERER(
            "PERMANENT_DELIVERER",
            "Permanent Deliverer",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    // D-179 route permissions
                    LOCATION_UPDATE, MISSION_RELEASE, HUB_SEARCH,
                    GEOFENCE_CHECK, DELIVERY_VIEW_OPS, DELIVERY_LIST_COURIER, DELIVERY_RELAY_HANDOFF,
                    DELIVERY_FAIL, NOTIFICATION_READ, NOTIFICATION_PREFERENCES,
                    MISSION_START, MISSION_COMPLETE,
                    DELIVERY_CONFIRM,
                    ACTOR_READ, RATING_READ,
                    WALLET_READ,
                    TRUST_READ, TRUST_VERIFY,
                    DISPUTE_CREATE,
                    INCIDENT_CREATE, INCIDENT_READ,
                    ORGANIZATION_DELIVERY_SETTINGS_READ
            )
    ),

    /**
     * Independent deliverer (auto-entrepreneur) who responds to announcements
     * and may be temporarily associated with agencies.
     * Scope: tenant (cross-agency).
     */
    FREELANCER(
            "FREELANCER",
            "Freelancer Deliverer",
            RoleScopeType.TENANT,
            true,
            Set.of(
                    DELIVERY_CANCEL,
                    // D-179 route permissions
                    LOCATION_UPDATE, FREELANCER_ASSOCIATE, FREELANCER_ORG_JOIN, FREELANCER_ORG_OWNER, FREELANCER_ORG_READ, HUB_SEARCH, GEOFENCE_CHECK, DELIVERY_VIEW_OPS, DELIVERY_LIST_COURIER,
                    DELIVERY_RELAY_HANDOFF, DELIVERY_FAIL, NOTIFICATION_READ, NOTIFICATION_PREFERENCES,
                    MISSION_START, MISSION_COMPLETE,
                    DELIVERY_CONFIRM,
                    ANNOUNCEMENT_RESPOND, ANNOUNCEMENT_ELECT,
                    ACTOR_READ, RATING_READ, RATING_CREATE,
                    INVOICE_READ, REPORT_OWN,
                    WALLET_READ, WALLET_WRITE,
                    PAYMENT_PROCESS,
                    TRUST_READ, TRUST_VERIFY,
                    DISPUTE_CREATE, DISPUTE_READ,
                    INCIDENT_CREATE, INCIDENT_READ
            )
    ),

    /**
     * Operates a relay point (hub): receives, stores, and hands off parcels.
     * Scope: per-agency (linked to a specific hub).
     */
    RELAY_OPERATOR(
            "RELAY_OPERATOR",
            "Relay Point Operator",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    // D-179 route permissions
                    HUB_SEARCH, HUB_OCCUPANCY, DELIVERY_RELAY_HANDOFF,
                    DELIVERY_CONFIRM,
                    TRUST_READ, TRUST_VERIFY, TRUST_ANCHOR,
                    DISPUTE_CREATE,
                    INCIDENT_CREATE, INCIDENT_READ,
                    ORGANIZATION_DELIVERY_SETTINGS_READ,
                    // The counter reads the stock, the expected parcels and the opening hours of its point,
                    // and takes shipments for the point's customers (the owner's account pays: see RELAY_POINT_MANAGER)
                    RELAY_POINT_READ, RELAY_POINT_SHIPMENT_CREATE
            )
    ),

    /**
     * Manages an agency-owned relay hub: validates deposit/withdraw, stock, QR handoffs.
     * Scope: per-agency (linked to a specific AgencyRelayHub).
     */
    AGENCY_HUB_OPERATOR(
            "AGENCY_HUB_OPERATOR",
            "Agency Hub Operator",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    // D-179 route permissions
                    HUB_READ,
                    DELIVERY_CONFIRM,
                    TRUST_READ, TRUST_VERIFY, TRUST_ANCHOR,
                    DISPUTE_CREATE,
                    INCIDENT_CREATE, INCIDENT_READ,
                    ACTOR_READ, RATING_READ,
                    ORGANIZATION_DELIVERY_SETTINGS_READ
            )
    ),

    /**
     * End client: creates delivery announcements, tracks parcels, processes payments.
     * Scope: tenant (cross-agency — a client can use multiple agencies).
     */
    CLIENT(
            "CLIENT",
            "Client / Sender",
            RoleScopeType.TENANT,
            true,
            Set.of(
                    DELIVERY_CANCEL_ORDER,
                    // D-179 route permissions
                    FREELANCER_ORG_SEARCH, DELIVERY_LIST_SENDER, NOTIFICATION_READ, NOTIFICATION_PREFERENCES,
                    ANNOUNCEMENT_CREATE, ANNOUNCEMENT_UPDATE,
                    ANNOUNCEMENT_ELECT,
                    DELIVERY_CANCEL,
                    RATING_CREATE, RATING_READ, LOYALTY_READ,
                    BILLING_READ,
                    INVOICE_READ,
                    WALLET_READ, WALLET_WRITE,
                    PAYMENT_PROCESS,
                    TRUST_READ, TRUST_VERIFY,
                    DISPUTE_CREATE, DISPUTE_READ,
                    // Market, buyer side
                    MARKET_ORDER_CREATE, MARKET_QUOTE_CREATE, MARKET_REVIEW_CREATE, MARKET_CONTRACT_SIGN
                    // No INCIDENT_*: a client contests through a dispute, never reports a field incident.
            )
    ),

    /**
     * Customer support agent: read-only across most modules, can resolve disputes.
     * Scope: tenant.
     */
    SUPPORT_AGENT(
            "SUPPORT_AGENT",
            "Support Agent",
            RoleScopeType.TENANT,
            true,
            Set.of(
                    // D-179 route permissions
                    DELIVERY_LIST_SENDER, NOTIFICATION_SEND,
                    NOTIFICATION_SUPPORT, NOTIFICATION_READ,
                    ACTOR_READ, RATING_READ,
                    // KYC validation and moderation of the freelancer micro-organisations (D-220)
                    KYC_VALIDATE, FREELANCER_ORG_MODERATE, FREELANCER_ORG_READ,
                    AGENCY_READ,
                    LOYALTY_READ,
                    BILLING_READ,
                    INVOICE_READ,
                    REPORT_READ,
                    TRUST_READ, TRUST_VERIFY,
                    DISPUTE_READ, DISPUTE_RESOLVE,
                    INCIDENT_READ, INCIDENT_MANAGE
            )
    ),

    /**
     * Platform mediator: arbitrates disputes between clients and deliverers and handles field
     * incidents. Reads every dispute and incident of the tenant, takes a case, requests and
     * verifies evidence, rules, sets a compensation and closes. Cannot move money directly nor
     * administer users. Assigned by a platform administrator; never granted automatically.
     * Scope: tenant.
     */
    MEDIATOR(
            "MEDIATOR",
            "Dispute Mediator",
            RoleScopeType.TENANT,
            true,
            Set.of(
                    ACTOR_READ, RATING_READ,
                    LOYALTY_READ,
                    BILLING_READ,
                    INVOICE_READ,
                    TRUST_READ, TRUST_VERIFY,
                    DISPUTE_READ, DISPUTE_RESOLVE,
                    INCIDENT_READ, INCIDENT_MANAGE
            )
    ),

    /**
     * Organization-level administrator: manages multiple agencies under a conglomerate.
     * Scope: organization.
     */
    ORG_ADMIN(
            "ORG_ADMIN",
            "Organization Administrator",
            RoleScopeType.ORGANIZATION,
            true,
            Set.of(
                    AGENCY_READ, AGENCY_WRITE, AGENCY_MANAGE,
                    BRANCH_READ,
                    ACTOR_READ, RATING_READ, ACTOR_WRITE, ACTOR_APPROVE,
                    RATING_CREATE, LOYALTY_READ,
                    BILLING_READ, BILLING_WRITE,
                    INVOICE_READ,
                    REPORT_READ, REPORT_EXPORT,
                    DISPUTE_READ, DISPUTE_RESOLVE,
                    INCIDENT_READ, INCIDENT_MANAGE,
                    TRUST_READ, TRUST_VERIFY,

                    RESOURCE_READ, RESOURCE_WRITE,
                    ADMIN_SETTINGS,
                    ORGANIZATION_DELIVERY_SETTINGS_READ, ORGANIZATION_DELIVERY_SETTINGS_WRITE
            )
    ),

    /**
     * Owner of a TiiBnTick POINT relay point or of a network of relay points: the Kernel organization of the network.
     * Granted automatically when the first relay point is opened. Staff of a point act through their own roles.
     */
    RELAY_POINT_OWNER(
            "RELAY_POINT_OWNER",
            "Relay Point Owner",
            RoleScopeType.ORGANIZATION,
            true,
            Set.of(
                    RELAY_POINT_READ, RELAY_POINT_MANAGE, RELAY_POINT_PRICING,
                    RELAY_POINT_FLEET_READ, RELAY_POINT_FLEET_WRITE, RELAY_POINT_FLEET_RETIRE,
                    RELAY_POINT_TEAM_READ, RELAY_POINT_TEAM_MANAGE,
                    RELAY_POINT_SHIPMENT_CREATE, RELAY_POINT_SHIPMENT_SELECT,
                    HUB_READ, HUB_SEARCH, HUB_OCCUPANCY, DELIVERY_RELAY_HANDOFF, DELIVERY_CONFIRM,
                    TRUST_READ, TRUST_VERIFY, TRUST_ANCHOR,
                    DISPUTE_CREATE, DISPUTE_READ, INCIDENT_CREATE, INCIDENT_READ,
                    ANNOUNCEMENT_CREATE, ANNOUNCEMENT_UPDATE, ANNOUNCEMENT_ELECT,
                    DELIVERY_LIST_SENDER, DELIVERY_CANCEL_ORDER,
                    BILLING_READ, INVOICE_READ, WALLET_READ, WALLET_WRITE, PAYMENT_PROCESS,
                    ORGANIZATION_DELIVERY_SETTINGS_READ
            )
    ),

    /**
     * Delegated manager of one TiiBnTick POINT relay point (an agency of the owner's network): runs the counter, the
     * opening hours and the fleet, and manages operators and drivers. No fees, no retirement of vehicles, no billing.
     */
    RELAY_POINT_MANAGER(
            "RELAY_POINT_MANAGER",
            "Relay Point Manager",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    RELAY_POINT_READ, RELAY_POINT_MANAGE,
                    RELAY_POINT_FLEET_READ, RELAY_POINT_FLEET_WRITE,
                    RELAY_POINT_TEAM_READ, RELAY_POINT_TEAM_MANAGE,
                    RELAY_POINT_SHIPMENT_CREATE, RELAY_POINT_SHIPMENT_SELECT,
                    HUB_READ, HUB_SEARCH, HUB_OCCUPANCY, DELIVERY_RELAY_HANDOFF, DELIVERY_CONFIRM,
                    TRUST_READ, TRUST_VERIFY, TRUST_ANCHOR,
                    DISPUTE_CREATE, INCIDENT_CREATE, INCIDENT_READ,
                    ORGANIZATION_DELIVERY_SETTINGS_READ
            )
    ),

    /**
     * Driver or courier of a TiiBnTick POINT relay point, permanent or independent (the contract type is data of the
     * team membership, not a role). Distinct from {@link #PERMANENT_DELIVERER}, which belongs to the Agency product.
     * Works in Go, in POINT and in the mobile application; may serve several relay points (one assignment per point).
     */
    RELAY_POINT_DRIVER(
            "RELAY_POINT_DRIVER",
            "Relay Point Driver",
            RoleScopeType.AGENCY,
            true,
            Set.of(
                    MISSION_START, MISSION_COMPLETE,
                    DELIVERY_CONFIRM, DELIVERY_FAIL, DELIVERY_LIST_COURIER, DELIVERY_VIEW_OPS, DELIVERY_RELAY_HANDOFF,
                    LOCATION_UPDATE, GEOFENCE_CHECK,
                    INCIDENT_CREATE, INCIDENT_READ, DISPUTE_CREATE,
                    RELAY_POINT_FLEET_READ,
                    NOTIFICATION_READ, NOTIFICATION_PREFERENCES
            )
    ),

    /**
     * Provider of the Market (an agency, an independent courier or a relay point): its listing, offers, campaigns,
     * merchant contracts, quote answers and the orders it receives. Granted automatically when the account creates its
     * first listing, or by an administrator for the providers that existed before (the Kernel does not link an actor
     * to a user account, so no mass grant is possible). The permissions are evaluated on the end user that the Market
     * backend forwards (decision D-231).
     */
    MARKET_PROVIDER(
            "MARKET_PROVIDER",
            "Market Provider",
            RoleScopeType.TENANT,
            true,
            Set.of(
                    RATING_READ, NOTIFICATION_READ, NOTIFICATION_PREFERENCES,
                    MARKET_LISTING_WRITE, MARKET_OFFER_WRITE, MARKET_CAMPAIGN_WRITE, MARKET_CONTRACT_WRITE,
                    MARKET_QUOTE_RESPOND, MARKET_ORDER_MANAGE
            )
    ),

    /** Moderator of the Market: approves, rejects and suspends listings, approves, rejects and flags reviews. */
    MARKET_MODERATOR(
            "MARKET_MODERATOR",
            "Market Moderator",
            RoleScopeType.TENANT,
            true,
            Set.of(MARKET_MODERATION_ADMIN_READ, MARKET_MODERATION_ADMIN_MANAGE)
    ),

    /**
     * System-level TiiBnTick platform administrator.
     * Has ALL permissions. Scope: system. Cannot be assigned to normal users.
     */
    TNT_ADMIN(
            "TNT_ADMIN",
            "TiiBnTick System Administrator",
            RoleScopeType.SYSTEM,
            true,
            Set.of(ALL)
    );

    private final String code;
    private final String label;
    private final RoleScopeType scopeType;
    private final boolean systemRole;
    private final Set<String> defaultPermissions;

    TntRole(String code, String label, RoleScopeType scopeType, boolean systemRole, Set<String> defaultPermissions) {
        this.code = code;
        this.label = label;
        this.scopeType = scopeType;
        this.systemRole = systemRole;
        this.defaultPermissions = Set.copyOf(defaultPermissions);
    }

    public String code() { return code; }
    public String label() { return label; }
    public RoleScopeType scopeType() { return scopeType; }
    public boolean isSystemRole() { return systemRole; }
    public Set<String> defaultPermissions() { return defaultPermissions; }

    /**
     * Finds a TntRole by its code string.
     *
     * @throws IllegalArgumentException if the code is not a known TiiBnTick role
     */
    public static TntRole fromCode(String code) {
        for (TntRole role : values()) {
            if (role.code.equalsIgnoreCase(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown TiiBnTick role code: " + code);
    }

    /**
     * Returns true if the given code corresponds to a known TiiBnTick role.
     */
    public static boolean isKnownRole(String code) {
        for (TntRole role : values()) {
            if (role.code.equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }
}
