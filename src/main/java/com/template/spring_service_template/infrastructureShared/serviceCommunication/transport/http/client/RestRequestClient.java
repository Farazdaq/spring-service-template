
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.client;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.RequestClient;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;

@Component
public class RestRequestClient implements RequestClient {

    private final RestClient restClient;
    private final ServiceEndpointResolver endpointResolver;

    public RestRequestClient(
            RestClient restClient,
            ServiceEndpointResolver endpointResolver
    ) {
        this.restClient = restClient;
        this.endpointResolver = endpointResolver;
    }

    @Override
    public <TRequest, TResponse> TResponse send(
            String service,
            String operation,
            TRequest request,
            Class<TResponse> responseType
    ) {

        if (responseType == null) {
            throw new IllegalArgumentException(
                    "Response type must not be null."
            );
        }

        URI uri = endpointResolver.resolve(service, operation);

        try {

            RestClient.RequestBodySpec requestSpec = restClient
                    .post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON);

            RestClient.ResponseSpec responseSpec;

            if (request != null) {
                responseSpec = requestSpec
                        .body(request)
                        .retrieve();
            } else {
                responseSpec = requestSpec.retrieve();
            }

            return responseSpec.body(responseType);

        } catch (RestClientResponseException exception) {

            throw new ServiceCommunicationException(
                    "Remote service returned HTTP "
                            + exception.getStatusCode().value()
                            + ": " + service,
                    service,
                    operation,
                    exception.getStatusCode().value(),
                    exception
            );

        } catch (RestClientException exception) {

            throw new ServiceCommunicationException(
                    "Could not communicate with remote service: " + service,
                    service,
                    operation,
                    null,
                    exception
            );
        }
    }
}
