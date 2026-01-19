/**
 * Offline Cache Manager for AI responses
 * Uses IndexedDB for persistent offline storage
 */

const DB_NAME = 'MedShieldAI_OfflineCache';
const DB_VERSION = 1;
const STORE_NAME = 'aiResponses';

class OfflineCacheManager {
    constructor() {
        this.db = null;
        this.initDB();
    }

    /**
     * Initialize IndexedDB
     */
    async initDB() {
        return new Promise((resolve, reject) => {
            const request = indexedDB.open(DB_NAME, DB_VERSION);

            request.onerror = () => reject(request.error);
            request.onsuccess = () => {
                this.db = request.result;
                resolve(this.db);
            };

            request.onupgradeneeded = (event) => {
                const db = event.target.result;

                if (!db.objectStoreNames.contains(STORE_NAME)) {
                    const objectStore = db.createObjectStore(STORE_NAME, { keyPath: 'cacheKey' });
                    objectStore.createIndex('emergencyType', 'emergencyType', { unique: false });
                    objectStore.createIndex('timestamp', 'timestamp', { unique: false });
                }
            };
        });
    }

    /**
     * Cache a response
     */
    async cacheResponse(emergencyType, language, response) {
        await this.ensureDB();

        const cacheKey = `${emergencyType}:${language}`;
        const cacheEntry = {
            cacheKey,
            emergencyType,
            language,
            response,
            timestamp: Date.now()
        };

        return new Promise((resolve, reject) => {
            const transaction = this.db.transaction([STORE_NAME], 'readwrite');
            const objectStore = transaction.objectStore(STORE_NAME);
            const request = objectStore.put(cacheEntry);

            request.onsuccess = () => resolve(cacheEntry);
            request.onerror = () => reject(request.error);
        });
    }

    /**
     * Get cached response
     */
    async getCachedResponse(emergencyType, language) {
        await this.ensureDB();

        const cacheKey = `${emergencyType}:${language}`;

        return new Promise((resolve, reject) => {
            const transaction = this.db.transaction([STORE_NAME], 'readonly');
            const objectStore = transaction.objectStore(STORE_NAME);
            const request = objectStore.get(cacheKey);

            request.onsuccess = () => {
                const result = request.result;

                // Check if cache is fresh (less than 24 hours old)
                if (result && (Date.now() - result.timestamp) < 24 * 60 * 60 * 1000) {
                    resolve(result.response);
                } else {
                    resolve(null);
                }
            };
            request.onerror = () => reject(request.error);
        });
    }

    /**
     * Sync with backend cache
     */
    async syncWithBackend() {
        try {
            const commonScenarios = [
                'choking', 'bleeding', 'cpr', 'burns', 'fractures',
                'heart_attack', 'stroke', 'poisoning', 'allergic_reaction', 'seizure'
            ];

            for (const scenario of commonScenarios) {
                try {
                    const response = await fetch(`/api/firstaid/offline/${scenario}?language=en`);
                    if (response.ok) {
                        const data = await response.json();
                        await this.cacheResponse(scenario, 'en', data);
                    }
                } catch (error) {
                    console.warn(`Failed to sync scenario: ${scenario}`, error);
                }
            }

            console.log('Offline cache synced successfully');
        } catch (error) {
            console.error('Failed to sync offline cache:', error);
        }
    }

    /**
     * Get all cached scenarios
     */
    async getAllCached() {
        await this.ensureDB();

        return new Promise((resolve, reject) => {
            const transaction = this.db.transaction([STORE_NAME], 'readonly');
            const objectStore = transaction.objectStore(STORE_NAME);
            const request = objectStore.getAll();

            request.onsuccess = () => resolve(request.result);
            request.onerror = () => reject(request.error);
        });
    }

    /**
     * Clear old cache entries
     */
    async clearOldEntries(maxAgeMs = 7 * 24 * 60 * 60 * 1000) { // 7 days
        await this.ensureDB();

        const now = Date.now();
        const allEntries = await this.getAllCached();

        const transaction = this.db.transaction([STORE_NAME], 'readwrite');
        const objectStore = transaction.objectStore(STORE_NAME);

        for (const entry of allEntries) {
            if (now - entry.timestamp > maxAgeMs) {
                objectStore.delete(entry.cacheKey);
            }
        }

        return new Promise((resolve, reject) => {
            transaction.oncomplete = () => resolve();
            transaction.onerror = () => reject(transaction.error);
        });
    }

    /**
     * Ensure DB is initialized
     */
    async ensureDB() {
        if (!this.db) {
            await this.initDB();
        }
    }

    /**
     * Check if offline
     */
    isOffline() {
        return !navigator.onLine;
    }

    /**
     * Get response with offline fallback
     */
    async getResponseWithFallback(emergencyType, language = 'en') {
        // Try to get from cache first if offline
        if (this.isOffline()) {
            const cached = await this.getCachedResponse(emergencyType, language);
            if (cached) {
                return { ...cached, offline: true, fromCache: true };
            }
        }

        // Try to fetch from backend
        try {
            const response = await fetch(`/api/firstaid/offline/${emergencyType}?language=${language}`);
            if (response.ok) {
                const data = await response.json();

                // Cache the response
                await this.cacheResponse(emergencyType, language, data);

                return data;
            }
        } catch (error) {
            console.warn('Failed to fetch from backend, using cache:', error);
        }

        // Fallback to cache
        const cached = await this.getCachedResponse(emergencyType, language);
        if (cached) {
            return { ...cached, offline: true, fromCache: true };
        }

        // No cache available
        throw new Error('No cached response available and unable to reach server');
    }
}

// Create singleton instance
const offlineCacheManager = new OfflineCacheManager();

// Sync cache when online
if (navigator.onLine) {
    offlineCacheManager.syncWithBackend();
}

// Listen for online/offline events
window.addEventListener('online', () => {
    console.log('Back online - syncing cache');
    offlineCacheManager.syncWithBackend();
});

window.addEventListener('offline', () => {
    console.log('Gone offline - using cached responses');
});

export default offlineCacheManager;
