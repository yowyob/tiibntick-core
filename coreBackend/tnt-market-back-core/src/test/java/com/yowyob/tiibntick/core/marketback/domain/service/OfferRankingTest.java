package com.yowyob.tiibntick.core.marketback.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSort;
import com.yowyob.tiibntick.core.marketback.domain.service.OfferRanking.Ranked;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Offer search order and paging (D-383)")
class OfferRankingTest {

    private static Ranked r(String id, long price, double rating, int reviews) {
        return new Ranked(UUID.fromString("00000000-0000-0000-0000-0000000000" + id), price, rating, reviews);
    }

    private final List<Ranked> offers = List.of(
            r("01", 5000, 4.0, 10), r("02", 3000, 4.5, 3), r("03", 5000, 4.0, 10),
            r("04", 3000, 4.5, 8), r("05", 8000, 5.0, 1), r("06", 5000, 4.8, 2));

    private List<String> ids(OfferSort sort, List<Ranked> input) {
        List<Ranked> copy = new ArrayList<>(input);
        copy.sort(OfferRanking.comparator(sort));
        return copy.stream().map(x -> x.offerId().toString().substring(34)).toList();
    }

    @Test
    @DisplayName("price ascending: cheapest first, better rated first on equal price, then by id")
    void priceAscending() {
        assertThat(ids(OfferSort.PRICE_ASC, offers)).containsExactly("02", "04", "06", "01", "03", "05");
    }

    @Test
    @DisplayName("price descending")
    void priceDescending() {
        assertThat(ids(OfferSort.PRICE_DESC, offers)).containsExactly("05", "06", "01", "03", "02", "04");
    }

    @Test
    @DisplayName("rating descending: more reviews first on equal rating, then cheapest, then id")
    void ratingDescending() {
        assertThat(ids(OfferSort.RATING_DESC, offers)).containsExactly("05", "06", "04", "02", "01", "03");
    }

    @Test
    @DisplayName("the order does not depend on the order the offers came in (stable)")
    void independentOfInputOrder() {
        for (OfferSort sort : OfferSort.values()) {
            List<String> expected = ids(sort, offers);
            for (int seed = 0; seed < 20; seed++) {
                List<Ranked> shuffled = new ArrayList<>(offers);
                Collections.shuffle(shuffled, new Random(seed));
                assertThat(ids(sort, shuffled)).isEqualTo(expected);
            }
        }
    }

    @Test
    @DisplayName("pages cover every element once, in order, and are empty past the end")
    void paging() {
        List<Integer> all = List.of(1, 2, 3, 4, 5, 6, 7);
        assertThat(OfferRanking.page(all, 0, 3)).containsExactly(1, 2, 3);
        assertThat(OfferRanking.page(all, 1, 3)).containsExactly(4, 5, 6);
        assertThat(OfferRanking.page(all, 2, 3)).containsExactly(7);
        assertThat(OfferRanking.page(all, 3, 3)).isEmpty();
        List<Integer> glued = new ArrayList<>();
        for (int p = 0; p < 4; p++) {
            glued.addAll(OfferRanking.page(all, p, 3));
        }
        assertThat(glued).isEqualTo(all);
    }
}
