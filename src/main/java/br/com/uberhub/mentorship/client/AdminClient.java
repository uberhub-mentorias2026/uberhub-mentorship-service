package br.com.uberhub.mentorship.client;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import br.com.uberhub.mentorship.client.dto.ExternalModels.CreateRewardVoucherRequest;
import br.com.uberhub.mentorship.client.dto.ExternalModels.ExternalVoucherDto;
import br.com.uberhub.mentorship.exception.BusinessRuleException;

@Component
public class AdminClient {

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public AdminClient(@Value("${services.admin.url}") String adminUrl,
                       ServiceTokenProvider serviceTokenProvider,
                       RestClient.Builder builder) {
        this.restClient = builder.baseUrl(adminUrl).build();
        this.serviceTokenProvider = serviceTokenProvider;
    }

    public List<ExternalVoucherDto> getMyVouchers(String bearerToken) {
        try {
            ExternalVoucherDto[] body = restClient.get()
                    .uri("/api/v1/admin/vouchers/mine")
                    .header(HttpHeaders.AUTHORIZATION, bearerToken)
                    .retrieve()
                    .body(ExternalVoucherDto[].class);
            return body == null ? Collections.emptyList() : Arrays.asList(body);
        } catch (Exception ex) {
            throw new BusinessRuleException(
                    "voucher_service_unavailable",
                    "Não foi possível consultar vouchers no admin-service");
        }
    }

    public ExternalVoucherDto consumeVoucher(String voucherId, String bearerToken) {
        try {
            return restClient.post()
                    .uri("/api/v1/admin/vouchers/{id}/consume", voucherId)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken)
                    .retrieve()
                    .body(ExternalVoucherDto.class);
        } catch (HttpClientErrorException ex) {
            throw new BusinessRuleException(
                    "voucher_not_available",
                    "Voucher inválido, expirado ou já utilizado");
        } catch (Exception ex) {
            throw new BusinessRuleException(
                    "voucher_service_unavailable",
                    "Não foi possível consumir o voucher no admin-service");
        }
    }

    public void createRewardVoucher(String menteeId) {
        String expiresAt = LocalDateTime.now(ZoneOffset.UTC)
                .plusMonths(6)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        CreateRewardVoucherRequest payload = new CreateRewardVoucherRequest(menteeId, 100, true, expiresAt);

        restClient.post()
                .uri("/api/v1/admin/vouchers")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenProvider.generateServiceToken())
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}