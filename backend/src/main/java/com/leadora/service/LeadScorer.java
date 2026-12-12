package com.leadora.service;

import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import com.leadora.web.Dtos.LeadScoreDto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LeadScorer {
    public LeadScoreDto score(Lead lead) {
        if (lead.getStatus() == LeadStatus.LOST) {
            return new LeadScoreDto(0, "Closed", List.of("Lead is marked lost"),
                    "This is a transparent, local rules-based priority score, not a predictive AI model.");
        }

        int score = switch (lead.getStatus()) {
            case NEW -> 20;
            case CONTACTED -> 35;
            case QUALIFIED -> 55;
            case CONVERTED -> 100;
            case LOST -> 0;
        };
        List<String> factors = new ArrayList<>();
        factors.add("Pipeline stage: +" + score);
        if (lead.getEmail() != null && !lead.getEmail().isBlank()) {
            score += 10;
            factors.add("Email available: +10");
        }
        if (lead.getPhone() != null && !lead.getPhone().isBlank()) {
            score += 10;
            factors.add("Phone available: +10");
        }
        if (lead.getCompany() != null && !lead.getCompany().isBlank()) {
            score += 5;
            factors.add("Company identified: +5");
        }
        BigDecimal value = lead.getValue();
        if (value != null && value.signum() > 0) {
            int valuePoints = value.compareTo(new BigDecimal("500000")) >= 0 ? 15
                    : value.compareTo(new BigDecimal("100000")) >= 0 ? 10 : 5;
            score += valuePoints;
            factors.add("Deal value recorded: +" + valuePoints);
        }
        if (lead.getVerificationStatus() == BusinessVerificationStatus.VERIFIED) {
            score += 10;
            factors.add("Business source verified: +10");
        }

        score = Math.min(score, 100);
        String category = score >= 70 ? "High priority" : score >= 40 ? "Medium priority" : "Low priority";
        return new LeadScoreDto(score, category, List.copyOf(factors),
                "A deterministic local score based on stage, contact completeness, deal value, and source verification. It does not use a model or send lead data externally.");
    }
}
