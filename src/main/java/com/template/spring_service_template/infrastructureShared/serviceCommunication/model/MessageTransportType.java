
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

/**
 * Communication transports supported by the platform.
 */
public enum MessageTransportType {

    LOCAL,

    KAFKA,

    RABBITMQ,

    REST,

    GRPC,

    WEBHOOK
}
