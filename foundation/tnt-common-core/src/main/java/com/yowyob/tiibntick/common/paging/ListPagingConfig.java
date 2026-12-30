package com.yowyob.tiibntick.common.paging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.reactive.ServerWebExchangeContextFilter;

/** Puts the current exchange into the Reactor context, where {@link BoundedListAspect} reads the {@code limit}/{@code offset} of the request. */
@Configuration(proxyBeanMethods = false)
public class ListPagingConfig {

    @Bean
    public ServerWebExchangeContextFilter serverWebExchangeContextFilter() {
        return new ServerWebExchangeContextFilter();
    }
}
