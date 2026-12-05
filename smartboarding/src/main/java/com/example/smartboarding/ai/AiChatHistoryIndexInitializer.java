package com.example.smartboarding.ai;

import java.time.Duration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class AiChatHistoryIndexInitializer implements ApplicationRunner {
	private final MongoTemplate mongoTemplate;

	public AiChatHistoryIndexInitializer(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	@Override
	public void run(ApplicationArguments args) {
		var ttl = Duration.ofSeconds(AiConversation.CHAT_HISTORY_TTL_SECONDS);
		var conversationIndexes = mongoTemplate.indexOps(AiConversation.class);
		if (conversationIndexes.getIndexInfo().stream()
				.anyMatch(index -> "messages.timestamp".equals(index.getName()))) {
			conversationIndexes.dropIndex("messages.timestamp");
		}
		conversationIndexes.ensureIndex(new Index()
				.on("updatedAt", Sort.Direction.ASC)
				.expire(ttl)
				.named("updatedAt"));
		mongoTemplate.indexOps(AiMessage.class).ensureIndex(new Index()
				.on("timestamp", Sort.Direction.ASC)
				.expire(ttl)
				.named("timestamp"));
	}
}
