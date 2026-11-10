package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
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
import vn.unipass.config.VnPayProperties;
import vn.unipass.service.VnPayGatewayClient;
import vn.unipass.service.calculator.VnPaySigner;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class VnPayGatewayClientImpl implements VnPayGatewayClient {

    static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    static final DateTimeFormatter VNP_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    VnPayProperties properties;
    RestTemplate vnPayRestTemplate;
    Clock clock;

    // Sends a signed QueryDr for one reference and reads the answer; any network or format problem returns unavailable()
    // so the caller leaves the payment PENDING instead of guessing (UNI-79 Q12, D1). The response signature is not
    // checked: the page that documents it does not state the field order, and the call goes to VNPay over HTTPS.
    @Override
    public QueryResult queryTransaction(String txnRef, OffsetDateTime transactionDate, String clientIp) {
        log.info("[VnPayGatewayClient.queryTransaction] Asking VNPay about txnRef: {}", txnRef);
        String requestId = UUID.randomUUID().toString().replace("-", "");
        String createDate = VNP_DATE.format(OffsetDateTime.now(clock).atZoneSameInstant(VIETNAM));
        String txnDate = VNP_DATE.format(transactionDate.atZoneSameInstant(VIETNAM));
        String orderInfo = "Query " + txnRef;
        String ip = clientIp == null || clientIp.isBlank() ? "127.0.0.1" : clientIp;

        Map<String, String> body = new LinkedHashMap<>();
        body.put("vnp_RequestId", requestId);
        body.put("vnp_Version", "2.1.0");
        body.put("vnp_Command", "querydr");
        body.put("vnp_TmnCode", properties.tmnCode());
        body.put("vnp_TxnRef", txnRef);
        body.put("vnp_OrderInfo", orderInfo);
        body.put("vnp_TransactionDate", txnDate);
        body.put("vnp_CreateDate", createDate);
        body.put("vnp_IpAddr", ip);
        body.put("vnp_SecureHash", VnPaySigner.signPipeFields(properties.hashSecret(), requestId, "2.1.0", "querydr",
                properties.tmnCode(), txnRef, txnDate, createDate, ip, orderInfo));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            JsonNode answer = vnPayRestTemplate.postForObject(properties.apiUrl(), new HttpEntity<>(body, headers),
                    JsonNode.class);
            if (answer == null) {
                log.warn("[VnPayGatewayClient.queryTransaction] Empty answer for txnRef: {}", txnRef);
                return QueryResult.unavailable();
            }
            boolean lookupOk = "00".equals(answer.path("vnp_ResponseCode").asText());
            String status = answer.path("vnp_TransactionStatus").asText("");
            long amount = answer.path("vnp_Amount").asLong(0L);
            log.info("[VnPayGatewayClient.queryTransaction] txnRef: {}, lookupOk: {}, transactionStatus: {}", txnRef,
                    lookupOk, status);
            return new QueryResult(lookupOk, status, amount);
        } catch (RestClientException ex) {
            log.warn("[VnPayGatewayClient.queryTransaction] VNPay not reachable: {}", ex.getClass().getSimpleName());
            return QueryResult.unavailable();
        }
    }
}
