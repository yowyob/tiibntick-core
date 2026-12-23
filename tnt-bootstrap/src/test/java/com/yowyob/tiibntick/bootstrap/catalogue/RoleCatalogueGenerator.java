package com.yowyob.tiibntick.bootstrap.catalogue;

import com.yowyob.tiibntick.core.administration.domain.model.TntPermissionCatalog;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformAdminAuthorities;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermission;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Builds the role catalogue of TiiBnTick (decision D-218, chantier « tenant unique »): the {@link TntRole}s (sixteen since the roles chantier of 2026-12-22) with
 * every permission they grant, then for every declared permission the roles that hold it and the routes that require
 * it, then the gaps, then the roles that routes read from the token without being a {@link TntRole} (Kernel roles).
 *
 * <p>Everything comes from the code (enum, constants, {@code @RequirePermission}, {@code @PreAuthorize}); nothing is
 * typed by hand, so the document cannot drift: {@code RoleCatalogueDocumentTest} fails when it differs from the code.
 */
final class RoleCatalogueGenerator {

    private static final Pattern HAS_ROLE = Pattern.compile("hasRole\\('([A-Za-z0-9_]+)'\\)");
    private static final Pattern HAS_ANY_ROLE = Pattern.compile("hasAnyRole\\(([^)]*)\\)");
    private static final Pattern QUOTED = Pattern.compile("'([A-Za-z0-9_]+)'");

    /** One route: {@code METHOD /path}, with where it is implemented. */
    record Route(String http, String where) {
        String label() { return http + " (`" + where + "`)"; }
    }

    /**
     * Permissions of the administration catalogue (role templates offered to tenants, {@code TntPermissionCatalog})
     * that no route, service or code enforces. They are a <b>known and decided-pending</b> set (see
     * {@code docs/architecture/permissions-retirees-et-ajoutees.md}, section 4): the day one is enforced or retired it
     * must leave this set. A permission that is in none of the three categories fails
     * {@code RoleCatalogueDocumentTest}.
     */
    static final Set<String> LEGACY_CATALOGUE_VOCABULARY = Set.of();

    private final Map<String, List<Route>> routesByPermission = new TreeMap<>();
    private final Map<String, List<Route>> routesByTokenRole = new TreeMap<>();
    /** Methods of services (not controllers) that require a permission with {@code @RequirePermission}. */
    private final Map<String, List<Route>> servicesByPermission = new TreeMap<>();

    static String generate() {
        return new RoleCatalogueGenerator().build();
    }

    private String build() {
        scanControllers();
        scanServices();
        scanProgrammaticChecks();
        Map<String, String> declared = declaredPermissions();
        Set<String> adminOnly = adminOnlyPermissions(declared.values());
        StringBuilder md = new StringBuilder();
        md.append("# Catalogue des rôles TiiBnTick\n\n");
        md.append("> **Document généré** depuis le code (`TntRole`, `TntPermission`, `@RequirePermission`, `@PreAuthorize`) ")
                .append("par `RoleCatalogueGenerator`. Ne pas modifier à la main : le test `RoleCatalogueDocumentTest` échoue ")
                .append("quand ce fichier diffère du code. Pour le régénérer : ")
                .append("`mvn -o test -pl tnt-bootstrap -Dtest=RoleCatalogueDocumentTest -Dcatalogue.update=true`.\n")
                .append("> Décision D-218 (chantier « tenant unique », 2026-12-20) : onze rôles TiiBnTick, portés à seize par le chantier « rôles POINT et Market » (2026-12-22), rôles propres au Kernel ")
                .append("listés à part, aucune route d'administration du catalogue.\n\n");

        md.append("## 1. Les rôles TiiBnTick\n\n");
        md.append("| Rôle | Libellé | Portée | Rôle système | Permissions |\n|---|---|---|---|---|\n");
        for (TntRole role : TntRole.values()) {
            md.append("| `").append(role.code()).append("` | ").append(role.label()).append(" | ")
                    .append(role.scopeType()).append(" | ").append(role.isSystemRole() ? "oui" : "non").append(" | ")
                    .append(role.defaultPermissions().size()).append(" |\n");
        }
        md.append("\nLe rôle `TNT_ADMIN` n'est pas attribué par le Kernel : il vient du registre du Core ")
                .append("(`tnt_platform_role_grants`, premiers administrateurs `TNT_FIRST_ADMIN_USER_IDS`), pour tout `tid`. ")
                .append("Ses autorités fines sont : ")
                .append(PlatformAdminAuthorities.AUTHORITIES.stream().sorted()
                        .map(a -> "`" + a + "`").collect(Collectors.joining(", "))).append(".\n\n");
        for (TntRole role : TntRole.values()) {
            md.append("### ").append(role.code()).append(" — ").append(role.label()).append("\n\n");
            md.append("Portée `").append(role.scopeType()).append("`. ")
                    .append(role.defaultPermissions().size()).append(" permissions : ");
            md.append(role.defaultPermissions().stream().sorted().map(p -> "`" + p + "`")
                    .collect(Collectors.joining(", "))).append(".\n\n");
        }

        md.append("## 2. Permissions déclarées, rôles qui les portent, routes qui les exigent\n\n");
        md.append("Une permission « réservée aux administrateurs » n'est portée par aucun rôle autre que `TNT_ADMIN`.\n\n");
        md.append("| Permission | Rôles | Routes (`@RequirePermission`) | Services / contrôles par code |\n|---|---|---|---|\n");
        for (String permission : new TreeSet<>(declared.values())) {
            List<String> holders = new ArrayList<>();
            for (TntRole role : TntRole.values()) {
                if (holds(role, permission)) holders.add(role.code());
            }
            String roles = adminOnly.contains(permission) ? "réservée aux administrateurs"
                    : holders.stream().map(h -> "`" + h + "`").collect(Collectors.joining(", "));
            List<Route> routes = routesByPermission.getOrDefault(permission, List.of());
            md.append("| `").append(permission).append("` | ").append(roles).append(" | ")
                    .append(routes.isEmpty() ? "—" : routes.stream().map(Route::label).sorted()
                            .collect(Collectors.joining("<br>"))).append(" | ");
            List<Route> services = servicesByPermission.getOrDefault(permission, List.of());
            md.append(services.isEmpty() ? "—" : services.stream().map(r -> "`" + r.where() + "`").sorted()
                    .collect(Collectors.joining("<br>"))).append(" |\n");
        }

        md.append("\n## 3. Écarts constatés\n\n");
        List<String> unused = unenforced(declared);
        List<String> toTreat = unused.stream().filter(p -> !LEGACY_CATALOGUE_VOCABULARY.contains(p)
                && !TntPermissionCatalog.TNT_PROTECTED.contains(p)).toList();
        md.append("### 3.1 Permissions déclarées qu'aucune route, aucun service ni aucun contrôle par code n'exige (")
                .append(toTreat.size()).append(")\n\n");
        md.append("À traiter : appliquer ou retirer. Doit rester vide (`RoleCatalogueDocumentTest`).\n\n");
        md.append(toTreat.isEmpty() ? "Aucune.\n\n" : toTreat.stream().map(p -> "`" + p + "`")
                .collect(Collectors.joining(", ")) + ".\n\n");
        List<String> legacy = unused.stream().filter(LEGACY_CATALOGUE_VOCABULARY::contains).toList();
        md.append("### 3.1 bis Vocabulaire hérité du catalogue d'administration, non appliqué (").append(legacy.size())
                .append(")\n\n");
        md.append("Les 15 permissions du catalogue d'administration que rien ne vérifiait ont été retirées (D-220), ")
                .append("ainsi que `relay:read`, `relay:write` et `relay:operate` : voir `permissions-retirees-et-ajoutees.md`. ")
                .append("Cette section doit rester vide.\n\n");
        md.append(legacy.isEmpty() ? "Aucune.\n\n" : legacy.stream().map(p -> "`" + p + "`")
                .collect(Collectors.joining(", ")) + ".\n\n");
        List<String> guard = unused.stream().filter(TntPermissionCatalog.TNT_PROTECTED::contains).toList();
        md.append("### 3.1 ter Permissions volontairement non attribuées (anti-falsification) (").append(guard.size())
                .append(")\n\n");
        md.append("Aucun rôle ni aucune route ne les utilise : elles existent pour que le Core reconnaisse et rejette ")
                .append("un jeton qui les porterait (`isForgeableAdminClaim`).\n\n");
        md.append(guard.isEmpty() ? "Aucune.\n\n" : guard.stream().map(p -> "`" + p + "`")
                .collect(Collectors.joining(", ")) + ".\n\n");
        List<String> undeclared = java.util.stream.Stream.concat(routesByPermission.keySet().stream(),
                        servicesByPermission.keySet().stream()).distinct().sorted()
                .filter(p -> !declared.containsValue(p)).toList();
        md.append("### 3.2 Permissions exigées par une route mais absentes de `TntPermission` (")
                .append(undeclared.size()).append(")\n\n");
        if (undeclared.isEmpty()) {
            md.append("Aucune.\n\n");
        } else {
            for (String p : undeclared) {
                md.append("- `").append(p).append("` : ").append(java.util.stream.Stream.concat(routesByPermission.getOrDefault(p, List.of()).stream(),
                        servicesByPermission.getOrDefault(p, List.of()).stream()).map(Route::label)
                        .sorted().collect(Collectors.joining(", "))).append("\n");
            }
            md.append("\n");
        }

        md.append("## 4. Rôles lus dans le jeton par `@PreAuthorize` (`hasRole`, `hasAnyRole`)\n\n");
        md.append("Dette D-179, soldée le 2026-12-20 : plus aucune route ne juge un **code de rôle** du jeton, toutes exigent ")
                .append("une permission (`@RequirePermission`). Ce tableau doit rester vide ; le test d'architecture ")
                .append("`NoRoleCodeCheckArchitectureTest` l'impose.\n\n");
        Set<String> tntCodes = Arrays.stream(TntRole.values()).map(TntRole::code).collect(Collectors.toSet());
        if (routesByTokenRole.isEmpty()) {
            md.append("Aucun.\n");
        } else {
            md.append("| Code de rôle | Origine | Routes |\n|---|---|---|\n");
        }
        for (Map.Entry<String, List<Route>> e : routesByTokenRole.entrySet()) {
            String origin = tntCodes.contains(e.getKey()) ? "TiiBnTick (`TntRole`)" : "**Kernel** (hors `TntRole`)";
            List<Route> routes = e.getValue().stream().sorted(Comparator.comparing(Route::label)).toList();
            md.append("| `").append(e.getKey()).append("` | ").append(origin).append(" | ")
                    .append(routes.size() > 12 ? routes.size() + " routes" : routes.stream().map(Route::label)
                            .collect(Collectors.joining("<br>"))).append(" |\n");
        }
        md.append("\n");
        return md.toString();
    }

    private static boolean holds(TntRole role, String permission) {
        return role.defaultPermissions().contains(permission) || role.defaultPermissions().contains(TntPermission.ALL);
    }

    private static Set<String> adminOnlyPermissions(java.util.Collection<String> declared) {
        Set<String> result = new TreeSet<>();
        for (String p : declared) {
            boolean held = Arrays.stream(TntRole.values()).filter(r -> r != TntRole.TNT_ADMIN)
                    .anyMatch(r -> r.defaultPermissions().contains(p));
            if (!held) result.add(p);
        }
        return result;
    }

    /** Every {@code public static final String} constant of {@link TntPermission} that looks like {@code a:b}. */
    private static Map<String, String> declaredPermissions() {
        Map<String, String> result = new TreeMap<>();
        for (Field f : TntPermission.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                try {
                    String v = (String) f.get(null);
                    if (v.matches("[a-z][a-z0-9-]*:[a-z][a-z0-9:_-]*")) result.put(f.getName(), v);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return result;
    }

    /** Every non-controller class of the application whose methods (or the class itself) carry {@code @RequirePermission}. */
    private void scanServices() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(
                    org.springframework.beans.factory.annotation.AnnotatedBeanDefinition beanDefinition) {
                return true;
            }
        };
        scanner.addIncludeFilter((reader, factory) -> true);
        for (var bd : scanner.findCandidateComponents("com.yowyob.tiibntick")) {
            Class<?> type;
            try {
                type = Class.forName(bd.getBeanClassName(), false, getClass().getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                continue;
            }
            if (type.isAnnotationPresent(RestController.class) || type.isAnnotationPresent(Controller.class)
                    || type.isAnnotation()) {
                continue;
            }
            RequirePermission onType = type.getAnnotation(RequirePermission.class);
            try {
                for (Method m : type.getDeclaredMethods()) {
                    RequirePermission rp = m.getAnnotation(RequirePermission.class) != null
                            ? m.getAnnotation(RequirePermission.class) : onType;
                    if (rp == null || m.isSynthetic()) continue;
                    servicesByPermission.computeIfAbsent(rp.resource() + ":" + rp.action(), k -> new ArrayList<>())
                            .add(new Route("service", type.getSimpleName() + "#" + m.getName()));
                }
            } catch (LinkageError e) {
                // class whose optional dependencies are absent: ignored
            }
        }
    }

    /**
     * Permissions checked by code ({@code hasPermission("resource", "action")}, or {@code @MarketPermission(resource =
     * "...", action = "...")} on the Market use cases) in the main sources of every module: the realtime streams, the
     * Go-Freelancer administration flags... They are enforced even without {@code @RequirePermission}.
     */
    private void scanProgrammaticChecks() {
        java.nio.file.Path root = java.nio.file.Path.of("..");
        java.util.regex.Pattern call = java.util.regex.Pattern.compile(
                "hasPermission\\(\\s*\"([a-z0-9:-]+)\"\\s*,\\s*\"([a-z0-9:-]+)\"\\s*\\)");
        java.util.regex.Pattern market = java.util.regex.Pattern.compile(
                "@MarketPermission\\(\\s*resource\\s*=\\s*\"([a-z0-9:-]+)\"\\s*,\\s*action\\s*=\\s*\"([a-z0-9:-]+)\"\\s*\\)");
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(root)) {
            files.filter(f -> f.toString().endsWith(".java") && f.toString().contains("/src/main/java/")
                            && !f.toString().contains("/target/") && !f.toString().contains("worktrees"))
                    .sorted()
                    .forEach(f -> {
                        try {
                            String source = java.nio.file.Files.readString(f);
                            java.util.regex.Matcher m = call.matcher(source);
                            while (m.find()) {
                                servicesByPermission.computeIfAbsent(m.group(1) + ":" + m.group(2), k -> new ArrayList<>())
                                        .add(new Route("code", f.getFileName().toString().replace(".java", "")
                                                + " (hasPermission)"));
                            }
                            java.util.regex.Matcher mk = market.matcher(source);
                            while (mk.find()) {
                                servicesByPermission.computeIfAbsent(mk.group(1) + ":" + mk.group(2), k -> new ArrayList<>())
                                        .add(new Route("code", f.getFileName().toString().replace(".java", "")
                                                + " (@MarketPermission)"));
                            }
                        } catch (java.io.IOException e) {
                            throw new java.io.UncheckedIOException(e);
                        }
                    });
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void scanControllers() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
        for (var bd : scanner.findCandidateComponents("com.yowyob.tiibntick")) {
            Class<?> type;
            try {
                type = Class.forName(bd.getBeanClassName());
            } catch (ClassNotFoundException e) {
                continue;
            }
            for (Method m : type.getDeclaredMethods()) {
                RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(m, RequestMapping.class);
                if (mapping == null) continue;
                String http = http(type, mapping, m);
                Route route = new Route(http, type.getSimpleName() + "#" + m.getName());
                RequirePermission rp = m.getAnnotation(RequirePermission.class) != null
                        ? m.getAnnotation(RequirePermission.class) : type.getAnnotation(RequirePermission.class);
                if (rp != null) {
                    routesByPermission.computeIfAbsent(rp.resource() + ":" + rp.action(), k -> new ArrayList<>()).add(route);
                }
                PreAuthorize pre = m.getAnnotation(PreAuthorize.class) != null
                        ? m.getAnnotation(PreAuthorize.class) : type.getAnnotation(PreAuthorize.class);
                if (pre != null) {
                    for (String code : rolesOf(pre.value())) {
                        routesByTokenRole.computeIfAbsent(code, k -> new ArrayList<>()).add(route);
                    }
                }
            }
        }
    }

    private static List<String> rolesOf(String expression) {
        List<String> codes = new ArrayList<>();
        Matcher one = HAS_ROLE.matcher(expression);
        while (one.find()) codes.add(one.group(1));
        Matcher any = HAS_ANY_ROLE.matcher(expression);
        while (any.find()) {
            Matcher q = QUOTED.matcher(any.group(1));
            while (q.find()) codes.add(q.group(1));
        }
        return codes;
    }

    private static String http(Class<?> type, RequestMapping method, Method m) {
        RequestMapping cls = AnnotatedElementUtils.findMergedAnnotation(type, RequestMapping.class);
        String base = cls == null || cls.path().length == 0 ? "" : cls.path()[0];
        String sub = method.path().length == 0 ? "" : method.path()[0];
        String verbs = method.method().length == 0 ? "ANY"
                : Arrays.stream(method.method()).map(Enum::name).sorted().collect(Collectors.joining("|"));
        return verbs + " " + (base + sub).replaceAll("//+", "/");
    }

    /** Gaps that must be empty: permissions to apply or retire, and permissions required but not declared. */
    static List<String> unresolvedGaps() {
        RoleCatalogueGenerator g = new RoleCatalogueGenerator();
        g.scanControllers();
        g.scanServices();
        g.scanProgrammaticChecks();
        Map<String, String> declared = declaredPermissions();
        List<String> gaps = new ArrayList<>();
        g.unenforced(declared).stream()
                .filter(p -> !LEGACY_CATALOGUE_VOCABULARY.contains(p) && !TntPermissionCatalog.TNT_PROTECTED.contains(p))
                .forEach(p -> gaps.add("declared but enforced nowhere: " + p));
        Set<String> required = new TreeSet<>(g.routesByPermission.keySet());
        required.addAll(g.servicesByPermission.keySet());
        required.stream().filter(p -> !declared.containsValue(p)).forEach(p -> gaps.add("required but undeclared: " + p));
        LEGACY_CATALOGUE_VOCABULARY.stream().filter(p -> g.routesByPermission.containsKey(p)
                        || g.servicesByPermission.containsKey(p))
                .forEach(p -> gaps.add("now enforced, remove it from LEGACY_CATALOGUE_VOCABULARY: " + p));
        return gaps;
    }

    private List<String> unenforced(Map<String, String> declared) {
        return new TreeSet<>(declared.values()).stream()
                .filter(p -> !routesByPermission.containsKey(p) && !servicesByPermission.containsKey(p)).toList();
    }

    static Map<String, Integer> summary() {
        Map<String, Integer> m = new LinkedHashMap<>();
        RoleCatalogueGenerator g = new RoleCatalogueGenerator();
        g.scanControllers();
        m.put("permissionsWithRoutes", g.routesByPermission.size());
        m.put("tokenRoles", g.routesByTokenRole.size());
        return m;
    }
}
