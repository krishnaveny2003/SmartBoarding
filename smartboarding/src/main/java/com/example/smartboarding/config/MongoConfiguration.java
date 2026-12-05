package com.example.smartboarding.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.convert.DefaultDbRefResolver;
import org.springframework.data.mongodb.core.convert.DefaultMongoTypeMapper;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;

@Configuration
public class MongoConfiguration {

	@Bean
	MappingMongoConverter mappingMongoConverter(
			MongoDatabaseFactory databaseFactory,
			MongoMappingContext mappingContext,
			MongoCustomConversions customConversions) {
		var converter = new MappingMongoConverter(new DefaultDbRefResolver(databaseFactory), mappingContext);
		converter.setCustomConversions(customConversions);
		converter.setTypeMapper(new DefaultMongoTypeMapper(null));
		return converter;
	}
}
