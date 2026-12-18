package ClaimFlow.claimflow_backend.service;

import ClaimFlow.claimflow_backend.domain.Plan;
import ClaimFlow.claimflow_backend.domain.PlanImportBatch;
import ClaimFlow.claimflow_backend.domain.PlanImportRowReport;
import ClaimFlow.claimflow_backend.domain.TvBrandWarrantyRule;
import ClaimFlow.claimflow_backend.repository.OrganisationRepository;
import ClaimFlow.claimflow_backend.repository.PlanImportBatchRepository;
import ClaimFlow.claimflow_backend.repository.PlanImportRowReportRepository;
import ClaimFlow.claimflow_backend.repository.PlanRepository;
import ClaimFlow.claimflow_backend.repository.TvBrandWarrantyRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Loads SAS_PLANS_19NOV.csv idempotently with deterministic date, currency, category,
 * plan type, and extended-warranty true-start normalization (BRD R7, R27-R29, Section 8).
 * Never logs customer PII (Annexure A.4).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanCsvLoaderService {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yy"),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("dd-MMM-yyyy").toFormatter(Locale.ENGLISH)
    );

    private final OrganisationRepository organisationRepository;
    private final PlanRepository planRepository;
    private final PlanImportBatchRepository batchRepository;
    private final PlanImportRowReportRepository rowReportRepository;
    private final TvBrandWarrantyRuleRepository tvBrandWarrantyRuleRepository;

    @Transactional
    public PlanImportBatch importCsv(UUID companyId, String fileName, byte[] csvBytes, Long initiatedByUserId) {
        organisationRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new IllegalArgumentException("Organisation not found for company_id"));

        String sha256 = sha256Hex(csvBytes);
        Optional<PlanImportBatch> existing = batchRepository.findFirstByFileSha256AndCompanyIdOrderByIdDesc(sha256, companyId);
        if (existing.isPresent() && ("COMPLETED".equals(existing.get().getStatus())
                || "COMPLETED_ALREADY_LOADED".equals(existing.get().getStatus()))) {
            log.info("Skipping duplicate plan CSV import for companyId={} sha256={}", companyId, sha256);
            return existing.get();
        }

        PlanImportBatch batch = new PlanImportBatch();
        batch.setCompanyId(companyId);
        batch.setFileName(fileName);
        batch.setFileSha256(sha256);
        batch.setStatus("PROCESSING");
        batch.setInitiatedByUserId(initiatedByUserId);
        batch = batchRepository.save(batch);

        Map<String, Integer> tvBrandMonths = loadTvBrandWarrantyMap(companyId);
        int total = 0;
        int loadedAsIs = 0;
        int loadedWithCorrection = 0;
        int skipped = 0;

        List<PlanImportRowReport> reports = new ArrayList<>();

        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreSurroundingSpaces(true)
                .setTrim(true)
                .build()
                .parse(new InputStreamReader(new ByteArrayInputStream(csvBytes), StandardCharsets.UTF_8))) {

            for (CSVRecord record : parser) {
                total++;
                int rowNum = (int) record.getRecordNumber();
                String planNo = trimToNull(getField(record, "PLAN_NO"));

                if (planNo == null) {
                    skipped++;
                    reports.add(buildReport(companyId, batch, rowNum, null, "SKIPPED", "Missing PLAN_NO"));
                    continue;
                }

                Optional<Plan> existingPlan = planRepository.findByPlanNoAndCompanyId(planNo, companyId);
                if (existingPlan.isPresent()) {
                    skipped++;
                    reports.add(buildReport(companyId, batch, rowNum, planNo, "SKIPPED",
                            "Duplicate PLAN_NO (cancelled/reissued or already loaded); kept first authoritative record"));
                    continue;
                }

                String customerName = trimToNull(getField(record, "CUSTOMER"));
                String mobile = normalizeMobile(getField(record, "MOBILE"));
                if (customerName == null || mobile == null) {
                    skipped++;
                    reports.add(buildReport(companyId, batch, rowNum, planNo, "SKIPPED",
                            "Missing customer or mobile number"));
                    continue;
                }

                List<String> corrections = new ArrayList<>();
                String rawCategory = trimToNull(getField(record, "CATEGORY"));
                String category = normalizeCategory(rawCategory, corrections);
                String rawPlanType = trimToNull(getField(record, "PLAN_TYPE"));
                String planType = normalizePlanType(rawPlanType, corrections);
                String brandModel = trimToNull(getField(record, "BRAND_MODEL"));
                String serialNo = trimToNull(getField(record, "SERIAL_NO"));
                if (serialNo == null) {
                    corrections.add("SERIAL_NO blank in source export; manual verification required on claim");
                }

                String pincode = trimToNull(getField(record, "PINCODE"));
                if (pincode == null || !pincode.matches("\\d{6}")) {
                    corrections.add("PINCODE missing or invalid format");
                }

                LocalDate invoiceDate = parseDate(getField(record, "INVOICE_DT"));
                if (invoiceDate == null) {
                    skipped++;
                    reports.add(buildReport(companyId, batch, rowNum, planNo, "SKIPPED",
                            "Unparseable or missing INVOICE_DT"));
                    continue;
                }

                long invoiceValuePaise = parseRupeesToPaise(getField(record, "INVOICE_VAL"), corrections);
                int mfgMonths = resolveMfgWarrantyMonths(category, brandModel, tvBrandMonths);

                LocalDate rawPlanStart = parseDate(getField(record, "PLAN_START"));
                LocalDate rawPlanEnd = parseDate(getField(record, "PLAN_END"));
                LocalDate[] truePeriod = resolveTrueCoveragePeriod(
                        planType, invoiceDate, mfgMonths, rawPlanStart, rawPlanEnd, corrections);

                Plan plan = new Plan();
                plan.setCompanyId(companyId);
                plan.setPlanNo(planNo);
                plan.setCustomerName(customerName);
                plan.setMobile(mobile);
                plan.setPincode(pincode);
                plan.setCategory(category);
                plan.setRawCategory(rawCategory);
                plan.setBrandModel(brandModel);
                plan.setSerialNo(serialNo);
                plan.setInvoiceDate(invoiceDate);
                plan.setInvoiceValuePaise(invoiceValuePaise);
                plan.setPlanType(planType);
                plan.setRawPlanType(rawPlanType);
                plan.setManufacturerWarrantyMonths(mfgMonths);
                plan.setRawPlanStart(rawPlanStart);
                plan.setRawPlanEnd(rawPlanEnd);
                plan.setCoverageStartDate(truePeriod[0]);
                plan.setCoverageEndDate(truePeriod[1]);
                plan.setRetailerName(trimToNull(getField(record, "RETAILER")));
                plan.setStatus("ACTIVE");
                plan.setImportBatch(batch);
                planRepository.save(plan);

                if (corrections.isEmpty()) {
                    loadedAsIs++;
                    reports.add(buildReport(companyId, batch, rowNum, planNo, "LOADED", "Loaded as is"));
                } else {
                    loadedWithCorrection++;
                    reports.add(buildReport(companyId, batch, rowNum, planNo, "LOADED_WITH_CORRECTION",
                            String.join("; ", corrections)));
                }
            }
        } catch (IOException ex) {
            batch.setStatus("FAILED");
            batch.setCompletedAt(OffsetDateTime.now());
            batchRepository.save(batch);
            throw new IllegalStateException("Failed to read plan CSV input", ex);
        }

        rowReportRepository.saveAll(reports);
        batch.setTotalRows(total);
        batch.setLoadedAsIsCount(loadedAsIs);
        batch.setLoadedWithCorrectionCount(loadedWithCorrection);
        batch.setSkippedCount(skipped);
        batch.setStatus("COMPLETED");
        batch.setCompletedAt(OffsetDateTime.now());
        log.info("Completed plan CSV import companyId={} batchId={} total={} asIs={} corrected={} skipped={}",
                companyId, batch.getId(), total, loadedAsIs, loadedWithCorrection, skipped);
        return batchRepository.save(batch);
    }

    private Map<String, Integer> loadTvBrandWarrantyMap(UUID companyId) {
        Map<String, Integer> map = new HashMap<>();
        for (TvBrandWarrantyRule rule : tvBrandWarrantyRuleRepository.findByCompanyIdAndIsActiveTrue(companyId)) {
            map.put(rule.getBrandName().trim().toUpperCase(Locale.ROOT), rule.getManufacturerWarrantyMonths());
        }
        return map;
    }

    private int resolveMfgWarrantyMonths(String category, String brandModel, Map<String, Integer> tvBrandMonths) {
        if ("TELEVISION".equals(category) && brandModel != null) {
            String upper = brandModel.toUpperCase(Locale.ROOT);
            for (Map.Entry<String, Integer> entry : tvBrandMonths.entrySet()) {
                if (upper.contains(entry.getKey())) {
                    return entry.getValue();
                }
            }
        }
        return 12;
    }

    private LocalDate[] resolveTrueCoveragePeriod(
            String planType,
            LocalDate invoiceDate,
            int mfgMonths,
            LocalDate rawPlanStart,
            LocalDate rawPlanEnd,
            List<String> corrections) {

        int durationYears = switch (planType) {
            case "EW2", "COMBO" -> 2;
            case "EW3" -> 3;
            default -> 1;
        };

        LocalDate trueStart;
        LocalDate trueEnd;
        if ("EW".equals(planType) || "EW2".equals(planType) || "EW3".equals(planType)) {
            trueStart = invoiceDate.plusMonths(mfgMonths);
            trueEnd = trueStart.plusYears(durationYears).minusDays(1);
            if (rawPlanStart == null || !rawPlanStart.equals(trueStart)) {
                corrections.add("Adjusted extended warranty start from " + rawPlanStart
                        + " to post-manufacturer-warranty date " + trueStart);
            }
        } else {
            // ADLD and COMBO start at invoice date (ADLD covers accidental/liquid from day 1)
            trueStart = invoiceDate;
            trueEnd = trueStart.plusYears(durationYears).minusDays(1);
            if (rawPlanStart == null || !rawPlanStart.equals(trueStart)) {
                corrections.add("Normalized coverage start date to invoice date " + trueStart);
            }
        }

        if (rawPlanEnd != null && !rawPlanEnd.equals(trueEnd)) {
            corrections.add("Adjusted coverage end date from " + rawPlanEnd + " to " + trueEnd);
        }
        return new LocalDate[]{trueStart, trueEnd};
    }

    static String normalizeCategory(String raw, List<String> corrections) {
        if (raw == null) {
            corrections.add("CATEGORY missing; defaulted to OTHER");
            return "OTHER";
        }
        String key = raw.trim().toUpperCase(Locale.ROOT);
        String normalized = switch (key) {
            case "REF", "FRIDGE", "REFRIGERATOR" -> "REFRIGERATOR";
            case "WM", "W/M", "WASHING MACHINE" -> "WASHING_MACHINE";
            case "AC", "SPLIT AC", "AIR CONDITIONER" -> "AIR_CONDITIONER";
            case "TV", "LED TV", "TELEVISION" -> "TELEVISION";
            case "MOBILE", "MOBILE PHONE", "PHONE" -> "MOBILE";
            default -> key.replace(' ', '_');
        };
        if (!normalized.equals(raw)) {
            corrections.add("Normalized category '" + raw + "' -> '" + normalized + "'");
        }
        return normalized;
    }

    static String normalizePlanType(String raw, List<String> corrections) {
        if (raw == null) {
            corrections.add("PLAN_TYPE missing; defaulted to EW");
            return "EW";
        }
        String key = raw.trim().toUpperCase(Locale.ROOT);
        String normalized = switch (key) {
            case "EW", "EXTENDED WARRANTY 1 YR" -> "EW";
            case "EW2", "EXTENDED WARRANTY 2 YR" -> "EW2";
            case "EW3", "EXTENDED WARRANTY 3 YR" -> "EW3";
            case "ADLD" -> "ADLD";
            case "COMBO", "EW+ADLD" -> "COMBO";
            default -> key;
        };
        if (!normalized.equals(raw)) {
            corrections.add("Normalized plan type '" + raw + "' -> '" + normalized + "'");
        }
        return normalized;
    }

    static long parseRupeesToPaise(String rawValue, List<String> corrections) {
        String cleaned = trimToNull(rawValue);
        if (cleaned == null) {
            corrections.add("INVOICE_VAL blank; stored as 0 paise");
            return 0L;
        }
        String numeric = cleaned
                .replace("Rs.", "")
                .replace("RS.", "")
                .replace("INR", "")
                .replace(",", "")
                .trim();
        try {
            BigDecimal rupees = new BigDecimal(numeric);
            if (rupees.compareTo(BigDecimal.ZERO) <= 0) {
                corrections.add("INVOICE_VAL zero/non-positive; stored as 0 paise");
                return 0L;
            }
            return rupees.multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            corrections.add("INVOICE_VAL unparseable; stored as 0 paise");
            return 0L;
        }
    }

    static LocalDate parseDate(String raw) {
        String cleaned = trimToNull(raw);
        if (cleaned == null) {
            return null;
        }
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(cleaned, formatter);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        return null;
    }

    private static String normalizeMobile(String raw) {
        String cleaned = trimToNull(raw);
        if (cleaned == null) {
            return null;
        }
        String digits = cleaned.replaceAll("\\D", "");
        if (digits.length() > 10 && digits.startsWith("91")) {
            digits = digits.substring(digits.length() - 10);
        }
        return digits.length() == 10 ? digits : null;
    }

    private static String getField(CSVRecord record, String header) {
        return record.isMapped(header) ? record.get(header) : null;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static PlanImportRowReport buildReport(
            UUID companyId, PlanImportBatch batch, int rowNum, String planNo, String outcome, String reason) {
        PlanImportRowReport report = new PlanImportRowReport();
        report.setCompanyId(companyId);
        report.setBatch(batch);
        report.setRowNumber(rowNum);
        report.setPlanNo(planNo);
        report.setOutcome(outcome);
        report.setReasonOrCorrection(reason);
        return report;
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
