package com.campusmedical.module.healthmetric.service;

import com.campusmedical.common.exception.ValidationException;
import com.campusmedical.module.healthmetric.dto.HealthMetricDtos;
import com.campusmedical.module.student.service.StudentService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HealthMetricService {

    private static final String COLLECTION = "health_metrics";

    private final MongoTemplate mongoTemplate;
    private final StudentService studentService;
    private final ZoneId appZoneId;

    public HealthMetricService(
        MongoTemplate mongoTemplate,
        StudentService studentService,
        @Value("${app.timezone:Asia/Shanghai}") String timezone
    ) {
        this.mongoTemplate = mongoTemplate;
        this.studentService = studentService;
        this.appZoneId = ZoneId.of(timezone);
    }

    @Transactional(readOnly = true)
    public HealthMetricDtos.ListResponse listMine(
        Long currentUserId,
        LocalDate dateFrom,
        LocalDate dateTo,
        Integer page,
        Integer pageSize
    ) {
        Long studentId = studentService.findByUserId(currentUserId).getId();
        return listForStudent(studentId, dateFrom, dateTo, page, pageSize);
    }

    @Transactional(readOnly = true)
    public HealthMetricDtos.ListResponse listForStudent(
        Long studentId,
        LocalDate dateFrom,
        LocalDate dateTo,
        Integer page,
        Integer pageSize
    ) {
        int normalizedPage = normalizePage(page);
        int normalizedPageSize = normalizePageSize(pageSize);
        Query query = buildQuery(studentId, dateFrom, dateTo);

        long total = mongoTemplate.count(query, COLLECTION);
        query.with(Sort.by(Sort.Order.desc("recorded_at")));
        query.skip((long) (normalizedPage - 1) * normalizedPageSize);
        query.limit(normalizedPageSize);

        List<Document> documents = mongoTemplate.find(query, Document.class, COLLECTION);
        List<HealthMetricDtos.Item> items = new ArrayList<HealthMetricDtos.Item>();
        for (Document document : documents) {
            items.add(toResponse(document));
        }

        HealthMetricDtos.ListResponse response = new HealthMetricDtos.ListResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(normalizedPage);
        response.setPageSize(normalizedPageSize);
        response.setTotalPages(total > 0 ? (int) Math.ceil((double) total / normalizedPageSize) : 0);
        return response;
    }

    @Transactional
    public HealthMetricDtos.Item createMine(Long currentUserId, HealthMetricDtos.CreateRequest request) {
        Long studentId = studentService.findByUserId(currentUserId).getId();
        validateMetric(request);

        double heightInMeter = request.getHeight().doubleValue() / 100D;
        double bmi = request.getWeight().doubleValue() / (heightInMeter * heightInMeter);
        bmi = Math.round(bmi * 10D) / 10D;

        LocalDateTime recordedAt = LocalDateTime.now(ZoneOffset.UTC);
        Document document = new Document();
        document.put("student_id", studentId);
        document.put("height", request.getHeight());
        document.put("weight", request.getWeight());
        document.put("bmi", bmi);
        document.put("recorded_at", toDate(recordedAt));

        mongoTemplate.insert(document, COLLECTION);
        return toResponse(document);
    }

    private void validateMetric(HealthMetricDtos.CreateRequest request) {
        if (request.getHeight() == null || request.getWeight() == null) {
            throw new ValidationException("身高和体重不能为空");
        }
        if (request.getHeight().doubleValue() <= 0D || request.getWeight().doubleValue() <= 0D) {
            throw new ValidationException("身高和体重必须大于 0");
        }
    }

    private Query buildQuery(Long studentId, LocalDate dateFrom, LocalDate dateTo) {
        Query query = new Query();
        query.addCriteria(Criteria.where("student_id").is(studentId));

        if (dateFrom != null || dateTo != null) {
            Criteria recordedAtCriteria = Criteria.where("recorded_at");
            if (dateFrom != null) {
                recordedAtCriteria = recordedAtCriteria.gte(toDate(dateFrom.atStartOfDay(appZoneId).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()));
            }
            if (dateTo != null) {
                LocalDateTime endOfDay = LocalDateTime.of(dateTo, LocalTime.MAX);
                recordedAtCriteria = recordedAtCriteria.lte(toDate(endOfDay.atZone(appZoneId).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()));
            }
            query.addCriteria(recordedAtCriteria);
        }

        return query;
    }

    private HealthMetricDtos.Item toResponse(Document document) {
        HealthMetricDtos.Item item = new HealthMetricDtos.Item();
        Object recordId = document.get("_id");
        item.setId(recordId == null ? "" : String.valueOf(recordId));
        item.setStudentId(toLong(document.get("student_id")));
        item.setHeight(toDouble(document.get("height")));
        item.setWeight(toDouble(document.get("weight")));
        item.setBmi(toDouble(document.get("bmi")));
        item.setRecordedAt(toLocalDateTime(document.get("recorded_at")));
        return item;
    }

    private Date toDate(LocalDateTime value) {
        return Date.from(value.toInstant(ZoneOffset.UTC));
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        if (value instanceof Date) {
            return LocalDateTime.ofInstant(((Date) value).toInstant(), ZoneOffset.UTC);
        }
        return null;
    }

    private Long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String && !((String) value).trim().isEmpty()) {
            return Long.valueOf(((String) value).trim());
        }
        return null;
    }

    private Double toDouble(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String && !((String) value).trim().isEmpty()) {
            return Double.valueOf(((String) value).trim());
        }
        return null;
    }

    private int normalizePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            return 20;
        }
        return pageSize;
    }
}
