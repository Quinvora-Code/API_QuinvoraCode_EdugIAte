package com.quinvoracode.iecmcr.dashboard.service.support;

import com.quinvoracode.iecmcr.dashboard.dto.ChartPoint;
import com.quinvoracode.iecmcr.dashboard.dto.RiskLevel;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.dashboard.repository.projection.AttendanceTotalsView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.LabelValueView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.StudentPerformanceView;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

@Component
public class PerformanceCalculator {

    public static final List<String> GRADE_BANDS = List.of("C", "B", "A", "AD");

    private static final int MIN_SESSIONS = 3;
    private static final int MIN_ASSIGNED = 2;

    public static final Comparator<StudentPerformanceResponse> BY_SEVERITY = Comparator
            .comparing((StudentPerformanceResponse row) -> row.riskLevel().ordinal()).reversed()
            .thenComparing(row -> row.attendanceRate() == null ? 100.0 : row.attendanceRate())
            .thenComparing(row -> row.averageScore() == null ? 20.0 : row.averageScore());

    public StudentPerformanceResponse evaluate(StudentPerformanceView view) {
        long present = asLong(view.getPresent());
        long late = asLong(view.getLate());
        long absent = asLong(view.getAbsent());
        long justified = asLong(view.getJustified());
        long total = asLong(view.getTotal());
        long graded = asLong(view.getGraded());
        long delivered = asLong(view.getDelivered());
        long assigned = asLong(view.getAssigned());

        Double attendanceRate = total == 0 ? null : rate(present + late + justified, total);
        Double averageScore = view.getAverage() == null ? null : round(view.getAverage().doubleValue());
        Double deliveryRate = assigned == 0 ? null : rate(delivered, assigned);

        RiskLevel level = RiskLevel.LOW;
        List<String> reasons = new ArrayList<>();

        if (attendanceRate != null && total >= MIN_SESSIONS) {
            if (attendanceRate < 70) {
                level = RiskLevel.HIGH;
                reasons.add("Asistencia de " + format(attendanceRate) + "%");
            } else if (attendanceRate < 85) {
                level = max(level, RiskLevel.MEDIUM);
                reasons.add("Asistencia de " + format(attendanceRate) + "%");
            }
        }
        if (averageScore != null) {
            if (averageScore < 11) {
                level = RiskLevel.HIGH;
                reasons.add("Promedio de " + format(averageScore));
            } else if (averageScore < 13) {
                level = max(level, RiskLevel.MEDIUM);
                reasons.add("Promedio de " + format(averageScore));
            }
        }
        if (deliveryRate != null && assigned >= MIN_ASSIGNED) {
            if (deliveryRate < 50) {
                level = RiskLevel.HIGH;
                reasons.add("Entrega el " + format(deliveryRate) + "% de trabajos");
            } else if (deliveryRate < 75) {
                level = max(level, RiskLevel.MEDIUM);
                reasons.add("Entrega el " + format(deliveryRate) + "% de trabajos");
            }
        }

        return new StudentPerformanceResponse(
                view.getStudentId(),
                view.getCode(),
                view.getName(),
                view.getSection(),
                present,
                late,
                absent,
                justified,
                total,
                attendanceRate,
                averageScore,
                graded,
                delivered,
                assigned,
                deliveryRate,
                level,
                reasons);
    }

    public List<StudentPerformanceResponse> evaluateAll(List<StudentPerformanceView> views) {
        return views.stream().map(this::evaluate).toList();
    }

    public List<StudentPerformanceResponse> atRisk(List<StudentPerformanceResponse> rows, int limit) {
        return rows.stream()
                .filter(row -> row.riskLevel() != RiskLevel.LOW)
                .sorted(BY_SEVERITY)
                .limit(limit)
                .toList();
    }

    public long countLevel(List<StudentPerformanceResponse> rows, RiskLevel level) {
        return rows.stream().filter(row -> row.riskLevel() == level).count();
    }

    public List<ChartPoint> points(List<LabelValueView> views) {
        return views.stream()
                .filter(view -> view.getValue() != null)
                .map(view -> new ChartPoint(view.getLabel(), round(view.getValue().doubleValue())))
                .toList();
    }

    public List<ChartPoint> gradeBands(List<LabelValueView> views) {
        Map<String, Double> counts = new LinkedHashMap<>();
        GRADE_BANDS.forEach(band -> counts.put(band, 0.0));
        views.forEach(view -> counts.computeIfPresent(view.getLabel(),
                (band, current) -> current + (view.getValue() == null ? 0 : view.getValue().doubleValue())));
        return counts.entrySet().stream().map(entry -> new ChartPoint(entry.getKey(), entry.getValue())).toList();
    }

    public Double rate(AttendanceTotalsView totals) {
        if (totals == null || totals.getTotal() == null || totals.getTotal().longValue() == 0) {
            return null;
        }
        return rate(asLong(totals.getAttended()), asLong(totals.getTotal()));
    }

    public Double average(List<StudentPerformanceResponse> rows, Function<StudentPerformanceResponse, Double> field) {
        List<Double> values = rows.stream().map(field).filter(Objects::nonNull).toList();
        if (values.isEmpty()) {
            return null;
        }
        return round(values.stream().mapToDouble(Double::doubleValue).average().orElse(0));
    }

    public double rate(long part, long total) {
        return total == 0 ? 0 : round(part * 100.0 / total);
    }

    public double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private RiskLevel max(RiskLevel current, RiskLevel candidate) {
        return candidate.ordinal() > current.ordinal() ? candidate : current;
    }

    private long asLong(Number value) {
        return value == null ? 0 : value.longValue();
    }

    private String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
