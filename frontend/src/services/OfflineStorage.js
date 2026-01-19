import Dexie from 'dexie';

class OfflineStorage extends Dexie {
    constructor() {
        super('MedShieldAI_DB');

        this.version(1).stores({
            users: '++id, &email, role',
            appointments: '++id, patientId, doctorId, status, scheduledTime',
            emergency_cases: '++id, userId, status, [status+userId]',
            medical_resources: '++id, type, [type+location]',
            sync_queue: '++id, entityType, entityId, operation, [entityType+entityId], created_at'
        });

        this.users = this.table('users');
        this.appointments = this.table('appointments');
        this.emergency_cases = this.table('emergency_cases');
        this.medical_resources = this.table('medical_resources');
        this.sync_queue = this.table('sync_queue');
    }

    async addToSyncQueue(entityType, entityId, operation, data) {
        return this.sync_queue.add({
            entityType,
            entityId,
            operation,
            data,
            created_at: new Date().toISOString()
        });
    }

    async getPendingSyncItems() {
        return this.sync_queue.toArray();
    }

    async clearSyncItem(id) {
        return this.sync_queue.delete(id);
    }
}

const offlineStorage = new OfflineStorage();
export default offlineStorage;
