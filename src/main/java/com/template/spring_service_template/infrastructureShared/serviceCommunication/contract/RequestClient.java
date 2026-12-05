
package com.template.spring_service_template.infrastructureShared.serviceCommunication.contract;

/**
 * Performs synchronous communication with another service.
 *
 * Implementations may use REST or gRPC.
 */
public interface RequestClient {

    /**
     * Sends a request to another service and returns its response.
     *
     * @param service target service identifier
     * @param operation target operation
     * @param request request payload
     * @param responseType expected response class
     * @param <TRequest> request type
     * @param <TResponse> response type
     * @return service response
     */
    <TRequest, TResponse> TResponse send(
            String service,
            String operation,
            TRequest request,
            Class<TResponse> responseType
    );

}
