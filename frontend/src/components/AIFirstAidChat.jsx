import { useState, useEffect, useRef } from 'react';
import { Send, Mic, AlertCircle, Wifi, WifiOff, Brain, TrendingUp } from 'lucide-react';
import { aiFirstAidAPI } from '../services/apiClient';
import offlineCacheManager from '../services/OfflineCacheManager';

function AIFirstAidChat() {
    const [messages, setMessages] = useState([]);
    const [input, setInput] = useState('');
    const [loading, setLoading] = useState(false);
    const [isOnline, setIsOnline] = useState(navigator.onLine);
    const [isRecording, setIsRecording] = useState(false);
    const [sessionId] = useState(() => `session-${Date.now()}`);
    const messagesEndRef = useRef(null);

    useEffect(() => {
        const handleOnline = () => setIsOnline(true);
        const handleOffline = () => setIsOnline(false);

        window.addEventListener('online', handleOnline);
        window.addEventListener('offline', handleOffline);

        // Add welcome message
        setMessages([{
            role: 'assistant',
            content: "🚑 I'm your AI First-Aid Assistant. I can help with:\n\n• Emergency guidance (CPR, choking, bleeding)\n• Symptom assessment\n• Medical kit recommendations\n\nWhat's the situation?",
            timestamp: Date.now(),
            confidenceScore: 1.0
        }]);

        return () => {
            window.removeEventListener('online', handleOnline);
            window.removeEventListener('offline', handleOffline);
        };
    }, []);

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [messages]);

    const sendMessage = async (messageText) => {
        if (!messageText.trim()) return;

        const userMessage = {
            role: 'user',
            content: messageText,
            timestamp: Date.now()
        };

        setMessages(prev => [...prev, userMessage]);
        setInput('');
        setLoading(true);

        try {
            // Prepare message history for API
            const messageHistory = messages
                .filter(m => m.role !== 'system')
                .map(m => ({ role: m.role, content: m.content }));

            messageHistory.push({ role: 'user', content: messageText });

            let response;

            // Try online API first
            if (isOnline) {
                try {
                    response = await aiFirstAidAPI.chat(messageHistory, sessionId, 'en');
                } catch (error) {
                    console.warn('Online API failed, trying offline cache:', error);
                    // Fallback to offline cache
                    response = await getOfflineResponse(messageText);
                }
            } else {
                // Use offline cache directly
                response = await getOfflineResponse(messageText);
            }

            const assistantMessage = {
                role: 'assistant',
                content: response.data.message,
                urgencyScore: response.data.urgencyScore,
                confidenceScore: response.data.confidenceScore,
                timestamp: Date.now(),
                offline: response.data.offline || false,
                sources: response.data.sources,
                followUpQuestions: response.data.followUpQuestions
            };

            setMessages(prev => [...prev, assistantMessage]);
        } catch (error) {
            console.error('Error sending message:', error);
            setMessages(prev => [...prev, {
                role: 'assistant',
                content: '⚠️ I encountered an error. For life-threatening emergencies, call 911/108 immediately.\n\nPlease try rephrasing your question or use the quick action buttons below.',
                timestamp: Date.now(),
                error: true,
                urgencyScore: 8
            }]);
        } finally {
            setLoading(false);
        }
    };

    const getOfflineResponse = async (messageText) => {
        // Try to match common emergency scenarios
        const emergencyTypes = ['choking', 'bleeding', 'cpr', 'burns', 'fracture', 'heart_attack', 'stroke'];
        const matchedType = emergencyTypes.find(type =>
            messageText.toLowerCase().includes(type.replace('_', ' '))
        );

        if (matchedType) {
            return await offlineCacheManager.getResponseWithFallback(matchedType, 'en');
        }

        // Generic offline response
        return {
            data: {
                message: "I'm currently offline and couldn't find a cached response for this specific scenario.\n\n⚠️ For emergencies:\n• Call 911/108 immediately\n• Stay calm and assess the situation\n• Provide basic first aid if trained\n\nTry using the quick action buttons for common emergencies.",
                urgencyScore: 7,
                offline: true,
                confidenceScore: 0.5
            }
        };
    };

    const handleVoiceInput = () => {
        if (!('webkitSpeechRecognition' in window)) {
            alert('Voice input is not supported in your browser');
            return;
        }

        const recognition = new webkitSpeechRecognition();
        recognition.lang = 'en-US';
        recognition.continuous = false;

        recognition.onstart = () => setIsRecording(true);
        recognition.onresult = (event) => {
            const transcript = event.results[0][0].transcript;
            setInput(transcript);
            setIsRecording(false);
        };
        recognition.onerror = () => setIsRecording(false);
        recognition.onend = () => setIsRecording(false);

        recognition.start();
    };

    const handleQuickAction = async (emergencyType) => {
        const userMessage = {
            role: 'user',
            content: `How do I help someone who is ${emergencyType}?`,
            timestamp: Date.now()
        };

        setMessages(prev => [...prev, userMessage]);
        setLoading(true);

        try {
            // Use offline-capable endpoint for quick actions
            const response = await aiFirstAidAPI.getOfflineGuidance(emergencyType.toLowerCase(), 'en');

            const assistantMessage = {
                role: 'assistant',
                content: response.data.message,
                urgencyScore: response.data.urgencyScore,
                confidenceScore: response.data.confidenceScore,
                timestamp: Date.now(),
                offline: response.data.offline || false
            };

            setMessages(prev => [...prev, assistantMessage]);
        } catch (error) {
            console.error('Error with quick action:', error);
            // Fallback to offline cache
            try {
                const cachedResponse = await offlineCacheManager.getResponseWithFallback(emergencyType.toLowerCase(), 'en');
                setMessages(prev => [...prev, {
                    role: 'assistant',
                    content: cachedResponse.message,
                    urgencyScore: cachedResponse.urgencyScore,
                    timestamp: Date.now(),
                    offline: true
                }]);
            } catch (cacheError) {
                setMessages(prev => [...prev, {
                    role: 'assistant',
                    content: '⚠️ Unable to retrieve guidance. Call emergency services immediately.',
                    timestamp: Date.now(),
                    urgencyScore: 10,
                    error: true
                }]);
            }
        } finally {
            setLoading(false);
        }
    };

    const getUrgencyColor = (score) => {
        if (score >= 9) return 'border-red-600 bg-red-50';
        if (score >= 7) return 'border-orange-500 bg-orange-50';
        if (score >= 5) return 'border-yellow-500 bg-yellow-50';
        return 'bg-gray-100';
    };

    return (
        <div className="flex flex-col h-full bg-white rounded-lg shadow-lg">
            {/* Header */}
            <div className="flex items-center justify-between p-4 border-b bg-gradient-to-r from-blue-500 to-blue-600 text-white rounded-t-lg">
                <div className="flex items-center gap-2">
                    <AlertCircle className="w-6 h-6" />
                    <h2 className="text-xl font-bold">AI First-Aid Assistant</h2>
                </div>
                <div className="flex items-center gap-2">
                    {isOnline ? (
                        <div className="flex items-center gap-1 bg-green-500 px-2 py-1 rounded-full text-xs">
                            <Wifi className="w-3 h-3" />
                            <span>Online</span>
                        </div>
                    ) : (
                        <div className="flex items-center gap-1 bg-orange-500 px-2 py-1 rounded-full text-xs">
                            <WifiOff className="w-3 h-3" />
                            <span>Offline Mode</span>
                        </div>
                    )}
                </div>
            </div>

            {/* Quick Actions */}
            <div className="flex gap-2 p-3 bg-gray-50 border-b overflow-x-auto">
                {['choking', 'bleeding', 'CPR', 'burns', 'fracture', 'heart_attack', 'stroke'].map((type) => (
                    <button
                        key={type}
                        onClick={() => handleQuickAction(type)}
                        disabled={loading}
                        className="px-3 py-1 bg-blue-100 text-blue-700 rounded-full text-sm whitespace-nowrap hover:bg-blue-200 transition disabled:opacity-50"
                    >
                        {type.replace('_', ' ').charAt(0).toUpperCase() + type.replace('_', ' ').slice(1)}
                    </button>
                ))}
            </div>

            {/* Messages */}
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
                {messages.map((message, index) => (
                    <div
                        key={index}
                        className={`flex ${message.role === 'user' ? 'justify-end' : 'justify-start'}`}
                    >
                        <div
                            className={`max-w-[85%] rounded-lg p-3 ${message.role === 'user'
                                    ? 'bg-blue-500 text-white'
                                    : message.urgencyScore >= 8
                                        ? `border-2 ${getUrgencyColor(message.urgencyScore)} text-gray-800`
                                        : 'bg-gray-100 text-gray-800'
                                }`}
                        >
                            {/* Urgency Alert */}
                            {message.urgencyScore >= 8 && (
                                <div className="flex items-center gap-2 mb-2 text-red-600 font-bold">
                                    <AlertCircle className="w-5 h-5" />
                                    <span>URGENT - Act Immediately!</span>
                                </div>
                            )}

                            {/* Message Content */}
                            <p className="whitespace-pre-wrap">{message.content}</p>

                            {/* Metadata */}
                            <div className="flex items-center gap-2 mt-2 text-xs opacity-70">
                                <span>{new Date(message.timestamp).toLocaleTimeString()}</span>

                                {message.offline && (
                                    <span className="flex items-center gap-1 bg-orange-100 text-orange-700 px-2 py-0.5 rounded">
                                        <WifiOff className="w-3 h-3" />
                                        Cached
                                    </span>
                                )}

                                {message.confidenceScore !== undefined && message.role === 'assistant' && (
                                    <span className="flex items-center gap-1 bg-blue-100 text-blue-700 px-2 py-0.5 rounded">
                                        <Brain className="w-3 h-3" />
                                        {Math.round(message.confidenceScore * 100)}%
                                    </span>
                                )}

                                {message.urgencyScore !== undefined && message.role === 'assistant' && (
                                    <span className="flex items-center gap-1 bg-purple-100 text-purple-700 px-2 py-0.5 rounded">
                                        <TrendingUp className="w-3 h-3" />
                                        {message.urgencyScore}/10
                                    </span>
                                )}
                            </div>

                            {/* Follow-up Questions */}
                            {message.followUpQuestions && message.followUpQuestions.length > 0 && (
                                <div className="mt-3 pt-3 border-t border-gray-300">
                                    <p className="text-xs font-semibold mb-2">Follow-up questions:</p>
                                    <div className="space-y-1">
                                        {message.followUpQuestions.map((question, qIndex) => (
                                            <button
                                                key={qIndex}
                                                onClick={() => sendMessage(question)}
                                                className="block w-full text-left text-xs bg-white bg-opacity-50 hover:bg-opacity-100 px-2 py-1 rounded transition"
                                            >
                                                • {question}
                                            </button>
                                        ))}
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                ))}

                {loading && (
                    <div className="flex justify-start">
                        <div className="bg-gray-100 rounded-lg p-3">
                            <div className="flex gap-1">
                                <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce"></div>
                                <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" style={{ animationDelay: '0.1s' }}></div>
                                <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" style={{ animationDelay: '0.2s' }}></div>
                            </div>
                        </div>
                    </div>
                )}
                <div ref={messagesEndRef} />
            </div>

            {/* Input */}
            <div className="p-4 border-t bg-gray-50">
                <div className="flex gap-2">
                    <button
                        onClick={handleVoiceInput}
                        disabled={isRecording || loading}
                        className={`p-3 rounded-lg transition ${isRecording
                                ? 'bg-red-500 text-white animate-pulse'
                                : 'bg-gray-200 text-gray-700 hover:bg-gray-300'
                            } disabled:opacity-50`}
                        title="Voice input"
                    >
                        <Mic className="w-5 h-5" />
                    </button>
                    <input
                        type="text"
                        value={input}
                        onChange={(e) => setInput(e.target.value)}
                        onKeyPress={(e) => e.key === 'Enter' && !loading && sendMessage(input)}
                        placeholder="Describe the emergency..."
                        className="flex-1 px-4 py-3 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                        disabled={loading}
                    />
                    <button
                        onClick={() => sendMessage(input)}
                        disabled={loading || !input.trim()}
                        className="px-6 py-3 bg-blue-500 text-white rounded-lg hover:bg-blue-600 transition disabled:opacity-50"
                    >
                        <Send className="w-5 h-5" />
                    </button>
                </div>
                <p className="text-xs text-gray-500 mt-2 text-center">
                    Powered by AI • Not a replacement for professional medical advice • Session: {sessionId.slice(-8)}
                </p>
            </div>
        </div>
    );
}

export default AIFirstAidChat;
