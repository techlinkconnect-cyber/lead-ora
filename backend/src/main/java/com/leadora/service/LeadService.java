package com.leadora.service;

import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Objects;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LeadService {
    private static final int MAX_IMPORT_ROWS = 2000;
    private final LeadRepository leads;

    public LeadService(LeadRepository leads) { this.leads = leads; }

    @Transactional(readOnly = true)
    public PageDto<LeadDto> search(UUID org, String q, LeadStatus status, BusinessVerificationStatus verificationStatus, int page, int size) {
        Specification<Lead> spec = (r, query, cb) -> cb.equal(r.get("organizationId"), org);
        if (status != null) {
            spec = spec.and((r, query, cb) -> cb.equal(r.get("status"), status));
        }
        if (verificationStatus != null) {
            spec = spec.and((r, query, cb) -> cb.equal(r.get("verificationStatus"), verificationStatus));
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((r, query, cb) -> cb.or(
                    cb.like(cb.lower(r.<String>get("name")), like),
                    cb.like(cb.lower(r.<String>get("company")), like),
                    cb.like(cb.lower(r.<String>get("email")), like),
                    cb.like(cb.lower(r.<String>get("phone")), like)));
        }
        Page<Lead> p = leads.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 500),
                Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        return new PageDto<>(p.getContent().stream().map(LeadDto::from).toList(), p.getTotalElements(), p.getNumber(), p.getSize());
    }

    @Transactional(readOnly = true)
    public LeadDto get(UUID org, UUID id) { return LeadDto.from(find(org, id)); }

    @Transactional(readOnly = true)
    public Lead getForScoring(UUID org, UUID id) { return find(org, id); }

    @Transactional
    public LeadDto create(UUID org, LeadRequest r) {
        Lead l = new Lead();
        l.setOrganizationId(org);
        apply(l, r);
        return LeadDto.from(leads.save(l));
    }

    @Transactional
    public LeadDto update(UUID org, UUID id, LeadRequest r) {
        Lead l = find(org, id);
        apply(l, r);
        return LeadDto.from(leads.save(l));
    }

    @Transactional
    public LeadDto updateStatus(UUID org, UUID id, LeadStatus status) {
        Lead l = find(org, id);
        l.setStatus(status);
        return LeadDto.from(leads.save(l));
    }

    @Transactional
    public LeadDto setVerification(UUID org, UUID id, UUID userId, BusinessVerificationStatus status, String notes) {
        Lead lead = find(org, id);
        if (status == BusinessVerificationStatus.VERIFIED) {
            if (lead.getSourceUrl() == null || lead.getSourceUrl().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Add a source URL before marking this business verified");
            }
            lead.setSourceUrl(validateSourceUrl(lead.getSourceUrl()));
            lead.setVerifiedAt(Instant.now());
            lead.setVerifiedBy(userId);
        } else {
            lead.setVerifiedAt(null);
            lead.setVerifiedBy(null);
        }
        lead.setVerificationStatus(status);
        lead.setVerificationNotes(blank(notes));
        return LeadDto.from(leads.save(lead));
    }

    @Transactional
    public void delete(UUID org, UUID id) { leads.delete(find(org, id)); }

    /** CSV columns: name (required), company, email, phone, source, source_url, value, status, notes. */
    @Transactional
    public ImportResult importCsv(UUID org, MultipartFile file) {
        String text;
        try { text = new String(file.getBytes(), StandardCharsets.UTF_8); }
        catch (IOException e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the uploaded file"); }

        List<List<String>> rows = CsvParser.parse(text);
        if (rows.size() < 2) throw new ApiException(HttpStatus.BAD_REQUEST, "The file needs a header row and at least one lead");
        if (rows.size() - 1 > MAX_IMPORT_ROWS) throw new ApiException(HttpStatus.BAD_REQUEST, "Import up to " + MAX_IMPORT_ROWS + " leads at a time");

        Map<String, Integer> col = new HashMap<>();
        List<String> header = rows.get(0);
        for (int i = 0; i < header.size(); i++) col.put(header.get(i).trim().toLowerCase(), i);
        if (!col.containsKey("name")) throw new ApiException(HttpStatus.BAD_REQUEST, "The file needs a \"name\" column");

        List<String> errors = new ArrayList<>();
        List<Lead> toSave = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.stream().allMatch(String::isBlank)) continue;
            String name = cell(row, col, "name");
            if (name == null) { errors.add("Row " + (i + 1) + ": name is missing"); continue; }
            Lead l = new Lead();
            l.setOrganizationId(org);
            l.setName(name);
            l.setCompany(cell(row, col, "company"));
            l.setEmail(cell(row, col, "email"));
            l.setPhone(cell(row, col, "phone"));
            l.setSource(cell(row, col, "source") != null ? cell(row, col, "source") : "CSV import");
            try {
                l.setSourceUrl(validateSourceUrl(cell(row, col, "source_url")));
            } catch (ApiException e) {
                errors.add("Row " + (i + 1) + ": source_url must be a valid HTTP, HTTPS, or www URL");
                continue;
            }
            l.setNotes(cell(row, col, "notes"));
            String value = cell(row, col, "value");
            if (value != null) {
                try { l.setValue(new BigDecimal(value.replaceAll("[,\\s]", ""))); }
                catch (NumberFormatException e) { errors.add("Row " + (i + 1) + ": value \"" + value + "\" is not a number"); continue; }
            }
            String status = cell(row, col, "status");
            if (status != null) {
                try { l.setStatus(LeadStatus.valueOf(status.toUpperCase())); }
                catch (IllegalArgumentException e) { errors.add("Row " + (i + 1) + ": unknown status \"" + status + "\""); continue; }
            }
            toSave.add(l);
        }
        leads.saveAll(toSave);
        return new ImportResult(toSave.size(), errors.size(), errors.stream().limit(20).toList());
    }

    private Lead find(UUID org, UUID id) {
        return leads.findByIdAndOrganizationId(id, org).orElseThrow(() -> ApiException.notFound("Lead"));
    }

    private void apply(Lead l, LeadRequest r) {
        l.setName(r.name().trim());
        l.setCompany(blank(r.company()));
        String email = blank(r.email());
        String phone = blank(r.phone());
        boolean emailChanged = l.getId() != null && !Objects.equals(l.getEmail(), email);
        boolean phoneChanged = l.getId() != null && !Objects.equals(l.getPhone(), phone);
        if (emailChanged && Boolean.TRUE.equals(r.emailOptIn())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reconfirm email consent after changing the email address");
        }
        if (phoneChanged && Boolean.TRUE.equals(r.whatsappOptIn())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reconfirm WhatsApp consent after changing the phone number");
        }
        l.setEmail(email);
        l.setPhone(phone);
        l.setSource(blank(r.source()));
        String sourceUrl = validateSourceUrl(r.sourceUrl());
        if (l.getId() != null && !Objects.equals(l.getSourceUrl(), sourceUrl)) {
            l.setVerificationStatus(BusinessVerificationStatus.UNVERIFIED);
            l.setVerifiedAt(null);
            l.setVerifiedBy(null);
            l.setVerificationNotes(null);
        }
        l.setSourceUrl(sourceUrl);
        if (emailChanged) {
            l.setEmailOptIn(false);
            l.setEmailOptInAt(null);
        } else if (r.emailOptIn() != null && r.emailOptIn() != l.isEmailOptIn()) {
            l.setEmailOptIn(r.emailOptIn());
            l.setEmailOptInAt(r.emailOptIn() ? Instant.now() : null);
        }
        if (phoneChanged) {
            l.setWhatsappOptIn(false);
            l.setWhatsappOptInAt(null);
        } else if (r.whatsappOptIn() != null && r.whatsappOptIn() != l.isWhatsappOptIn()) {
            l.setWhatsappOptIn(r.whatsappOptIn());
            l.setWhatsappOptInAt(r.whatsappOptIn() ? Instant.now() : null);
        }
        l.setValue(r.value());
        l.setNotes(blank(r.notes()));
        if (r.status() != null) l.setStatus(r.status());
    }

    private static String cell(List<String> row, Map<String, Integer> col, String name) {
        Integer i = col.get(name);
        return (i == null || i >= row.size()) ? null : blank(row.get(i));
    }

    private static String blank(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    private static String validateSourceUrl(String value) {
        String url = blank(value);
        if (url == null) return null;
        if (url.regionMatches(true, 0, "www.", 0, 4)) url = "https://" + url;
        try {
            URI uri = URI.create(url);
            if (("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null) return url;
        } catch (IllegalArgumentException ignored) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The source URL must be a valid HTTP, HTTPS, or www URL");
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "The source URL must be a valid HTTP, HTTPS, or www URL");
    }
}
