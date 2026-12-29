package de.fhdo.PlanTogether.exceptions;

import graphql.ErrorClassification;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;

import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;

@Component
public class GraphQlExceptionResolver
        extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(
            Throwable ex,
            DataFetchingEnvironment env) {

        ErrorClassification classification;
        String message;

        // Requested resource does not exist
        if (ex instanceof ResourceNotFoundException) {
            classification = ErrorType.NOT_FOUND;
            message = ex.getMessage();

            // Invalid argument binding, such as a malformed UUID
        } else if (ex instanceof BindException) {
            classification = ErrorType.BAD_REQUEST;
            message = "Invalid argument value or format";

            // Business validation failure
        } else if (ex instanceof IllegalArgumentException) {
            classification = ErrorType.BAD_REQUEST;
            message = ex.getMessage();

            // Operation conflicts with the current resource state
        } else if (ex instanceof IllegalStateException) {
            classification = ErrorClassification.errorClassification("CONFLICT");
            message = ex.getMessage();

            // Allow Spring GraphQL to handle unexpected exceptions
        } else {
            return null;
        }

        return GraphqlErrorBuilder.newError(env)
                .errorType(classification)
                .message(message)
                .build();
    }
}