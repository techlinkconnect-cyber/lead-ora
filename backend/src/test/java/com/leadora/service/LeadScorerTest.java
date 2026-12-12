package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LeadScorerTest {
    private final LeadScorer scorer = new LeadScorer();

    @Test
    void scoresFromPipelineAndAvailableBusinessSignals() {
        Lead lead = new Lead();
        lead.setStatus(LeadStatus.CONTACTED);
        lead.setEmail("owner@example.com");
        lead.setPhone("+15555550123");
        lead.setCompany("Example Co");
        lead.setValue(new BigDecimal("100000"));
        lead.setVerificationStatus(BusinessVerificationStatus.VERIFIED);

        var result = scorer.score(lead);

        assertEquals(80, result.score());
        assertEquals("High priority", result.category());
        assertTrue(result.factors().contains("Business source verified: +10"));
    }

    @Test
    void lostLeadAlwaysGetsZeroPriority() {
        Lead lead = new Lead();
        lead.setStatus(LeadStatus.LOST);
        lead.setEmail("owner@example.com");
        lead.setVerificationStatus(BusinessVerificationStatus.VERIFIED);

        assertEquals(0, scorer.score(lead).score());
    }
}
