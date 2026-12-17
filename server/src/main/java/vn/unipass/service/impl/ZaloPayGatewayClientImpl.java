package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.ZaloPayProperties;
import vn.unipass.service.ZaloPayGatewayClient;
import vn.unipass.service.calculator.ZaloPayOrderLink;
import vn.unipass.service.calculator.ZaloPaySigner;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class ZaloPayGatewayClientImpl implements ZaloPayGatewayClient {

    ZaloPayProperties properties;
    RestTemplate zaloPayRestTemplate;

    // Sends the signed order. return_code 1 and a non-empty order_url is the only accepted answer.
    @Override
    public CreatedOrder createOrder(Map<String, Object> fields) {
        log.info("[ZaloPayGatewayClient.createOrder] Creating order app_trans_id: {}", fields.get("app_trans_id"));
        JsonNode answer = post(properties.createUrl(), fields, "createOrder");
        if (answer == null || answer.path("return_code").asInt() != 1) {
            log.warn("[ZaloPayGatewayClient.createOrder] ZaloPay refused app_trans_id: {}, return_code: {}",
                    fields.get("app_trans_id"), answer == null ? "empty" : answer.path("return_code").asText());
            return CreatedOrder.rejected();
        }
        String orderUrl = ZaloPayOrderLink.pageUrl(properties.createUrl(), properties.appId(),
                answer.path("order_url").asText(""), answer.path("zp_trans_token").asText(""));
        if (orderUrl.isBlank()) {
            log.warn("[ZaloPayGatewayClient.createOrder] No payment page for app_trans_id: {}", fields.get("app_trans_id"));
            return CreatedOrder.rejected();
        }
        String token = answer.path("zp_trans_token").asText("");
        int appId = answer.path("app_id").asInt(0);
        if (appId == 0 && properties.appId() != null && properties.appId().matches("\\d+")) {
            appId = Integer.parseInt(properties.appId());
        }
        return new CreatedOrder(true, orderUrl, token, appId);
    }

    // return_code 1 paid, 2 failed, 3 still open. Amount is VND. Source: overview, query section.
    @Override
    public QueryResult queryOrder(String appTransId) {
        log.info("[ZaloPayGatewayClient.queryOrder] Asking ZaloPay about app_trans_id: {}", appTransId);
        String mac = ZaloPaySigner.queryMac(properties.key1(), properties.appId(), appTransId);
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("app_id", Long.parseLong(properties.appId()));
        body.put("app_trans_id", appTransId);
        body.put("mac", mac);
        JsonNode answer = post(properties.queryUrl(), body, "queryOrder");
        if (answer == null) {
            return QueryResult.unavailable();
        }
        int code = answer.path("return_code").asInt(0);
        long amount = answer.path("amount").asLong(0L);
        log.info("[ZaloPayGatewayClient.queryOrder] app_trans_id: {}, return_code: {}", appTransId, code);
        return new QueryResult(code, amount);
    }

    private JsonNode post(String url, Map<String, Object> body, String action) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            return zaloPayRestTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
        } catch (RestClientException ex) {
            log.warn("[ZaloPayGatewayClient.{}] ZaloPay not reachable: {}", action, ex.getClass().getSimpleName());
            return null;
        }
    }
}
