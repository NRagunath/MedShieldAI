import offlineStorage from './OfflineStorage';
import axios from 'axios';

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

class SyncService {
    constructor() {
        this.isSyncing = false;
        // Check for online status periodically or listen to events
        window.addEventListener('online', () => this.syncPendingChanges());
    }

    async syncPendingChanges() {
        if (this.isSyncing || !navigator.onLine) return;

        this.isSyncing = true;
        console.log('Starting sync...');

        try {
            const pendingItems = await offlineStorage.getPendingSyncItems();

            if (pendingItems.length === 0) {
                this.isSyncing = false;
                return;
            }

            // Transform pending items to SyncRequest format
            const syncRequests = pendingItems.map(item => ({
                userId: item.data.userId || '00000000-0000-0000-0000-000000000000', // Should get from auth context
                deviceId: localStorage.getItem('deviceId') || 'web-client',
                entityType: item.entityType,
                entityId: item.entityId,
                operation: item.operation,
                data: item.data,
                version: item.data.version || 1,
                clientTimestamp: item.created_at
            }));

            // Push to backend
            const response = await axios.post(`${API_URL}/api/sync/push`, syncRequests);

            if (response.status === 200) {
                // Clear successfully synced items
                // In a robust app, we'd check response for individual success/failures
                const idsToDelete = pendingItems.map(i => i.id);
                await offlineStorage.sync_queue.bulkDelete(idsToDelete);
                console.log('Sync successful');
            }

        } catch (error) {
            console.error('Sync failed:', error);
        } finally {
            this.isSyncing = false;
        }
    }

    async pullChanges(userId, lastSyncTime) {
        if (!navigator.onLine) return;

        try {
            const response = await axios.get(`${API_URL}/api/sync/pull`, {
                params: { userId, lastSyncTime }
            });

            const changes = response.data;

            // Apply changes to local IndexedDB
            await offlineStorage.transaction('rw',
                [offlineStorage.users, offlineStorage.appointments, offlineStorage.emergency_cases],
                async () => {
                    for (const change of changes) {
                        const table = offlineStorage.table(change.entityType.toLowerCase() + 's'); // Simple pluralization
                        if (table) {
                            if (change.operation === 'DELETE') {
                                // await table.delete(change.entityId); // Dexie uses PK
                                // If PK is GUID string, we can use it. But we defined ++id (auto-inc).
                                // Ideally local DB should use UUID as PK to match server.
                                // For now, we query by entityId if PK is different
                            } else {
                                // await table.put(change.entityData);
                            }
                        }
                    }
                }
            );

            return new Date().toISOString(); // New lastSyncTime

        } catch (error) {
            console.error('Pull sync failed:', error);
        }
    }
}

const syncService = new SyncService();
export default syncService;
