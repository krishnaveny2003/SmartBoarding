import React, { useState, useRef, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import aiAssistantService, { SUGGESTED_PROMPTS } from '../../services/aiAssistantService';
import RoomPhotoGallery from '../../components/common/RoomPhotoGallery';
import BrandWordmark from '../../components/common/BrandWordmark';
import {
  Sparkles,
  Send,
  Bot,
  User,
  ArrowRight,
  RotateCcw,
} from 'lucide-react';

const createWelcomeMessage = (name = 'there') => ({
  id: 'msg-welcome',
  sender: 'assistant',
  text: `Hello ${name}! I am StayHuB's Boarding Assistant. Tell me what kind of student accommodation you need (e.g. "Find girls' boarding below LKR 15,000 within 2 km with Wi-Fi") and I will search our verified university listings for you.`,
  recommendedProperties: [],
  timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
});

export const AiBoardingAssistant = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const messagesEndRef = useRef(null);

  const [inputQuery, setInputQuery] = useState('');
  const [messages, setMessages] = useState([
    createWelcomeMessage(user?.name ? user.name.split(' ')[0] : 'there'),
  ]);
  const [loading, setLoading] = useState(false);
  const [conversationId, setConversationId] = useState(null);
  const [savedConversations, setSavedConversations] = useState([]);
  const [historyError, setHistoryError] = useState('');

  const refreshConversations = useCallback(async () => {
    try {
      setSavedConversations(await aiAssistantService.listConversations());
      setHistoryError('');
    } catch {
      setHistoryError('Previous conversations could not be loaded.');
    }
  }, []);

  useEffect(() => {
    refreshConversations();
  }, [refreshConversations]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages, loading]);

  const handleSendMessage = async (textToSend) => {
    const query = textToSend || inputQuery;
    if (!query.trim()) return;

    const userMessage = {
      id: 'msg-' + Date.now(),
      sender: 'user',
      text: query,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    };

    setMessages((prev) => [...prev, userMessage]);
    setInputQuery('');
    setLoading(true);

    try {
      const response = await aiAssistantService.queryAssistant(query, conversationId);
      setConversationId(response.conversationId || null);

      const assistantMessage = {
        id: 'msg-' + (Date.now() + 1),
        sender: 'assistant',
        text: response.replyText,
        recommendedProperties: response.recommendedProperties || [],
        criteria: response.criteria || [],
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      };

      setMessages((prev) => [...prev, assistantMessage]);
      refreshConversations();
    } catch {
      setMessages((prev) => [
        ...prev,
        {
          id: 'msg-' + (Date.now() + 1),
          sender: 'assistant',
          text: 'I encountered an error while searching for boarding places. Please try again or browse the discovery page directly.',
          recommendedProperties: [],
          timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  const handleResetChat = () => {
    setConversationId(null);
    setMessages([createWelcomeMessage(user?.name ? user.name.split(' ')[0] : 'there')]);
    setInputQuery('');
  };

  const handleLoadConversation = async (id) => {
    if (!id) return;
    try {
      const conversation = await aiAssistantService.getConversation(id);
      setConversationId(conversation.id);
      setMessages((conversation.messages || []).map((message, index) => ({
        id: `${conversation.id}-${index}`,
        sender: message.role?.toLowerCase() === 'user' ? 'user' : 'assistant',
        text: message.content,
        recommendedProperties: [],
        timestamp: message.timestamp
          ? new Date(message.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
          : '',
      })));
    } catch {
      setHistoryError('That conversation could not be loaded.');
    }
  };

  return (
    <div className="space-y-4 max-w-4xl mx-auto pb-12">
      {/* Top Assistant Header & Transparency Banner */}
      <div className="bg-white rounded-3xl p-5 border border-[#E8D8C5] shadow-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[#09251C] flex items-center justify-center text-white shadow-xs">
            <Sparkles className="w-5 h-5 text-[#A55704]" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-base font-bold text-[#09251C]">
                <BrandWordmark className="text-base" /> AI Boarding Assistant
              </h1>
              <span className="text-[10px] font-bold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                Rule-Assisted Query Engine
              </span>
            </div>
            <p className="text-[11px] text-[#647168]">
              Dedicated conversational matcher querying verified university boarding database
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 self-start sm:self-auto">
          {savedConversations.length > 0 && (
            <select
              value={conversationId || ''}
              onChange={(event) => handleLoadConversation(event.target.value)}
              aria-label="Load previous conversation"
              className="max-w-40 rounded-lg border border-[#E8D8C5] bg-white px-2 py-1.5 text-xs text-[#647168]"
            >
              <option value="">Previous chats</option>
              {savedConversations.map((conversation) => (
                <option key={conversation.id} value={conversation.id}>
                  {conversation.title || 'Boarding conversation'}
                </option>
              ))}
            </select>
          )}
          <button
            type="button"
            onClick={handleResetChat}
            className="text-xs font-semibold text-[#647168] hover:text-[#09251C] flex items-center gap-1 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" /> New Chat
          </button>
        </div>
      </div>
      {historyError && <p className="text-xs text-rose-700">{historyError}</p>}

      {/* Chat Messages Container */}
      <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs p-4 sm:p-6 min-h-[480px] max-h-[620px] overflow-y-auto space-y-6">
        {messages.map((msg) => {
          const isUser = msg.sender === 'user';
          return (
            <div
              key={msg.id}
              className={`flex gap-3 ${isUser ? 'justify-end' : 'justify-start'}`}
            >
              {!isUser && (
                <div className="w-8 h-8 rounded-full bg-[#09251C] text-white flex items-center justify-center shrink-0 mt-1 shadow-2xs">
                  <Bot className="w-4 h-4 text-[#A55704]" />
                </div>
              )}

              <div
                className={`max-w-[85%] sm:max-w-[75%] rounded-3xl p-4 sm:p-5 space-y-3 ${
                  isUser
                    ? 'bg-[#09251C] text-white rounded-br-xs'
                    : 'bg-[#F8EADC] border border-[#E8D8C5] text-[#09251C] rounded-bl-xs'
                }`}
              >
                <div className="text-xs leading-relaxed">
                  {msg.text.replace(/₹\s*/g, 'LKR ').replace(/\b(?:INR|Rs\.?)\s*/gi, 'LKR ')}
                </div>

                {/* Display Property Recommendation Cards inside response */}
                {msg.recommendedProperties && msg.recommendedProperties.length > 0 && (
                  <div className="grid grid-cols-1 gap-3 pt-2">
                    {msg.recommendedProperties.map((prop) => (
                      <div
                        key={prop.id}
                        className="p-3 rounded-2xl bg-white border border-[#E8D8C5] space-y-3"
                      >
                        <button
                          type="button"
                          onClick={() => navigate(`/student/properties/${prop.id}`)}
                          className="w-full text-left space-y-2 cursor-pointer"
                        >
                          {prop.images?.[0] ? (
                            <img
                              src={prop.images[0]}
                              alt={`${prop.name} general photo`}
                              className="w-full h-24 object-cover rounded-xl"
                            />
                          ) : (
                            <div className="w-full h-16 flex items-center justify-center rounded-xl bg-[#F8EADC] text-[10px] text-[#647168]">
                              No general property photo
                            </div>
                          )}
                          <div>
                            <div className="font-bold text-xs text-[#09251C] line-clamp-1">
                              {prop.name}
                            </div>
                            <div className="text-[10px] text-[#647168]">
                              {prop.nearestUniversity || prop.city}
                              {prop.distanceDisplay ? ` • ${prop.distanceDisplay}` : ''}
                            </div>
                          </div>
                          <div className="flex items-center justify-between pt-1 border-t border-gray-100 text-xs">
                            <span className="font-extrabold text-[#09251C]">
                              LKR {prop.monthlyPrice?.toLocaleString('en-LK')}/mo
                            </span>
                            <span className="text-[10px] font-bold text-[#09251C] flex items-center gap-0.5">
                              Details <ArrowRight className="w-3 h-3" />
                            </span>
                          </div>
                        </button>

                        {(prop.rooms || []).map((room) => (
                          <section
                            key={`${prop.id}-${room.roomNumber}`}
                            className="space-y-2 border-t border-gray-100 pt-3"
                          >
                            <div className="flex flex-wrap items-baseline justify-between gap-1">
                              <h3 className="text-xs font-bold text-[#09251C]">
                                Room {room.roomNumber} · {room.type}
                              </h3>
                              <span className="text-[10px] font-semibold text-[#647168]">
                                LKR {room.pricePerBed?.toLocaleString('en-LK') ?? '—'} / bed
                              </span>
                            </div>
                            <p className="text-[10px] text-[#647168]">
                              {room.availableBeds} of {room.totalBeds} beds available
                            </p>
                            <div className="flex flex-wrap gap-1.5">
                              {(room.beds || []).map((bed, index) => (
                                <span
                                  key={`${room.roomNumber}-${bed.number ?? index}`}
                                  className={`rounded-full px-2 py-1 text-[9px] font-semibold ${
                                    bed.available
                                      ? 'bg-emerald-50 text-emerald-800'
                                      : 'bg-gray-100 text-gray-600'
                                  }`}
                                >
                                  Bed {bed.number}: {bed.available ? 'Available' : bed.status}
                                </span>
                              ))}
                            </div>
                            <RoomPhotoGallery
                              images={room.images || []}
                              roomLabel={`Room ${room.roomNumber}`}
                            />
                          </section>
                        ))}
                      </div>
                    ))}
                  </div>
                )}

                <div
                  className={`text-[9px] ${
                    isUser ? 'text-white/60 text-right' : 'text-[#647168]'
                  }`}
                >
                  {msg.timestamp}
                </div>
              </div>

              {isUser && (
                <div className="w-8 h-8 rounded-full bg-[#F8EADC] text-[#09251C] flex items-center justify-center shrink-0 mt-1 font-bold text-xs">
                  <User className="w-4 h-4" />
                </div>
              )}
            </div>
          );
        })}

        {/* Typing indicator */}
        {loading && (
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-full bg-[#09251C] text-white flex items-center justify-center shrink-0 shadow-2xs">
              <Bot className="w-4 h-4 text-[#A55704]" />
            </div>
            <div className="p-4 rounded-3xl bg-[#F8EADC] border border-[#E8D8C5] text-xs text-[#647168] flex items-center gap-2">
              <div className="flex gap-1">
                <span className="w-1.5 h-1.5 bg-[#09251C] rounded-full animate-bounce" />
                <span className="w-1.5 h-1.5 bg-[#09251C] rounded-full animate-bounce [animation-delay:0.2s]" />
                <span className="w-1.5 h-1.5 bg-[#09251C] rounded-full animate-bounce [animation-delay:0.4s]" />
              </div>
              <span>Searching verified accommodation database...</span>
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      {/* Suggested Prompt Pills */}
      <div className="space-y-1.5">
        <div className="text-[11px] font-bold text-[#647168]">Try asking:</div>
        <div className="flex gap-2 overflow-x-auto pb-1">
          {SUGGESTED_PROMPTS.map((prompt, idx) => (
            <button
              key={idx}
              type="button"
              onClick={() => handleSendMessage(prompt)}
              className="px-3 py-1.5 rounded-full bg-white border border-[#E8D8C5] hover:bg-[#F8EADC] hover:border-[#09251C]/30 text-xs text-[#09251C] whitespace-nowrap transition-colors cursor-pointer"
            >
              {prompt}
            </button>
          ))}
        </div>
      </div>

      {/* Input Form */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          handleSendMessage();
        }}
        className="flex items-center gap-2 bg-white p-2 rounded-2xl border border-[#E8D8C5] shadow-xs"
      >
        <input
          type="text"
          value={inputQuery}
          onChange={(e) => setInputQuery(e.target.value)}
          placeholder="Ask for boarding by location, budget, room type, or facilities..."
          className="flex-1 px-4 py-2.5 text-xs sm:text-sm bg-transparent focus:outline-none"
        />
        <button
          type="submit"
          disabled={!inputQuery.trim() || loading}
          className="p-3 rounded-xl bg-[#09251C] text-white hover:bg-[#061913] disabled:opacity-50 transition-colors shadow-xs cursor-pointer"
        >
          <Send className="w-4 h-4" />
        </button>
      </form>

      {/* Disclaimer */}
      <p className="text-[10px] text-center text-[#647168]">
        Assistant strictly queries verified active university boarding records. The assistant cannot independently initiate payments or confirm bookings.
      </p>
    </div>
  );
};

export default AiBoardingAssistant;
