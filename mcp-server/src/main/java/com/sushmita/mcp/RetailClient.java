package com.sushmita.mcp;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
@Component
public class RetailClient {
    private final RestClient api, auth;
    private final String tokenUrl, clientId, username, password;
    private String token;
    private Instant expiry = Instant.EPOCH;
    public RetailClient(@Value("${retail.gateway}") String gateway,
            @Value("${retail.token-url}") String tokenUrl,
            @Value("${retail.client-id}") String clientId,
            @Value("${retail.username}") String username,
            @Value("${retail.password}") String password) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        api = RestClient.builder().baseUrl(gateway).requestFactory(factory).build();
        auth = RestClient.builder().requestFactory(factory).build();
        this.tokenUrl=tokenUrl; this.clientId=clientId; this.username=username; this.password=password;
    }
    private synchronized String accessToken() {
        if (token != null && Instant.now().isBefore(expiry)) return token;
        if (username.isBlank() || password.isBlank()) throw new IllegalStateException("Configure local RETAIL_USERNAME and RETAIL_PASSWORD");
        var form = new LinkedMultiValueMap<String,String>();
        form.add("grant_type","password"); form.add("client_id",clientId);
        form.add("username",username); form.add("password",password);
        Map<String,Object> result;
        try { result=auth.post().uri(tokenUrl).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>() {}); }
        catch (RestClientResponseException e) { throw new IllegalStateException("Keycloak authentication failed: HTTP " + e.getStatusCode().value()); }
        if (result==null || !(result.get("access_token") instanceof String value)) throw new IllegalStateException("Keycloak did not return a token");
        token=value;
        long seconds=result.get("expires_in") instanceof Number n ? n.longValue() : 0;
        expiry=Instant.now().plusSeconds(Math.max(0,seconds-30));
        return token;
    }
    public String get(String path, boolean secured, Object... args) {
        var request=api.get().uri(path,args);
        if (secured) request.headers(h -> h.setBearerAuth(accessToken()));
        return request.retrieve().body(String.class);
    }
    public String createOrder(String productId,int quantity) {
        return api.post().uri("/api/orders").headers(h -> h.setBearerAuth(accessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items",java.util.List.of(Map.of("productId",productId,"quantity",quantity))))
                .retrieve().body(String.class);
    }
}
