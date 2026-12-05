import api from './api';

export const SUGGESTED_PROMPTS = [
  'Find student accommodation near my university',
  'Show available rooms within my budget',
  'Find verified boarding houses',
];

const aiAssistantService = {
  async queryAssistant(query, conversationId = null) {
    return (await api.post('/ai/chat', { message: query, conversationId })).data;
  },
  async listConversations() {
    return (await api.get('/ai/conversations')).data;
  },
  async getConversation(conversationId) {
    return (await api.get(`/ai/conversations/${conversationId}`)).data;
  },
};

export default aiAssistantService;
