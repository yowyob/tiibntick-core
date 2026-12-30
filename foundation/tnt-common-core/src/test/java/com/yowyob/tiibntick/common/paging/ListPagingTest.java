package com.yowyob.tiibntick.common.paging;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ListPagingTest {

    @Test
    void defaultWhenNothingOrNonsenseIsSent() {
        assertThat(ListPaging.window((String) null, (String) null)).isEqualTo(new ListPaging.Window(100, 0));
        assertThat(ListPaging.window("abc", "x")).isEqualTo(new ListPaging.Window(100, 0));
        assertThat(ListPaging.window("0", "-5")).isEqualTo(new ListPaging.Window(100, 0));
        assertThat(ListPaging.window("-3", (String) null).limit()).isEqualTo(100);
    }

    @Test
    void limitIsCappedAndOffsetKept() {
        assertThat(ListPaging.window("5000", "30")).isEqualTo(new ListPaging.Window(200, 30));
        assertThat(ListPaging.window("7", "0").limit()).isEqualTo(7);
        assertThat(ListPaging.of(Integer.MAX_VALUE, 2)).isEqualTo(new ListPaging.Window(200, 2));
    }

    @Test
    void probeRowTellsThereIsMoreAndIsNotServed() {
        var w = new ListPaging.Window(3, 1);
        List<Integer> probed = ListPaging.probe(Flux.range(0, 100), w).collectList().block();
        assertThat(probed).containsExactly(1, 2, 3, 4);
        var page = ListPaging.page(probed, w);
        assertThat(page.items()).containsExactly(1, 2, 3);
        assertThat(page.hasMore()).isTrue();
        assertThat(ListPaging.page(List.of(1, 2), w).hasMore()).isFalse();
    }
}
