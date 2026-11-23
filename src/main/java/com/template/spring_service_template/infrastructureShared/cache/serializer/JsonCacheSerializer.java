package com.template.spring_service_template.infrastructureShared.cache.serializer;

import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.template.spring_service_template.infrastructureShared.cache.autoconfigure.CacheProperties;



public class JsonCacheSerializer implements CacheSerializer{

    private final GenericJacksonJsonRedisSerializer delegate;

    public JsonCacheSerializer(CacheProperties properties) {
        BasicPolymorphicTypeValidator.Builder validatorBuilder = BasicPolymorphicTypeValidator.builder().allowSubTypesWithExplicitDeserializer();
        for(String allowedPackage:  properties.getSerialization().getAllowedPackages()){
            if(allowedPackage==null || allowedPackage.isBlank()){
                throw new IllegalArgumentException("Cache serialization package cannot be blank");
            }
            validatorBuilder.allowIfSubType(allowedPackage);
        }
        var builder = GenericJacksonJsonRedisSerializer.builder()
                .enableDefaultTyping(validatorBuilder.build());

        if (properties.isCacheNullValues()) {
            builder.enableSpringCacheNullValueSupport();
        }

        this.delegate = builder.build();

    }



    @Override
    public byte[] serialize(Object value) throws SerializationException {
        return delegate.serialize(value);
    }

    @Override
    public @Nullable Object deserialize(byte[] source) throws SerializationException {
        return delegate.deserialize(source);
    }
}
