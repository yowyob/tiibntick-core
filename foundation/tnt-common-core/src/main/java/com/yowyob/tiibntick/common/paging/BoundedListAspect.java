package com.yowyob.tiibntick.common.paging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.filter.reactive.ServerWebExchangeContextFilter;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;

/**
 * Safety net of SEC-014: every {@code GET} controller method that returns a {@code Flux} (or a {@code Mono} of a list)
 * serves a window of {@link ListPaging#MAX_LIMIT} rows at most, whatever the service behind it reads. The caller moves
 * the window with {@code ?limit=&offset=}; the answer says which window it is and whether rows remain
 * ({@code X-Page-Limit}, {@code X-Page-Offset}, {@code X-Has-More}). The body stays a plain JSON array.
 *
 * <p>Left alone: routes with their own {@code limit}/{@code size}/{@code page}/{@code offset} parameter, routes marked
 * {@link Unbounded}, streams (server-sent events, NDJSON, binary) and the Agency controllers (their governance is
 * not touched by this net).
 */
@Aspect
@Component
@Order(Integer.MAX_VALUE)
public class BoundedListAspect {

    private static final Set<String> OWN_PAGING_PARAMS = Set.of("limit", "size", "page", "offset", "pagesize", "top");
    private static final Set<String> STREAM_TYPES = Set.of(
            "org.springframework.http.codec.ServerSentEvent", "org.springframework.core.io.buffer.DataBuffer",
            "java.nio.ByteBuffer", "byte[]");

    @Around("@annotation(org.springframework.web.bind.annotation.GetMapping)"
            + " && (within(@org.springframework.web.bind.annotation.RestController *)"
            + "     || within(@org.springframework.stereotype.Controller *))"
            + " && !within(com.yowyob.tiibntick.core.agency..*)")
    public Object bound(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        Object result = joinPoint.proceed();
        if (!isBounded(method)) {
            return result;
        }
        if (result instanceof Flux<?> flux) {
            return boundFlux(flux);
        }
        if (result instanceof Mono<?> mono && returnsListOfMono(method)) {
            return boundMonoList(mono);
        }
        return result;
    }

    private static <T> Flux<T> boundFlux(Flux<T> source) {
        return Flux.deferContextual(ctx -> {
            ServerWebExchange exchange = ServerWebExchangeContextFilter.getExchange(ctx).orElse(null);
            ListPaging.Window window = windowOf(exchange);
            return ListPaging.probe(source, window).collectList().flatMapMany(probed -> {
                ListPaging.Page<T> page = ListPaging.page(probed, window);
                describe(exchange, page.window(), page.hasMore());
                return Flux.fromIterable(page.items());
            });
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> Mono<T> boundMonoList(Mono<T> source) {
        return Mono.deferContextual(ctx -> {
            ServerWebExchange exchange = ServerWebExchangeContextFilter.getExchange(ctx).orElse(null);
            ListPaging.Window window = windowOf(exchange);
            return source.map(value -> {
                if (!(value instanceof List<?> list)) {
                    return value;
                }
                long from = Math.min(window.offset(), list.size());
                List<?> probed = list.subList((int) from, (int) Math.min(list.size(), from + window.probeLimit()));
                ListPaging.Page<?> page = ListPaging.page((List<Object>) probed, window);
                describe(exchange, page.window(), page.hasMore());
                return (T) List.copyOf(page.items());
            });
        });
    }

    private static ListPaging.Window windowOf(ServerWebExchange exchange) {
        if (exchange == null) {
            return ListPaging.Window.defaults();
        }
        var query = exchange.getRequest().getQueryParams();
        return ListPaging.window(query.getFirst(ListPaging.LIMIT_PARAM), query.getFirst(ListPaging.OFFSET_PARAM));
    }

    private static void describe(ServerWebExchange exchange, ListPaging.Window window, boolean more) {
        if (exchange == null || exchange.getResponse().isCommitted()) {
            return;
        }
        var headers = exchange.getResponse().getHeaders();
        headers.set(ListPaging.HEADER_LIMIT, Integer.toString(window.limit()));
        headers.set(ListPaging.HEADER_OFFSET, Long.toString(window.offset()));
        headers.set(ListPaging.HEADER_HAS_MORE, Boolean.toString(more));
    }

    /** Whether the method is a plain list route the net applies to. */
    static boolean isBounded(Method method) {
        if (AnnotatedElementUtils.hasAnnotation(method, Unbounded.class)
                || AnnotatedElementUtils.hasAnnotation(method.getDeclaringClass(), Unbounded.class)) {
            return false;
        }
        boolean fluxOrList = Flux.class.isAssignableFrom(method.getReturnType())
                || (Mono.class.isAssignableFrom(method.getReturnType()) && returnsListOfMono(method));
        if (!fluxOrList) {
            return false;
        }
        GetMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, GetMapping.class);
        if (mapping != null) {
            for (String produced : mapping.produces()) {
                String p = produced.toLowerCase();
                if (p.contains("event-stream") || p.contains("ndjson") || p.contains("stream+json")
                        || p.contains("octet-stream")) {
                    return false;
                }
            }
        }
        if (STREAM_TYPES.contains(elementTypeName(method.getGenericReturnType()))) {
            return false;
        }
        for (var parameter : method.getParameters()) {
            RequestParam rp = parameter.getAnnotation(RequestParam.class);
            String name = rp != null && !rp.name().isEmpty() ? rp.name()
                    : rp != null && !rp.value().isEmpty() ? rp.value() : parameter.getName();
            if (OWN_PAGING_PARAMS.contains(name.toLowerCase())) {
                return false;
            }
        }
        return true;
    }

    private static boolean returnsListOfMono(Method method) {
        String element = elementTypeName(method.getGenericReturnType());
        return element.equals("java.util.List");
    }

    private static String elementTypeName(Type type) {
        if (type instanceof ParameterizedType p && p.getActualTypeArguments().length > 0) {
            Type arg = p.getActualTypeArguments()[0];
            if (arg instanceof ParameterizedType inner) {
                return inner.getRawType().getTypeName();
            }
            return arg.getTypeName();
        }
        return "";
    }
}
