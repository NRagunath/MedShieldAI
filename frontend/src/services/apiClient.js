import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

const apiClient = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
});

// Request interceptor for adding auth token
apiClient.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('authToken');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

// Response interceptor for error handling
apiClient.interceptors.response.use(
    (response) => response,
    (error) => {
        if (error.response?.status === 401) {
            // Handle unauthorized
            localStorage.removeItem('authToken');
            window.location.href = '/login';
        }
        return Promise.reject(error);
    }
);

// AI First-Aid API
export const aiFirstAidAPI = {
    // Send chat message
    chat: async (messages, sessionId = null, language = 'en') => {
        return apiClient.post('/api/firstaid/chat', {
            messages,
            sessionId,
            language,
            detailLevel: 'DETAILED',
        });
    },

    // Get cached guidance for common emergencies
    getCachedGuidance: async (emergencyType) => {
        return apiClient.get(`/api/firstaid/cached/${emergencyType}`);
    },

    // Get offline-capable guidance
    getOfflineGuidance: async (emergencyType, language = 'en') => {
        return apiClient.get(`/api/firstaid/offline/${emergencyType}`, {
            params: { language },
        });
    },

    // Get cache statistics
    getCacheStats: async () => {
        return apiClient.get('/api/firstaid/cache/stats');
    },

    // Invalidate cache
    invalidateCache: async (emergencyType, language = 'en') => {
        return apiClient.delete(`/api/firstaid/cache/${emergencyType}`, {
            params: { language },
        });
    },
};

// Triage API
export const triageAPI = {
    // Assess symptoms
    assessSymptoms: async (symptoms, vitalSigns = null, chiefComplaint = null) => {
        return apiClient.post('/api/triage/assess', {
            symptoms,
            vitalSigns,
            chiefComplaint,
        });
    },

    // Get triage history
    getHistory: async () => {
        return apiClient.get('/api/triage/history');
    },
};

// Medical Kit API
export const medicalKitAPI = {
    // Analyze medical kit
    analyzeKit: async (items, locationType, familySize, specialConditions = []) => {
        return apiClient.post('/api/medical-kit/analyze', {
            items,
            locationType,
            familySize,
            specialConditions,
        });
    },

    // Get user's medical kit
    getUserKit: async () => {
        return apiClient.get('/api/medical-kit/user');
    },

    // Get standard recommendations
    getRecommendations: async (locationType = 'SUBURBAN', familySize = 4) => {
        return apiClient.get('/api/medical-kit/recommendations', {
            params: { locationType, familySize },
        });
    },
};

export default apiClient;
