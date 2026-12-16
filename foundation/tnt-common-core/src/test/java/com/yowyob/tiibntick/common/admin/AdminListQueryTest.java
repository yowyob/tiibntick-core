package com.yowyob.tiibntick.common.admin;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdminListQueryTest {

    private static AdminListQuery base() {
        return AdminListQuery.of("a.id, a.name", "agencies a", List.of("id", "name"), "a.created_at DESC, a.id");
    }

    @Test
    void noFilterNoWhere() {
        AdminListQuery q = base().eq("a.status", "status", null).eq("a.tenant_id", "tenant", "  ").search(null, "a.name");
        assertThat(q.where()).isEmpty();
        assertThat(q.pageSql(20, 0)).isEqualTo(
                "SELECT a.id, a.name FROM agencies a ORDER BY a.created_at DESC, a.id LIMIT 20 OFFSET 0");
        assertThat(q.countSql()).isEqualTo("SELECT COUNT(*) AS n FROM agencies a");
        assertThat(q.params()).isEmpty();
    }

    @Test
    void filtersAreBoundNeverConcatenatedAndStringsAreTrimmed() {
        AdminListQuery q = base().eq("a.status", "status", " ACTIVE ").eq("a.tenant_id", "tenant", "x'; DROP TABLE y;--");
        assertThat(q.where()).isEqualTo(" WHERE a.status = :status AND a.tenant_id = :tenant");
        assertThat(q.params()).containsEntry("status", "ACTIVE").containsEntry("tenant", "x'; DROP TABLE y;--");
        assertThat(q.pageSql(20, 0)).doesNotContain("DROP");
    }

    @Test
    void aRawClauseWithAValueIsOnlyAddedWhenTheValueIsPresent() {
        AdminListQuery none = base().raw("EXISTS (SELECT 1 FROM p WHERE p.user_id = :user)", "user", null);
        assertThat(none.where()).isEmpty();
        AdminListQuery some = base().raw("EXISTS (SELECT 1 FROM p WHERE p.user_id = :user)", "user", "u-1");
        assertThat(some.where()).isEqualTo(" WHERE EXISTS (SELECT 1 FROM p WHERE p.user_id = :user)");
        assertThat(some.params()).containsEntry("user", "u-1");
    }

    @Test
    void searchCoversEveryExpressionAndTheTotalUsesTheSameFilters() {
        AdminListQuery q = base().search("Ndjock", "a.name", "COALESCE(a.city, '')").eq("a.status", "status", "ACTIVE");
        assertThat(q.where()).contains("lower(a.name) LIKE :q ESCAPE '\\'")
                .contains("lower(COALESCE(a.city, '')) LIKE :q ESCAPE '\\'");
        assertThat(q.params()).containsEntry("q", "%ndjock%");
        assertThat(q.countSql()).endsWith(q.where());
    }

    @Test
    void wildcardsAndTheEscapeCharacterAreLookedForAsCharacters() {
        assertThat(AdminListQuery.likePattern("50%")).isEqualTo("%50\\%%");
        assertThat(AdminListQuery.likePattern("a_b")).isEqualTo("%a\\_b%");
        assertThat(AdminListQuery.likePattern("c:\\x")).isEqualTo("%c:\\\\x%");
        assertThat(AdminListQuery.likePattern("   ")).isNull();
        assertThat(AdminListQuery.likePattern(null)).isNull();
    }

    @Test
    void pagingIsClampedAndANegativePageIsTheFirst() {
        assertThat(AdminListQuery.clampSize(10_000)).isEqualTo(100);
        assertThat(AdminListQuery.clampSize(0)).isEqualTo(1);
        assertThat(AdminListQuery.offset(3, 20)).isEqualTo(60L);
        assertThat(AdminListQuery.offset(-5, 20)).isZero();
        assertThat(AdminListQuery.offset(2, 10_000)).isEqualTo(200L);
        assertThat(base().pageSql(10_000, 2)).endsWith("LIMIT 100 OFFSET 200");
    }

    @Test
    void theTotalHeaderCarriesTheTotalBehindTheFilters() {
        var response = new AdminPage(List.of(), 42L).toResponse();
        assertThat(response.getHeaders().getFirst("X-Total-Count")).isEqualTo("42");
    }
}
