import { initializeApp } from 'firebase/app';
import { getStorage, ref, uploadBytesResumable, getDownloadURL, deleteObject, listAll } from 'firebase/storage';

// Firebase configuration from environment variables
const firebaseConfig = {
    apiKey: import.meta.env.VITE_FIREBASE_API_KEY || '',
    authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || '',
    projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || '',
    storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || '',
    messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '',
    appId: import.meta.env.VITE_FIREBASE_APP_ID || ''
};

// Initialize Firebase
let app = null;
let storage = null;

try {
    if (firebaseConfig.apiKey) {
        app = initializeApp(firebaseConfig);
        storage = getStorage(app);
    } else {
        console.warn('Firebase not configured - file storage will be disabled');
    }
} catch (error) {
    console.error('Error initializing Firebase:', error);
}

/**
 * Upload file to Firebase Storage
 * @param {File} file - File to upload
 * @param {string} userId - User ID for organizing files
 * @param {string} category - File category (prescription, report, etc.)
 * @param {Function} onProgress - Progress callback
 * @returns {Promise<Object>} Upload result with download URL
 */
export const uploadFile = async (file, userId, category = 'general', onProgress) => {
    if (!storage) {
        throw new Error('Firebase Storage not initialized');
    }

    try {
        // Create storage reference
        const timestamp = Date.now();
        const fileName = `${timestamp}_${file.name}`;
        const filePath = `users/${userId}/${category}/${fileName}`;
        const storageRef = ref(storage, filePath);

        // Upload file
        const uploadTask = uploadBytesResumable(storageRef, file);

        return new Promise((resolve, reject) => {
            uploadTask.on(
                'state_changed',
                (snapshot) => {
                    const progress = (snapshot.bytesTransferred / snapshot.totalBytes) * 100;
                    if (onProgress) {
                        onProgress({
                            progress,
                            bytesTransferred: snapshot.bytesTransferred,
                            totalBytes: snapshot.totalBytes,
                            state: snapshot.state
                        });
                    }
                },
                (error) => {
                    console.error('Upload error:', error);
                    reject(error);
                },
                async () => {
                    // Upload completed successfully
                    const downloadURL = await getDownloadURL(uploadTask.snapshot.ref);
                    resolve({
                        success: true,
                        downloadURL,
                        filePath,
                        fileName,
                        size: file.size,
                        type: file.type
                    });
                }
            );
        });
    } catch (error) {
        console.error('Error uploading file:', error);
        throw error;
    }
};

/**
 * Delete file from Firebase Storage
 * @param {string} filePath - Path to file in storage
 */
export const deleteFile = async (filePath) => {
    if (!storage) {
        throw new Error('Firebase Storage not initialized');
    }

    try {
        const fileRef = ref(storage, filePath);
        await deleteObject(fileRef);
        return { success: true };
    } catch (error) {
        console.error('Error deleting file:', error);
        throw error;
    }
};

/**
 * List all files for a user
 * @param {string} userId - User ID
 * @param {string} category - Optional category filter
 */
export const listUserFiles = async (userId, category = null) => {
    if (!storage) {
        throw new Error('Firebase Storage not initialized');
    }

    try {
        const path = category ? `users/${userId}/${category}` : `users/${userId}`;
        const listRef = ref(storage, path);
        const result = await listAll(listRef);

        const files = await Promise.all(
            result.items.map(async (itemRef) => {
                const downloadURL = await getDownloadURL(itemRef);
                return {
                    name: itemRef.name,
                    fullPath: itemRef.fullPath,
                    downloadURL
                };
            })
        );

        return files;
    } catch (error) {
        console.error('Error listing files:', error);
        throw error;
    }
};

/**
 * Get download URL for a file
 * @param {string} filePath - Path to file in storage
 */
export const getFileURL = async (filePath) => {
    if (!storage) {
        throw new Error('Firebase Storage not initialized');
    }

    try {
        const fileRef = ref(storage, filePath);
        return await getDownloadURL(fileRef);
    } catch (error) {
        console.error('Error getting file URL:', error);
        throw error;
    }
};

/**
 * Check if Firebase is configured
 */
export const isFirebaseConfigured = () => {
    return storage !== null;
};

export { storage };
