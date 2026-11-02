package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.enums.IdempotencyStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.IdempotencyKeyJdbcRepository;
import vn.unipass.repository.IdempotencyKeyJdbcRepository.StoredKey;
import vn.unipass.service.IdempotencyService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.IdempotencyKeys;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class IdempotencyServiceImpl implements IdempotencyService {

    IdempotencyKeyJdbcRepository repository;
    SystemLogService systemLogService;
    ObjectMapper objectMapper;
    Clock clock;

    // Runs one command once per key in the caller's transaction. Source: srs-11 UP-PLT-01; UP-SALE-05; 11-system-audit.md §4.3; UNI-29 Q1 to Q10.
    @Override
    @Transactional
    public <T> IdempotentResult<T> execute(IdempotencyRequest request, Class<T> responseType, Supplier<T> action) {
        log.info("[IdempotencyService.execute] Scope {}, user {}", request.scope(), request.userAccountId());
        String key = IdempotencyKeys.storedKey(request.scope(), request.userAccountId(), request.clientKey());
        String hash = IdempotencyKeys.requestHash(request.fingerprint());
        OffsetDateTime now = OffsetDateTime.now(clock);

        if (!repository.tryLock(key)) {
            throw conflict(request, hash, "the first call with this key is still running");
        }
        Optional<StoredKey> found = repository.find(key).filter(row -> !IdempotencyKeys.isExpired(row.expiresAt(), now));
        if (found.isPresent()) {
            StoredKey row = found.get();
            if (!row.requestHash().equals(hash)) {
                throw conflict(request, hash, "the key was used with a different command");
            }
            if (row.status() == IdempotencyStatus.COMPLETED) {
                return replay(row, request, responseType);
            }
            if (row.status() == IdempotencyStatus.IN_PROGRESS) {
                throw conflict(request, hash, "the key is marked IN_PROGRESS");
            }
            // FAILED is never written here (a failure rolls the key back, UNI-29 D2); if one is found the command runs again.
        }

        repository.replaceWithInProgress(key, request.userAccountId(), hash, now, IdempotencyKeys.expiresAt(now));
        T body = action.get();
        if (body == null) {
            throw new IllegalStateException("An idempotent command must return an answer to store");
        }
        repository.complete(key, request.responseCode(), toJson(body));
        log.info("[IdempotencyService.execute] Scope {} ran once, answer stored with code {}", request.scope(), request.responseCode());
        return new IdempotentResult<>(body, request.responseCode(), false);
    }

    // Returns the stored first answer of a finished command without running it again (srs-06 UP-SALE-05).
    private <T> IdempotentResult<T> replay(StoredKey row, IdempotencyRequest request, Class<T> responseType) {
        if (row.responseBody() == null || row.responseCode() == null) {
            throw new IllegalStateException("A COMPLETED idempotency key has no stored answer");
        }
        try {
            T body = objectMapper.readValue(row.responseBody(), responseType);
            log.info("[IdempotencyService.execute] Scope {} repeated, stored answer returned", request.scope());
            systemLogService.log("IdempotencyService", "execute", "INFO",
                    "Repeat of a " + request.scope() + " command answered from the stored result, user " + request.userAccountId());
            return new IdempotentResult<>(body, row.responseCode(), true);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The stored answer cannot be read as " + responseType.getSimpleName(), e);
        }
    }

    // Writes the refusal to the log and builds the 409. The client key is not logged, only the scope, user and hash.
    private AppException conflict(IdempotencyRequest request, String hash, String why) {
        log.warn("[IdempotencyService.execute] Refused {} for user {}: {}", request.scope(), request.userAccountId(), why);
        systemLogService.log("IdempotencyService", "execute", "WARN",
                "Idempotency conflict for " + request.scope() + ", user " + request.userAccountId() + ", request " + hash + ": " + why);
        return new AppException(ErrorCode.IDEMPOTENCY_CONFLICT);
    }

    // Turns the first answer into the JSON stored in the jsonb column.
    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The answer cannot be written as JSON", e);
        }
    }
}
