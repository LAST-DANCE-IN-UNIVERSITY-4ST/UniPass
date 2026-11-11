package vn.unipass.service.impl;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.log.SystemLogResponse;
import vn.unipass.entity.SystemLog;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.SystemLogMapper;
import vn.unipass.repository.SystemLogRepository;
import vn.unipass.service.SystemLogQueryService;
import vn.unipass.service.calculator.SystemLogFeature;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SystemLogQueryServiceImpl implements SystemLogQueryService {

    static final int MAX_PAGE_SIZE = 100;
    static final int MAX_QUERY_LENGTH = 200;
    static final List<String> LEVELS = List.of("INFO", "WARN", "ERROR");

    SystemLogRepository systemLogRepository;
    SystemLogMapper systemLogMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SystemLogResponse> search(
            String feature,
            List<String> levels,
            OffsetDateTime from,
            OffsetDateTime to,
            String query,
            int page,
            int size) {
        String featureCode = normalizeFeature(feature);
        List<String> levelCodes = normalizeLevels(levels);
        if (from != null && to != null && from.isAfter(to)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Khoảng thời gian không hợp lệ");
        }
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
        String pattern = containsPattern(query);

        Specification<SystemLog> specification = (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (featureCode != null) {
                predicates.add(featureIs(builder, builder.lower(root.get("serviceName")), featureCode));
            }
            if (!levelCodes.isEmpty()) {
                predicates.add(builder.upper(root.get("logLevel")).in(levelCodes));
            }
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            if (pattern != null) {
                predicates.add(builder.like(builder.lower(root.get("message")), pattern, '\\'));
            }
            if (predicates.isEmpty()) {
                return builder.conjunction();
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };

        Page<SystemLog> result = systemLogRepository.findAll(
                specification,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("logId"))));
        List<SystemLogResponse> items = result.getContent().stream().map(systemLogMapper::toResponse).toList();
        return PageResponse.<SystemLogResponse>builder()
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .items(items)
                .build();
    }

    private static String normalizeFeature(String feature) {
        if (feature == null || feature.isBlank()) {
            return null;
        }
        String code = feature.trim().toLowerCase(Locale.ROOT);
        if (!SystemLogFeature.known(code)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Nhóm tính năng không hợp lệ");
        }
        return code;
    }

    private static List<String> normalizeLevels(List<String> levels) {
        if (levels == null || levels.isEmpty()) {
            return List.of();
        }
        List<String> codes = new ArrayList<>();
        for (String level : levels) {
            if (level == null || level.isBlank()) {
                continue;
            }
            String code = level.trim().toUpperCase(Locale.ROOT);
            if (!LEVELS.contains(code)) {
                throw new AppException(ErrorCode.INVALID_KEY, "Mức log không hợp lệ");
            }
            if (!codes.contains(code)) {
                codes.add(code);
            }
        }
        return codes;
    }

    private static String containsPattern(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String trimmed = query.trim().toLowerCase(Locale.ROOT);
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            trimmed = trimmed.substring(0, MAX_QUERY_LENGTH);
        }
        String escaped = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    /** Same first-match order as {@link SystemLogFeature#codeOf}. */
    private static Predicate featureIs(CriteriaBuilder builder, Expression<String> lowerName, String code) {
        if ("system".equals(code)) {
            Predicate any = builder.disjunction();
            for (SystemLogFeature.Rule rule : SystemLogFeature.rules()) {
                any = builder.or(any, anyNeedle(builder, lowerName, rule.needles()));
            }
            return builder.not(any);
        }
        Predicate earlier = null;
        for (SystemLogFeature.Rule rule : SystemLogFeature.rules()) {
            Predicate mine = anyNeedle(builder, lowerName, rule.needles());
            if (rule.code().equals(code)) {
                return earlier == null ? mine : builder.and(mine, builder.not(earlier));
            }
            earlier = earlier == null ? mine : builder.or(earlier, mine);
        }
        return builder.disjunction();
    }

    private static Predicate anyNeedle(CriteriaBuilder builder, Expression<String> lowerName, List<String> needles) {
        Predicate any = builder.disjunction();
        for (String needle : needles) {
            any = builder.or(any, builder.like(lowerName, "%" + needle + "%"));
        }
        return any;
    }
}
