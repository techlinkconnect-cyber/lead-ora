package com.leadora.service;

import java.util.UUID;

public record CompanyRegisteredEvent(UUID organizationId, String companyName, String adminName, String adminEmail) {}
