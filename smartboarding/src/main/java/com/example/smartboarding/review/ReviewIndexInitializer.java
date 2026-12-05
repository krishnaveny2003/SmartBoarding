package com.example.smartboarding.review;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class ReviewIndexInitializer implements InitializingBean {
	private final MongoTemplate mongoTemplate;

	public ReviewIndexInitializer(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	@Override
	public void afterPropertiesSet() {
		var indexOps = mongoTemplate.indexOps(StudentReview.class);
		var bookingIndexExists = indexOps.getIndexInfo().stream()
				.anyMatch(index -> index.isUnique()
						&& index.getIndexFields().stream()
								.anyMatch(field -> "bookingId".equals(field.getKey())));
		if (!bookingIndexExists) {
			indexOps.ensureIndex(new Index()
					.on("bookingId", Sort.Direction.ASC)
					.unique()
					.named("uq_review_per_booking"));
		}
	}
}
