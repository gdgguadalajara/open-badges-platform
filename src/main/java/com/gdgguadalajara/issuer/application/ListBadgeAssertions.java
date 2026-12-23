package com.gdgguadalajara.issuer.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.codec.digest.DigestUtils;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.assertion.model.AssertionStatus;
import com.gdgguadalajara.assertion.model.dto.AssertionFilterParams;
import com.gdgguadalajara.assertion.model.dto.BadgeAssertionItem;
import com.gdgguadalajara.assertion.model.dto.BadgeAssertionRecipient;
import com.gdgguadalajara.badgeclass.model.BadgeClass;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.model.PaginatedResponse;
import com.gdgguadalajara.common.model.PaginationMeta;
import com.gdgguadalajara.common.model.dto.PaginationRequestParams;
import com.gdgguadalajara.common.utils.EmailValidator;
import com.gdgguadalajara.mail.model.EmailDelivery;

import io.quarkus.hibernate.orm.panache.Panache;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

@ApplicationScoped
public class ListBadgeAssertions {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("issuedOn", "isPublic", "isRevoked");

    public PaginatedResponse<BadgeAssertionItem> run(UUID issuerUuid, UUID badgeClassUuid,
            AssertionFilterParams filters, PaginationRequestParams params) {
        BadgeClass badge = BadgeClass.<BadgeClass>findById(badgeClassUuid);
        if (badge == null || !badge.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Credencial no encontrada");

        StringBuilder where = new StringBuilder(" WHERE a.badgeClass.id = :badgeId");
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("badgeId", badgeClassUuid);

        if (filters.status != null) {
            switch (filters.status) {
                case CLAIMED -> where.append(" AND a.account IS NOT NULL AND a.isRevoked = false");
                case PENDING -> where.append(" AND a.account IS NULL AND a.isRevoked = false");
                case REVOKED -> where.append(" AND a.isRevoked = true");
            }
        }

        if (filters.from != null) {
            where.append(" AND a.issuedOn >= :fromDate");
            queryParams.put("fromDate", toInstantStart(filters.from));
        }
        if (filters.to != null) {
            where.append(" AND a.issuedOn <= :toDate");
            queryParams.put("toDate", toInstantEnd(filters.to));
        }

        if (filters.search != null && !filters.search.isBlank()) {
            var term = filters.search.trim().toLowerCase();
            if (EmailValidator.isValid(term)) {
                where.append(" AND (LOWER(acc.fullName) LIKE :searchLike OR LOWER(acc.email) LIKE :searchLike OR a.recipientEmail = :searchHash)");
                queryParams.put("searchLike", "%" + term + "%");
                queryParams.put("searchHash", DigestUtils.sha256Hex(term));
            } else {
                where.append(" AND (LOWER(acc.fullName) LIKE :searchLike OR LOWER(acc.email) LIKE :searchLike)");
                queryParams.put("searchLike", "%" + term + "%");
            }
        }

        String orderClause = buildSafeOrderBy(params.sortOrDefault("issuedOn,desc"));

        EntityManager em = Panache.getEntityManager();
        var dataQuery = em.createQuery(
                "SELECT a FROM Assertion a LEFT JOIN FETCH a.account acc" + where + orderClause,
                Assertion.class);
        var countQuery = em.createQuery(
                "SELECT COUNT(a) FROM Assertion a LEFT JOIN a.account acc" + where,
                Long.class);

        for (var entry : queryParams.entrySet()) {
            dataQuery.setParameter(entry.getKey(), entry.getValue());
            countQuery.setParameter(entry.getKey(), entry.getValue());
        }

        long totalRecords = countQuery.getSingleResult();
        int pageIndex = (params.page != null && params.page > 0) ? params.page : 1;
        int pageSize = (params.size != null && params.size > 0) ? params.size : 20;

        dataQuery.setFirstResult((pageIndex - 1) * pageSize);
        dataQuery.setMaxResults(pageSize);
        List<Assertion> assertions = dataQuery.getResultList();

        // Batch-load EmailDelivery in 1 query (no N+1)
        Map<UUID, EmailDelivery> deliveriesByAssertion = new HashMap<>();
        if (!assertions.isEmpty()) {
            List<UUID> assertionIds = assertions.stream().map(a -> a.id).toList();
            var deliveries = EmailDelivery.<EmailDelivery>find("assertion.id IN ?1", assertionIds).list();
            for (var d : deliveries)
                deliveriesByAssertion.put(d.assertion.id, d);
        }

        List<BadgeAssertionItem> items = new ArrayList<>(assertions.size());
        for (Assertion assertion : assertions)
            items.add(toItem(assertion, deliveriesByAssertion.get(assertion.id)));

        int totalPages = (totalRecords == 0) ? 0 : (int) Math.ceil((double) totalRecords / pageSize);
        Integer nextPage = (pageIndex < totalPages) ? pageIndex + 1 : null;
        Integer prevPage = (pageIndex > 1 && totalPages > 0) ? Math.min(pageIndex - 1, totalPages) : null;

        return new PaginatedResponse<>(items, new PaginationMeta(totalRecords, pageIndex, totalPages, nextPage, prevPage));
    }

    private String buildSafeOrderBy(String rawSort) {
        String field = "issuedOn";
        String dir = "DESC";
        if (rawSort != null && !rawSort.isBlank()) {
            String[] parts = rawSort.contains(",") ? rawSort.split(",", 2) : rawSort.trim().split("\\s+", 2);
            String candidate = parts[0].trim();
            if (ALLOWED_SORT_FIELDS.contains(candidate))
                field = candidate;
            if (parts.length == 2) {
                String d = parts[1].trim().toUpperCase();
                if ("ASC".equals(d) || "DESC".equals(d))
                    dir = d;
            }
        }
        return " ORDER BY a." + field + " " + dir;
    }

    private Instant toInstantStart(LocalDate date) {
        return date.atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private Instant toInstantEnd(LocalDate date) {
        return date.atTime(LocalTime.MAX).toInstant(ZoneOffset.UTC);
    }

    private BadgeAssertionItem toItem(Assertion assertion, EmailDelivery delivery) {
        AssertionStatus status;
        if (assertion.isRevoked)
            status = AssertionStatus.REVOKED;
        else if (assertion.account != null)
            status = AssertionStatus.CLAIMED;
        else
            status = AssertionStatus.PENDING;

        BadgeAssertionRecipient recipient;
        if (assertion.account != null)
            recipient = new BadgeAssertionRecipient(assertion.account.fullName, assertion.account.email);
        else
            recipient = new BadgeAssertionRecipient(null, null);

        return new BadgeAssertionItem(
                assertion.id,
                recipient,
                status,
                assertion.issuedOn,
                assertion.evidence,
                assertion.isPublic,
                delivery != null ? delivery.status : null,
                delivery != null ? delivery.attemptCount : 0,
                delivery != null ? delivery.lastError : null,
                delivery != null ? delivery.recipientHint : null);
    }
}
