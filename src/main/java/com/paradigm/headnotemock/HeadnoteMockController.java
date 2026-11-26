package com.paradigm.headnotemock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class HeadnoteMockController {

    private static final Logger log = LoggerFactory.getLogger(HeadnoteMockController.class);
    private final Map<String, Map<String, Object>> firms = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> bankAccounts = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> clients = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> transactions = new ConcurrentHashMap<>();

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "headnote-mock");
    }

    @RequestMapping("/recaptcha/siteverify")
    public Map<String, Object> recaptchaSiteVerify() {
        return Map.of(
                "success", true,
                "score", 0.9,
                "action", "onSchedulerPaymentSubmit"
        );
    }

    @GetMapping(value = "/v2/js/hp-file-upload.js", produces = "application/javascript")
    public String fileUploadWidgetScript() {
        return """
                (function () {
                  function HPFileUpload(elementId, options, onSuccess, onReset, onError) {
                    var el = document.getElementById(elementId);
                    if (!el || !el.parentNode) return;
                    var existing = document.getElementById(elementId + '-mock');
                    if (existing) existing.remove();
                    var wrap = document.createElement('div');
                    wrap.id = elementId + '-mock';
                    wrap.style.cssText = 'border:1px dashed #94a3b8;border-radius:8px;padding:12px 12px 12px 44px;text-align:center;cursor:pointer;min-height:56px;';
                    var label = document.createElement('div');
                    label.textContent = (options && options.default_message) || 'Click to select file (Mock Upload)';
                    label.style.cssText = 'font-size:13px;color:#475569;margin-bottom:6px;';
                    var input = document.createElement('input');
                    input.type = 'file';
                    input.onchange = function () {
                      if (input.files && input.files[0] && typeof onSuccess === 'function') {
                        var name = 'mock-' + Date.now() + '-' + input.files[0].name;
                        label.textContent = 'Uploaded: ' + input.files[0].name;
                        onSuccess({ upload: { filename: name } });
                      }
                    };
                    wrap.appendChild(label);
                    wrap.appendChild(input);
                    el.parentNode.insertBefore(wrap, el.nextSibling);
                  }
                  HPFileUpload.reset = function (elementId) {
                    var existing = document.getElementById(elementId + '-mock');
                    if (existing) existing.remove();
                  };
                  window.HPFileUpload = HPFileUpload;
                })();
                """;
    }

    @PostMapping("/v1/firms")
    public Map<String, Object> createFirm(@RequestBody(required = false) Map<String, Object> body) {
        String firmId = UUID.randomUUID().toString();
        Map<String, Object> payload = extractPayload(body);
        String now = OffsetDateTime.now(ZoneOffset.UTC).toString();

        Map<String, Object> data = new LinkedHashMap<>(payload);
        data.put("id", firmId);
        data.put("status", "VERIFIED");
        data.put("did_agree_to_tos", true);
        data.put("firm_company_tax_id_provided", true);
        data.put("primary_attorney_id", UUID.randomUUID().toString());
        data.put("created_at", now);
        data.put("updated_at", now);
        firms.put(firmId, data);

        log.info("Mock Headnote createFirm firmId={} name={}", firmId, payload.get("name"));
        return wrapSuccess(data);
    }

    @GetMapping("/v1/firms")
    public Map<String, Object> listFirms() {
        return wrapSuccess(new ArrayList<>(firms.values()));
    }

    @GetMapping("/v1/firms/{firmId}")
    public Map<String, Object> getFirm(@PathVariable String firmId) {
        Map<String, Object> data = firms.getOrDefault(firmId, new LinkedHashMap<>(Map.of(
                "id", firmId,
                "status", "VERIFIED",
                "did_agree_to_tos", true
        )));
        return wrapSuccess(data);
    }

    @PostMapping("/v1/firms/{firmId}")
    public Map<String, Object> updateFirm(
            @PathVariable String firmId,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> payload = extractPayload(body);
        Map<String, Object> existing = new LinkedHashMap<>(firms.getOrDefault(firmId, Map.of("id", firmId)));
        existing.putAll(payload);
        existing.put("id", firmId);
        existing.put("status", "VERIFIED");
        existing.put("updated_at", OffsetDateTime.now(ZoneOffset.UTC).toString());
        firms.put(firmId, existing);
        return wrapSuccess(List.of(existing));
    }

    @PostMapping("/v1/firms/{firmId}/bank_accounts")
    public Map<String, Object> createFirmBankAccount(
            @PathVariable String firmId,
            @RequestBody(required = false) Map<String, Object> body) {
        String bankId = UUID.randomUUID().toString();
        Map<String, Object> payload = extractPayload(body);
        String now = OffsetDateTime.now(ZoneOffset.UTC).toString();

        Map<String, Object> data = new LinkedHashMap<>(payload);
        data.put("id", bankId);
        data.put("firm_id", firmId);
        data.put("status", "ACTIVE");
        data.put("is_default", payload.getOrDefault("is_default", true));
        data.put("is_archived", false);
        data.put("incoming_credit_card_payments_allowed", true);
        data.put("incoming_ach_payments_allowed", true);
        data.put("voided_check_is_uploaded", true);
        if (payload.get("voided_check_image_filename") != null) {
            data.put("voided_check_image_filename", payload.get("voided_check_image_filename"));
        }
        data.put("created_at", now);
        data.put("updated_at", now);
        bankAccounts.put(bankId, data);

        log.info("Mock Headnote createFirmBankAccount firmId={} bankId={}", firmId, bankId);
        return wrapSuccess(data);
    }

    @GetMapping({"/v1/firms/{firmId}/bank_accounts", "/v1/firms/{firmId}/bank_acounts"})
    public Map<String, Object> listFirmBankAccounts(@PathVariable String firmId) {
        List<Map<String, Object>> list = bankAccounts.values().stream()
                .filter(b -> firmId.equals(b.get("firm_id")))
                .toList();
        return wrapSuccess(list);
    }

    @GetMapping("/v1/firms/{firmId}/bank_accounts/{bankId}")
    public Map<String, Object> getFirmBankAccount(@PathVariable String firmId, @PathVariable String bankId) {
        Map<String, Object> data = bankAccounts.getOrDefault(bankId, Map.of(
                "id", bankId,
                "firm_id", firmId,
                "status", "ACTIVE",
                "is_default", true,
                "is_archived", false,
                "voided_check_is_uploaded", true,
                "incoming_credit_card_payments_allowed", true,
                "incoming_ach_payments_allowed", true
        ));
        return wrapSuccess(data);
    }

    @PostMapping("/v1/firms/{firmId}/bank_accounts/{bankId}")
    public Map<String, Object> updateFirmBankAccount(
            @PathVariable String firmId,
            @PathVariable String bankId,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> payload = extractPayload(body);
        Map<String, Object> existing = new LinkedHashMap<>(bankAccounts.getOrDefault(bankId, Map.of("id", bankId, "firm_id", firmId)));
        existing.putAll(payload);
        existing.put("status", "ACTIVE");
        existing.put("voided_check_is_uploaded", true);
        existing.put("updated_at", OffsetDateTime.now(ZoneOffset.UTC).toString());
        bankAccounts.put(bankId, existing);
        return wrapSuccess(existing);
    }

    @PostMapping("/v1/firms/{firmId}/clients")
    public Map<String, Object> createFirmClient(
            @PathVariable String firmId,
            @RequestBody(required = false) Map<String, Object> body) {
        String clientId = UUID.randomUUID().toString();
        Map<String, Object> payload = extractPayload(body);

        Map<String, Object> data = new LinkedHashMap<>(payload);
        data.put("id", clientId);
        data.put("firm_id", firmId);
        data.put("created_at", OffsetDateTime.now(ZoneOffset.UTC).toString());
        clients.put(clientId, data);

        log.info("Mock Headnote createFirmClient firmId={} clientId={} email={}", firmId, clientId, payload.get("email"));
        return wrapSuccess(data);
    }

    @GetMapping("/v1/firms/{firmId}/clients/{clientId}")
    public Map<String, Object> getFirmClient(@PathVariable String firmId, @PathVariable String clientId) {
        Map<String, Object> data = clients.getOrDefault(clientId, Map.of("id", clientId, "firm_id", firmId));
        return wrapSuccess(data);
    }

    @PostMapping("/v1/firms/{firmId}/transactions")
    public Map<String, Object> createFirmPayment(
            @PathVariable String firmId,
            @RequestBody(required = false) Map<String, Object> body) {
        String txId = UUID.randomUUID().toString();
        Map<String, Object> payload = extractPayload(body);
        String now = OffsetDateTime.now(ZoneOffset.UTC).toString();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", txId);
        data.put("firm_id", firmId);
        data.put("firm_bank_account_id", payload.get("firm_bank_account_id"));
        data.put("client_id", payload.get("client_id"));
        data.put("method", payload.getOrDefault("method", "CARD"));
        data.put("category", payload.getOrDefault("category", "PAYMENT"));
        data.put("status", "SUCCESSFUL");
        data.put("amount_in_cents", payload.getOrDefault("amount_in_cents", 0));
        data.put("fee_amount_in_cents", 0);
        data.put("currency", "USD");
        data.put("reference_id", payload.get("reference_id"));
        data.put("created_at", now);
        data.put("updated_at", now);
        transactions.put(txId, data);

        log.info("Mock Headnote createFirmPayment firmId={} txId={} amountInCents={}",
                firmId, txId, data.get("amount_in_cents"));
        return wrapSuccess(data);
    }

    @GetMapping("/v1/firms/{firmId}/transactions/{txId}")
    public Map<String, Object> getFirmTransaction(@PathVariable String firmId, @PathVariable String txId) {
        Map<String, Object> data = transactions.getOrDefault(txId, Map.of("id", txId, "firm_id", firmId, "status", "SUCCESSFUL"));
        return wrapSuccess(data);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractPayload(Map<String, Object> body) {
        if (body == null) return Map.of();
        Object nested = body.get("data");
        if (nested instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return body;
    }

    private Map<String, Object> wrapSuccess(Object data) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("success_flag", true);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("_metadata", metadata);
        resp.put("data", data);
        return resp;
    }
}
