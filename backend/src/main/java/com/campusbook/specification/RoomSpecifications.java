package com.campusbook.specification;

import com.campusbook.entity.RoomType;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.StringUtils;

public final class RoomSpecifications {

    private static final Set<String> SORTABLE_COLUMNS = Set.of("name", "capacity", "building", "floor");

    private RoomSpecifications() {
    }

    public static Query buildFilterQuery(
            String q,
            RoomType type,
            Integer minCapacity,
            String equipment,
            Boolean active,
            boolean isAdmin
    ) {
        List<Criteria> predicates = new ArrayList<>();

        if (StringUtils.hasText(q)) {
            String literal = Pattern.quote(q.trim());
            predicates.add(new Criteria().orOperator(
                    Criteria.where("name").regex(literal, "i"),
                    Criteria.where("building").regex(literal, "i")
            ));
        }

        if (type != null) {
            predicates.add(Criteria.where("type").is(type));
        }

        if (minCapacity != null) {
            predicates.add(Criteria.where("capacity").gte(minCapacity));
        }

        if (StringUtils.hasText(equipment)) {
            String literal = Pattern.quote(equipment.trim());
            predicates.add(Criteria.where("equipment").regex(literal, "i"));
        }

        if (!isAdmin) {
            predicates.add(Criteria.where("active").is(true));
        } else if (active != null) {
            predicates.add(Criteria.where("active").is(active));
        }

        Query query = new Query();
        if (!predicates.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(predicates));
        }
        return query;
    }

    public static Sort parseSort(String sortParam) {
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Order.asc("name"));
        }

        String[] tokens = sortParam.split(",", -1);
        String field = tokens[0].trim();
        if (!SORTABLE_COLUMNS.contains(field)) {
            throw new BusinessRuleException(
                    ErrorCode.INVALID_SORT_FIELD,
                    "Unsupported sort field: " + field + ". Allowed: name, capacity, building, floor"
            );
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (tokens.length > 1 && StringUtils.hasText(tokens[1])) {
            String dirToken = tokens[1].trim().toLowerCase(Locale.ROOT);
            if ("desc".equals(dirToken)) {
                direction = Sort.Direction.DESC;
            } else if (!"asc".equals(dirToken)) {
                throw new BusinessRuleException(
                        ErrorCode.INVALID_SORT_FIELD,
                        "Unsupported sort direction: " + tokens[1].trim()
                );
            }
        }

        if ("name".equals(field)) {
            return Sort.by(new Sort.Order(direction, "name"));
        }
        return Sort.by(new Sort.Order(direction, field), Sort.Order.asc("name"));
    }
}
