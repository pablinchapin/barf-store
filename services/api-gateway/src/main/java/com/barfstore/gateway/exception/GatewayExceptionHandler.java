package com.barfstore.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-1)
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Override
  public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
    HttpStatus status = resolveStatus(ex);

    if (status.is5xxServerError()) {
      log.error("Gateway error [{}]: {}", status, ex.getMessage(), ex);
    } else {
      log.warn("Gateway error [{}]: {}", status, ex.getMessage());
    }

    exchange.getResponse().setStatusCode(status);
    exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

    byte[] bytes = toJson(Map.of(
        "status", status.value(),
        "error", status.getReasonPhrase(),
        "message", resolveMessage(ex, status),
        "timestamp", Instant.now().toString()
    ));

    DataBuffer buffer = exchange.getResponse()
        .bufferFactory()
        .wrap(bytes);

    return exchange.getResponse().writeWith(Mono.just(buffer));
  }

  private HttpStatus resolveStatus(Throwable ex) {
    if (ex instanceof ResponseStatusException rse) {
      return HttpStatus.resolve(rse.getStatusCode().value()) != null
          ? HttpStatus.resolve(rse.getStatusCode().value())
          : HttpStatus.INTERNAL_SERVER_ERROR;
    }
    if (ex instanceof NotFoundException) {
      return HttpStatus.SERVICE_UNAVAILABLE;
    }
    return HttpStatus.INTERNAL_SERVER_ERROR;
  }

  private String resolveMessage(Throwable ex, HttpStatus status) {
    if (status == HttpStatus.SERVICE_UNAVAILABLE) {
      return "Service temporarily unavailable — please try again later";
    }
    if (ex instanceof ResponseStatusException rse) {
      return rse.getReason() != null ? rse.getReason() : status.getReasonPhrase();
    }
    return "An unexpected error occurred";
  }

  private byte[] toJson(Map<String, Object> body) {
    try {
      return objectMapper.writeValueAsBytes(body);
    } catch (JsonProcessingException e) {
      return "{}".getBytes();
    }
  }

}
