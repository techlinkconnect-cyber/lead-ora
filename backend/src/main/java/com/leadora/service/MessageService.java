package com.leadora.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leadora.domain.Lead;
import com.leadora.domain.Organization;
import com.leadora.domain.OutboundMessage;
import com.leadora.repo.LeadRepository;
import com.leadora.repo.OrganizationRepository;
import com.leadora.repo.OutboundMessageRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.MessageDto;
import com.leadora.web.Dtos.MessageRequest;
import com.leadora.web.Dtos.MessagingConfigDto;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class MessageService {
    private static final String EMAIL = "EMAIL";
    private static final String WHATSAPP = "WHATSAPP";

    private final LeadRepository leads;
    private final OrganizationRepository organizations;
    private final OutboundMessageRepository messages;
    private final Environment environment;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final EmailDeliveryService emailDelivery;

    public MessageService(LeadRepository leads, OrganizationRepository organizations, OutboundMessageRepository messages, Environment environment,
                          ObjectMapper objectMapper, RestClient.Builder restClientBuilder,
                          EmailDeliveryService emailDelivery) {
        this.leads = leads;
        this.organizations = organizations;
        this.messages = messages;
        this.environment = environment;
        this.objectMapper = objectMapper;
        this.restClient = restClientBuilder.build();
        this.emailDelivery = emailDelivery;
    }

    public MessagingConfigDto configuration() {
        return new MessagingConfigDto(emailConfigured(), whatsappConfigured());
    }

    @Transactional(readOnly = true)
    public List<MessageDto> history(UUID organizationId, UUID leadId) {
        requireLead(organizationId, leadId);
        return messages.findTop50ByOrganizationIdAndLeadIdOrderByCreatedAtDesc(organizationId, leadId)
                .stream().map(MessageDto::from).toList();
    }

    @Transactional
    public MessageDto send(UUID organizationId, UUID actorId, UUID leadId, MessageRequest request) {
        Lead lead = requireLead(organizationId, leadId);
        String channel = request.channel().trim().toUpperCase(Locale.ROOT);
        if (!EMAIL.equals(channel) && !WHATSAPP.equals(channel)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Channel must be EMAIL or WHATSAPP");
        }
        OutboundMessage message = new OutboundMessage();
        message.setOrganizationId(organizationId);
        message.setLeadId(leadId);
        message.setActorUserId(actorId);
        message.setChannel(channel);
        message.setStatus("PENDING");
        messages.save(message);

        try {
            String recipient = EMAIL.equals(channel) ? lead.getEmail() : lead.getPhone();
            if (recipient == null || recipient.isBlank()) {
                throw new MessagingProviderException("RECIPIENT_MISSING");
            }
            String providerId = EMAIL.equals(channel)
                    ? sendEmail(organizationId, recipient, request.message())
                    : sendWhatsApp(recipient, request);
            message.setProviderMessageId(providerId);
            message.setStatus("SENT");
        } catch (MessagingProviderException e) {
            message.setStatus("FAILED");
            message.setErrorCode(e.code());
        }
        return MessageDto.from(messages.save(message));
    }

    private Lead requireLead(UUID organizationId, UUID leadId) {
        return leads.findByIdAndOrganizationId(leadId, organizationId)
                .orElseThrow(() -> ApiException.notFound("Lead"));
    }

    private boolean emailConfigured() {
        return emailDelivery.isConfigured();
    }

    private boolean whatsappConfigured() {
        return has("WHATSAPP_ACCESS_TOKEN") && has("WHATSAPP_PHONE_NUMBER_ID")
                && has("WHATSAPP_API_VERSION");
    }

    private String sendEmail(UUID organizationId, String recipient, String body) {
        Organization organization = organizations.findById(organizationId)
                .orElseThrow(() -> ApiException.notFound("Organization"));
        String companyName = organization.getName().replaceAll("\\p{Cntrl}+", " ");
        emailDelivery.send(recipient, "A message from " + companyName, body);
        return null;
    }

    private String sendWhatsApp(String recipient, MessageRequest request) {
        if (!whatsappConfigured()) throw new MessagingProviderException("WHATSAPP_PROVIDER_NOT_CONFIGURED");
        if (request.templateName() == null || !request.templateName().matches("[a-zA-Z0-9_]{1,512}")) {
            throw new MessagingProviderException("WHATSAPP_TEMPLATE_REQUIRED");
        }
        String language = request.templateLanguage() == null || request.templateLanguage().isBlank()
                ? "en_US" : request.templateLanguage().trim();
        if (!language.matches("[a-zA-Z_]{2,20}")) throw new MessagingProviderException("WHATSAPP_LANGUAGE_INVALID");
        if (!recipient.matches("\\+?[0-9().\\s-]+")) throw new MessagingProviderException("RECIPIENT_INVALID");
        String digits = recipient.replaceAll("[^0-9]", "");
        if (digits.length() < 7 || digits.length() > 15) throw new MessagingProviderException("RECIPIENT_INVALID");

        String version = environment.getRequiredProperty("WHATSAPP_API_VERSION");
        String phoneNumberId = environment.getRequiredProperty("WHATSAPP_PHONE_NUMBER_ID");
        if (!version.matches("v[0-9]+\\.[0-9]+") || !phoneNumberId.matches("[0-9]+")) {
            throw new MessagingProviderException("WHATSAPP_PROVIDER_CONFIG_INVALID");
        }
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "to", digits,
                "type", "template",
                "template", Map.of(
                        "name", request.templateName(),
                        "language", Map.of("code", language),
                        "components", List.of(Map.of(
                                "type", "body",
                                "parameters", List.of(Map.of("type", "text", "text", request.message()))))));
        try {
            String response = restClient.post()
                    .uri(URI.create("https://graph.facebook.com/" + version + "/" + phoneNumberId + "/messages"))
                    .header("Authorization", "Bearer " + environment.getRequiredProperty("WHATSAPP_ACCESS_TOKEN"))
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            JsonNode root = objectMapper.readTree(response == null ? "{}" : response);
            JsonNode id = root.path("messages").path(0).path("id");
            if (id.isMissingNode() || !id.isTextual()) throw new MessagingProviderException("WHATSAPP_RESPONSE_INVALID");
            return id.asText();
        } catch (RestClientException e) {
            throw new MessagingProviderException("WHATSAPP_DELIVERY_FAILED", e);
        } catch (JsonProcessingException e) {
            throw new MessagingProviderException("WHATSAPP_RESPONSE_INVALID", e);
        }
    }

    private boolean has(String property) {
        String value = environment.getProperty(property);
        return value != null && !value.isBlank();
    }
}
