package com.leadora.service;

import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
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
    public PageDto<LeadDto> search(UUID org, String q, LeadStatus status, int page, int size) {
        Specification<Lead> spec = (r, query, cb) -> cb.equal(r.get("organizationId"), org);
        if (status != null) {
            spec = spec.and((r, query, cb) -> cb.equal(r.get("status"), status));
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
                Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageDto<>(p.getContent().stream().map(LeadDto::from).toList(), p.getTotalElements(), p.getNumber(), p.getSize());
    }

    @Transactional(readOnly = true)
    public LeadDto get(UUID org, UUID id) { return LeadDto.from(find(org, id)); }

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
    public void delete(UUID org, UUID id) { leads.delete(find(org, id)); }

    /** CSV columns: name (required), company, email, phone, source, value, status, notes. */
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
        l.setEmail(blank(r.email()));
        l.setPhone(blank(r.phone()));
        l.setSource(blank(r.source()));
        l.setValue(r.value());
        l.setNotes(blank(r.notes()));
        if (r.status() != null) l.setStatus(r.status());
    }

    private static String cell(List<String> row, Map<String, Integer> col, String name) {
        Integer i = col.get(name);
        return (i == null || i >= row.size()) ? null : blank(row.get(i));
    }

    private static String blank(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }
}
