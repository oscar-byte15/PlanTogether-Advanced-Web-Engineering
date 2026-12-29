package de.fhdo.PlanTogether.config;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.function.Function;

@Configuration
public class GraphQlScalarConfig {

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder
                .scalar(isoTemporalScalar("Date", "ISO-8601 LocalDate (yyyy-MM-dd)", LocalDate.class, LocalDate::parse))
                .scalar(isoTemporalScalar("Time", "ISO-8601 LocalTime (HH:mm or HH:mm:ss)", LocalTime.class, LocalTime::parse))
                .scalar(isoTemporalScalar("DateTime", "ISO-8601 LocalDateTime (yyyy-MM-ddTHH:mm:ss)", LocalDateTime.class, LocalDateTime::parse));
    }

    private <T> GraphQLScalarType isoTemporalScalar(
            String name,
            String description,
            Class<T> targetType,
            Function<String, T> parser
    ) {
        return GraphQLScalarType.newScalar()
                .name(name)
                .description(description)
                .coercing(new Coercing<T, String>() {
                    @Override
                    public String serialize(Object dataFetcherResult, GraphQLContext graphQLContext, Locale locale)
                            throws CoercingSerializeException {
                        if (targetType.isInstance(dataFetcherResult)) {
                            return dataFetcherResult.toString();
                        }
                        if (dataFetcherResult instanceof String s) {
                            try {
                                return parser.apply(s).toString();
                            } catch (DateTimeParseException e) {
                                throw new CoercingSerializeException("Invalid " + name + " value: " + s, e);
                            }
                        }
                        throw new CoercingSerializeException(
                                "Expected " + targetType.getSimpleName() + " for scalar " + name);
                    }

                    @Override
                    public T parseValue(Object input, GraphQLContext graphQLContext, Locale locale)
                            throws CoercingParseValueException {
                        if (targetType.isInstance(input)) {
                            return targetType.cast(input);
                        }
                        if (input instanceof String s) {
                            try {
                                return parser.apply(s);
                            } catch (DateTimeParseException e) {
                                throw new CoercingParseValueException("Invalid " + name + " value: " + s, e);
                            }
                        }
                        throw new CoercingParseValueException(
                                "Expected ISO-8601 String for scalar " + name);
                    }

                    @Override
                    public T parseLiteral(Value<?> input, CoercedVariables variables,
                                          GraphQLContext graphQLContext, Locale locale)
                            throws CoercingParseLiteralException {
                        if (input instanceof StringValue sv) {
                            try {
                                return parser.apply(sv.getValue());
                            } catch (DateTimeParseException e) {
                                throw new CoercingParseLiteralException(
                                        "Invalid " + name + " literal: " + sv.getValue(), e);
                            }
                        }
                        throw new CoercingParseLiteralException(
                                "Expected StringValue literal for scalar " + name);
                    }

                    @Override
                    public Value<?> valueToLiteral(Object input, GraphQLContext graphQLContext, Locale locale) {
                        return StringValue.newStringValue(serialize(input, graphQLContext, locale)).build();
                    }
                })
                .build();
    }
}
