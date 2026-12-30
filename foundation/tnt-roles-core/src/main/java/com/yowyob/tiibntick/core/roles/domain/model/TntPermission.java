package com.yowyob.tiibntick.core.roles.domain.model;

/**
 * Centralized catalog of all TiiBnTick granular permission strings.
 *
 * <p>Format: {@code resource:action}. When assigned through the Kernel's
 * {@code RolesPermissionResolver}, permissions are stored in the JWT with a
 * scope suffix appended by the Kernel: {@code resource:action#AGENCY:<id>}.
 * The evaluator in {@link com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator}
 * handles both bare and scoped variants transparently.
 *
 * <p>All consumers must import from here — never hardcode permission strings inline.
 *
 * @author MANFOUO Braun
 */
public final class TntPermission {

    private TntPermission() {}

    // ─────────────────────────────────────────────────────────────
    // MISSION — Core logistics unit (a delivery job)
    // ─────────────────────────────────────────────────────────────

    public static final String MISSION_ASSIGN   = "mission:assign";
    public static final String MISSION_START    = "mission:start";
    public static final String MISSION_COMPLETE = "mission:complete";

    // ─────────────────────────────────────────────────────────────
    // DELIVERY — Physical parcel lifecycle
    // ─────────────────────────────────────────────────────────────

    public static final String DELIVERY_CONFIRM = "delivery:confirm";
    /** Cancel a delivery: its sender, its assigned deliverer or an agency manager. */
    public static final String DELIVERY_CANCEL  = "delivery:cancel";
    /** Create a delivery directly, without publishing an announcement first (agency flow). */
    public static final String DELIVERY_CREATE_DIRECT = "delivery:create-direct";

    // ─────────────────────────────────────────────────────────────
    // ANNOUNCEMENT — TiiBnPick delivery request announcements
    // ─────────────────────────────────────────────────────────────

    public static final String ANNOUNCEMENT_CREATE  = "announcement:create";
    public static final String ANNOUNCEMENT_UPDATE  = "announcement:update";
    public static final String ANNOUNCEMENT_RESPOND = "announcement:respond";
    public static final String ANNOUNCEMENT_ELECT   = "announcement:elect";

    // ─────────────────────────────────────────────────────────────
    // AGENCY — Agency and branch management
    // ─────────────────────────────────────────────────────────────

    public static final String AGENCY_READ   = "agency:read";
    public static final String AGENCY_WRITE  = "agency:write";
    public static final String AGENCY_MANAGE = "agency:manage";
    public static final String BRANCH_READ   = "branch:read";
    public static final String BRANCH_WRITE  = "branch:write";
    public static final String BRANCH_MANAGE = "branch:manage";

    // ─────────────────────────────────────────────────────────────
    // ACTOR — Deliverer and freelancer profiles
    // ─────────────────────────────────────────────────────────────

    public static final String ACTOR_READ    = "actor:read";
    public static final String ACTOR_WRITE   = "actor:write";
    public static final String ACTOR_APPROVE = "actor:approve";

    // ─────────────────────────────────────────────────────────────
    // RATING / LOYALTY — Generic grants for the third-party ratings and the loyalty account
    // (tnt-tp-core), so that an end user (client, livreur) can rate a mission and read their own
    // loyalty tier without holding the broader actor:write / billing:write permissions.
    // ─────────────────────────────────────────────────────────────

    public static final String RATING_CREATE = "rating:create";
    public static final String RATING_READ   = "rating:read";
    public static final String LOYALTY_READ  = "loyalty:read";

    // ─────────────────────────────────────────────────────────────
    // FREELANCER — Freelancer profile (FreelancerController, actor-core)
    // ─────────────────────────────────────────────────────────────

    /** Read one's own freelancer profile ({@code GET /api/v1/freelancers/me}). */

    // ─────────────────────────────────────────────────────────────
    // ROUTE & GEO — Route optimization and geolocation
    // ─────────────────────────────────────────────────────────────

    public static final String ROUTE_COMPUTE = "route:compute";

    // ─────────────────────────────────────────────────────────────
    // RELAY — Relay point / hub operations
    // ─────────────────────────────────────────────────────────────

    /**
     * Revoke a relay point / hub for good, with a reason (maintainer decision D-129). Deliberately granted to no
     * role's defaultPermissions: only TNT_ADMIN's "*" wildcard satisfies it (platform administrator only).
     */
    public static final String RELAY_REVOKE  = "relay:revoke";
    /**
     * Approve, reject, suspend or reactivate a relay hub through the core routes (maintainer decision D-141).
     * Deliberately granted to no role's defaultPermissions: only TNT_ADMIN's "*" wildcard satisfies it. The
     * revocation keeps its own {@link #RELAY_REVOKE}.
     */
    public static final String RELAY_APPROVE = "relay:approve";

    // ─────────────────────────────────────────────────────────────
    // PERSON REGISTRY — standing and identity verification (D-257 to D-263)
    // Deliberately granted to no role's defaultPermissions: only TNT_ADMIN's "*" wildcard satisfies them.
    // ─────────────────────────────────────────────────────────────

    /** List persons, read one person's file and history, read the support messages. */
    public static final String USER_READ = "user:read";
    /** Restrict, suspend, ban or reinstate a person; handle support messages. */
    public static final String USER_SANCTION = "user:sanction";
    /** Approve or reject a person's identity verification. */
    public static final String USER_KYC_VALIDATE = "user-kyc:validate";
    /** Change the identity switches of the platform (delivery, withdrawal, relay operation). */
    public static final String PLATFORM_OPTIONS_IDENTITY_MANAGE = "platform-options:identity-manage";
    /** Change the limits on wrong handover codes (attempts, block duration, alert threshold). */
    public static final String PLATFORM_OPTIONS_HANDOVER_MANAGE = "platform-options:handover-manage";
    /** Change the fee added to a delivery when the sender changes the recipient after the pickup. */
    public static final String PLATFORM_OPTIONS_PARCEL_RULES_MANAGE = "platform-options:parcel-rules-manage";
    /** Read and change the mode of the person gate (OFF, OBSERVE, ENFORCE) without a redeployment. */
    public static final String PLATFORM_OPTIONS_ACCOUNT_GATE_MANAGE = "platform-options:account-gate-manage";
    /** List and settle the supplements added when a recipient is changed after the pickup. */
    public static final String PARCEL_SUPPLEMENT_MANAGE = "parcel-supplement:manage";
    /** Read the deliveries whose handover codes were mistyped too often. */
    public static final String HANDOVER_SUPERVISE = "handover:supervise";
    /** Change the settings and the rules catalogue of the automatic notification system (switches, quiet hours, caps, retries). */
    public static final String PLATFORM_OPTIONS_NOTIFY_MANAGE = "platform-options:notify-manage";
    /** Read the notification outbox and its statistics, replay a failed message, cancel a pending or scheduled one. */
    public static final String NOTIFY_SUPERVISE = "notify:supervise";

    // ─────────────────────────────────────────────────────────────
    // BILLING — Invoices, pricing and billing engine
    // ─────────────────────────────────────────────────────────────

    public static final String BILLING_READ  = "billing:read";
    public static final String BILLING_WRITE = "billing:write";
    public static final String INVOICE_READ  = "invoice:read";
    public static final String INVOICE_ISSUE = "invoice:issue";

    // ─────────────────────────────────────────────────────────────
    // WALLET — Mobile money and in-app wallet
    // ─────────────────────────────────────────────────────────────

    public static final String WALLET_READ    = "wallet:read";
    public static final String WALLET_WRITE   = "wallet:write";
    public static final String WALLET_ADMIN   = "wallet:admin";
    public static final String PAYMENT_PROCESS = "payment:process";

    // ─────────────────────────────────────────────────────────────
    // REPORT — Analytics and financial reports
    // ─────────────────────────────────────────────────────────────

    public static final String REPORT_READ   = "report:read";
    public static final String REPORT_EXPORT = "report:export";
    /** Run the per-issuer reports restricted to one's own invoices (drivers, no management scope). */
    public static final String REPORT_OWN    = "report:own";

    // ─────────────────────────────────────────────────────────────
    // TRUST — Blockchain proof and verification (TiiBnTick Trust)
    // ─────────────────────────────────────────────────────────────

    public static final String TRUST_READ   = "trust:read";
    public static final String TRUST_VERIFY = "trust:verify";
    public static final String TRUST_ANCHOR = "trust:anchor";

    // ─────────────────────────────────────────────────────────────
    // ADMIN — Administrative operations (used by tnt-administration-core)
    // ─────────────────────────────────────────────────────────────

    public static final String ADMIN_SETTINGS    = "admin:settings";

    // ─────────────────────────────────────────────────────────────
    // PLATFORM — Platform-client identity management (tnt-platform-gateway-core
    // admin API). Deliberately NOT granted to any TntRole's defaultPermissions
    // below (unlike ADMIN_ROLES/ADMIN_USERS/ADMIN_AUDIT, which AGENCY_MANAGER and
    // ORG_ADMIN also carry) — only TNT_ADMIN's "*" wildcard satisfies this, making
    // it exclusive to the system administrator by construction. See
    // docs/auth/platform-client-management-design.md §4.
    // ─────────────────────────────────────────────────────────────

    public static final String PLATFORM_CLIENTS_MANAGE = "platform:clients";

    /**
     * TiiBnTick platform administration (platform-wide settings such as the delivery thresholds,
     * {@code /api/v1/admin/settings/delivery-thresholds}). Like {@link #PLATFORM_CLIENTS_MANAGE}, granted to no
     * role's defaultPermissions: only TNT_ADMIN's {@code *} satisfies it. Checked as
     * {@code @RequirePermission(resource = "tnt:platform", action = "admin")}.
     */
    public static final String TNT_PLATFORM_ADMIN = "tnt:platform:admin";

    // ─────────────────────────────────────────────────────────────
    // ADMINISTRATION — fine authorities of the platform administrator (PlatformAdminAuthorities.AUTHORITIES),
    // checked by the administration services as @RequirePermission(resource = "administration",
    // action = "roles:read"...). Held by no TntRole: only TNT_ADMIN ("*") satisfies them.
    // ─────────────────────────────────────────────────────────────

    public static final String ADMINISTRATION_PERMISSIONS_READ = "administration:permissions:read";
    public static final String ADMINISTRATION_ROLES_READ       = "administration:roles:read";
    public static final String ADMINISTRATION_ROLES_WRITE      = "administration:roles:write";
    public static final String ADMINISTRATION_SETTINGS_READ    = "administration:settings:read";
    public static final String ADMINISTRATION_SETTINGS_WRITE   = "administration:settings:write";

    /**
     * Cancelling an invoice ({@code InvoiceService#cancel}). Held by no role: administrator only until the
     * maintainer decides which business role may cancel (see questions-savio-tenant-unique / permissions file).
     */
    public static final String INVOICE_CANCEL = "invoice:cancel";

    // ─────────────────────────────────────────────────────────────
    // ORGANIZATION DELIVERY SETTINGS — per-organization overrides of the platform delivery
    // thresholds (TiiBnTick Agency, decision D-087 / [B.5] of decisions-evenements-colis-livraison.md).
    // The agency's manager decides who in the organization may change them: AGENCY_MANAGER and
    // ORG_ADMIN hold WRITE by default and grant it to the members they choose (Kernel role of
    // the agency); every agency-scoped role can READ the effective values.
    // Checked as @RequirePermission(resource = "organization:delivery-settings", action = "read"|"write").
    // ─────────────────────────────────────────────────────────────

    public static final String ORGANIZATION_DELIVERY_SETTINGS_READ  = "organization:delivery-settings:read";
    public static final String ORGANIZATION_DELIVERY_SETTINGS_WRITE = "organization:delivery-settings:write";

    // ─────────────────────────────────────────────────────────────
    // DISPUTE — Delivery dispute management
    // ─────────────────────────────────────────────────────────────

    public static final String DISPUTE_CREATE  = "dispute:create";
    public static final String DISPUTE_READ    = "dispute:read";
    public static final String DISPUTE_RESOLVE = "dispute:resolve";

    // ─────────────────────────────────────────────────────────────
    // INCIDENT — Delivery incident management (tnt-incident-core)
    // ─────────────────────────────────────────────────────────────

    public static final String INCIDENT_CREATE = "incident:create";
    public static final String INCIDENT_READ   = "incident:read";
    public static final String INCIDENT_MANAGE = "incident:manage";

    // ─────────────────────────────────────────────────────────────
    // MEDIA — QR codes, delivery proofs, PDF bordereaux
    // ─────────────────────────────────────────────────────────────


    // ─────────────────────────────────────────────────────────────
    // SETTINGS — Tenant-level configuration
    // ─────────────────────────────────────────────────────────────


    // ─────────────────────────────────────────────────────────────
    // PRODUCT / INVENTORY — Service offers and logistics inventory
    // ─────────────────────────────────────────────────────────────


    // ─────────────────────────────────────────────────────────────
    // RESOURCE — Vehicles and logistics equipment
    // ─────────────────────────────────────────────────────────────

    public static final String RESOURCE_READ    = "resource:read";
    public static final String RESOURCE_WRITE   = "resource:write";
    public static final String RESOURCE_RESERVE = "resource:reserve";

    // ─────────────────────────────────────────────────────────────
    // ROUTE PERMISSIONS (D-179) — one permission per kind of action, replacing the former hasRole(...) checks
    // Each one is carried by the roles that could call the route before (see TntRole); TNT_ADMIN holds all through "*".
    // freelancer-org:owner is held by NO role: the routes it guards were reachable only through the FREELANCER_OWNER token
    // role, which no token carries, so they stay administrator-only until an ownership check exists.
    // ─────────────────────────────────────────────────────────────

    public static final String DELIVERER_READ = "deliverer:read";
    public static final String DELIVERY_FAIL = "delivery:fail";
    public static final String DELIVERY_LIST_COURIER = "delivery:list-courier";
    public static final String DELIVERY_LIST_SENDER = "delivery:list-sender";
    public static final String DELIVERY_LIST_STATUS = "delivery:list-status";
    public static final String DELIVERY_RELAY_HANDOFF = "delivery:relay-handoff";
    public static final String DELIVERY_CANCEL_ORDER = "delivery:cancel-order";
    public static final String DELIVERY_VIEW_OPS = "delivery:view-ops";
    public static final String FREELANCER_ORG_ASSIGN = "freelancer-org:assign";
    public static final String FREELANCER_ORG_JOIN = "freelancer-org:join";
    public static final String FREELANCER_ORG_MODERATE = "freelancer-org:moderate";
    public static final String FREELANCER_ORG_OWNER = "freelancer-org:owner";
    public static final String FREELANCER_ORG_READ = "freelancer-org:read";
    public static final String FREELANCER_ORG_SEARCH = "freelancer-org:search";
    public static final String FREELANCER_ASSOCIATE = "freelancer:associate";
    public static final String FREELANCER_LIST = "freelancer:list";
    public static final String GEOFENCE_CHECK = "geofence:check";
    public static final String HUB_MANAGE = "hub:manage";
    public static final String HUB_OCCUPANCY = "hub:occupancy";
    public static final String HUB_READ = "hub:read";
    public static final String HUB_SEARCH = "hub:search";
    public static final String KYC_VALIDATE = "kyc:validate";
    public static final String LOCATION_UPDATE = "location:update";
    public static final String MISSION_RELEASE = "mission:release";
    public static final String NOTIFICATION_PREFERENCES = "notification:preferences";
    public static final String NOTIFICATION_READ = "notification:read";
    public static final String NOTIFICATION_SEND = "notification:send";
    public static final String NOTIFICATION_SUPPORT = "notification:support";
    public static final String POI_MANAGE = "poi:manage";

    // ─────────────────────────────────────────────────────────────
    // PLATFORM ADMINISTRATION SCREENS (D-179) — "<domain>-admin:read|manage"
    // Deliberately granted to no TntRole: only the "*" of TNT_ADMIN satisfies them (like PLATFORM_CLIENTS_MANAGE).
    // gofp-admin:read / gofp-admin:manage are the Go-Freelancer instance of the same scheme (they were checked but undeclared).
    // ─────────────────────────────────────────────────────────────

    public static final String AGENCY_ADMIN_READ = "agency-admin:read";
    public static final String ANNOUNCEMENT_ADMIN_MANAGE = "announcement-admin:manage";
    public static final String ANNOUNCEMENT_ADMIN_READ = "announcement-admin:read";
    public static final String AUDIT_ADMIN_READ = "audit-admin:read";
    public static final String BILLING_TEMPLATE_ADMIN_MANAGE = "billing-template-admin:manage";
    public static final String BILLING_TEMPLATE_ADMIN_READ = "billing-template-admin:read";
    public static final String CHAT_ADMIN_MANAGE = "chat-admin:manage";
    public static final String CHAT_ADMIN_READ = "chat-admin:read";
    public static final String DELIVERY_ADMIN_MANAGE = "delivery-admin:manage";
    public static final String DELIVERY_ADMIN_READ = "delivery-admin:read";
    public static final String DISPUTE_ADMIN_READ = "dispute-admin:read";
    public static final String ESCROW_ADMIN_MANAGE = "escrow-admin:manage";
    public static final String ESCROW_ADMIN_READ = "escrow-admin:read";
    public static final String FREELANCER_ORG_ADMIN_READ = "freelancer-org-admin:read";
    public static final String FREELANCER_ORG_ADMIN_MANAGE = "freelancer-org-admin:manage";
    public static final String GEO_ADMIN_READ = "geo-admin:read";
    public static final String GOFP_ADMIN_MANAGE = "gofp-admin:manage";
    public static final String GOFP_ADMIN_READ = "gofp-admin:read";
    public static final String I18N_ADMIN_MANAGE = "i18n-admin:manage";
    public static final String INCIDENT_ADMIN_READ = "incident-admin:read";
    public static final String MARKET_COMMERCE_ADMIN_MANAGE = "market-commerce-admin:manage";
    public static final String MARKET_COMMERCE_ADMIN_READ = "market-commerce-admin:read";
    public static final String MARKET_MODERATION_ADMIN_MANAGE = "market-moderation-admin:manage";
    public static final String MARKET_MODERATION_ADMIN_READ = "market-moderation-admin:read";

    // ─────────────────────────────────────────────────────────────
    // MARKET — provider and buyer functions (D-231). Evaluated on the end user forwarded by the Market backend
    // (see MarketAccess); reading, searching and the public showcase need no permission.
    // ─────────────────────────────────────────────────────────────

    /** Provider: change, submit for review, unpublish or delete one's listing. (Creating the first one makes a provider.) */
    public static final String MARKET_LISTING_WRITE = "market-listing:write";
    /** Provider: create, change, activate, deactivate and archive service offers. */
    public static final String MARKET_OFFER_WRITE = "market-offer:write";
    /** Provider: create, activate, pause and end campaigns and promo codes. */
    public static final String MARKET_CAMPAIGN_WRITE = "market-campaign:write";
    /** Provider: open a contract negotiation, countersign, terminate or renew a merchant contract. */
    public static final String MARKET_CONTRACT_WRITE = "market-contract:write";
    /** Buyer (merchant): sign a merchant contract. */
    public static final String MARKET_CONTRACT_SIGN = "market-contract:sign";
    /** Provider: answer a quote request. */
    public static final String MARKET_QUOTE_RESPOND = "market-quote:respond";
    /** Buyer: ask for a quote, choose, reject or cancel. */
    public static final String MARKET_QUOTE_CREATE = "market-quote:create";
    /** Provider: process a received order (confirm, dispatch, in transit, delivered, complete). */
    public static final String MARKET_ORDER_MANAGE = "market-order:manage";
    /** Buyer: place an order, pay it, cancel it. */
    public static final String MARKET_ORDER_CREATE = "market-order:create";
    /** Buyer: leave a review on a provider. */
    public static final String MARKET_REVIEW_CREATE = "market-review:create";
    public static final String MARKET_PROVIDER_ADMIN_READ = "market-provider-admin:read";
    public static final String NOTIFY_ADMIN_MANAGE = "notify-admin:manage";
    public static final String NOTIFY_ADMIN_READ = "notify-admin:read";
    public static final String PARCEL_ADMIN_MANAGE = "parcel-admin:manage";
    public static final String PARCEL_ADMIN_READ = "parcel-admin:read";
    public static final String RATING_ADMIN_MANAGE = "rating-admin:manage";
    public static final String RATING_ADMIN_READ = "rating-admin:read";
    public static final String SELECTION_ADMIN_READ = "selection-admin:read";
    public static final String TP_ADMIN_READ = "tp-admin:read";

    // ─────────────────────────────────────────────────────────────
    // RELAY POINT (POINT) — owner, manager, staff and drivers of a relay point
    // ─────────────────────────────────────────────────────────────

    /** Read the relay point: stock, expected and unretrieved parcels, opening hours, fees. */
    public static final String RELAY_POINT_READ = "relay-point:read";
    /** Opening hours, pause and reactivation, capacity and storage of the relay point. */
    public static final String RELAY_POINT_MANAGE = "relay-point:manage";
    /** Change the fees of the relay point. */
    public static final String RELAY_POINT_PRICING = "relay-point:pricing";
    /** Read the fleet of the relay point. */
    public static final String RELAY_POINT_FLEET_READ = "relay-point-fleet:read";
    /** Register a vehicle, put a driver at the wheel or release him, send a vehicle to maintenance. */
    public static final String RELAY_POINT_FLEET_WRITE = "relay-point-fleet:write";
    /** Take a vehicle out of service for good. */
    public static final String RELAY_POINT_FLEET_RETIRE = "relay-point-fleet:retire";
    /** Read the team of the relay point. */
    public static final String RELAY_POINT_TEAM_READ = "relay-point-team:read";
    /** Add, change the role of, or remove a member of the team of the relay point. */
    public static final String RELAY_POINT_TEAM_MANAGE = "relay-point-team:manage";
    /** Create a shipment at the counter for the point (client and payer: the owner's account); read the point's shipments. */
    public static final String RELAY_POINT_SHIPMENT_CREATE = "relay-point-shipment:create";
    /** Choose the courier of a counter shipment and pay for him (read the applications, start and confirm the payment). */
    public static final String RELAY_POINT_SHIPMENT_SELECT = "relay-point-shipment:select";

    // ─────────────────────────────────────────────────────────────
    // SYSTEM — Super-admin / platform-wide
    // ─────────────────────────────────────────────────────────────

    public static final String SYSTEM_ADMIN  = "system:admin";
    public static final String TENANT_ADMIN  = "tenant:admin";

    /**
     * Wildcard — grants all permissions. Reserved for TNT_ADMIN system role only.
     */
    public static final String ALL = "*";
}
