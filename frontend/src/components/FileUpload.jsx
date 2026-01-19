import React, { useState, useCallback } from 'react';
import { Upload, X, File, Image, FileText, CheckCircle, AlertCircle, Loader } from 'lucide-react';
import { uploadFile, isFirebaseConfigured } from '../services/firebaseConfig';
import apiClient from '../services/apiClient';

const FileUpload = ({ userId, category = 'general', onUploadComplete, onError }) => {
    const [selectedFiles, setSelectedFiles] = useState([]);
    const [uploading, setUploading] = useState(false);
    const [uploadProgress, setUploadProgress] = useState({});
    const [uploadedFiles, setUploadedFiles] = useState([]);
    const [dragActive, setDragActive] = useState(false);

    const handleDrag = useCallback((e) => {
        e.preventDefault();
        e.stopPropagation();
        if (e.type === 'dragenter' || e.type === 'dragover') {
            setDragActive(true);
        } else if (e.type === 'dragleave') {
            setDragActive(false);
        }
    }, []);

    const handleDrop = useCallback((e) => {
        e.preventDefault();
        e.stopPropagation();
        setDragActive(false);

        if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
            const files = Array.from(e.dataTransfer.files);
            setSelectedFiles(prev => [...prev, ...files]);
        }
    }, []);

    const handleFileSelect = (e) => {
        if (e.target.files && e.target.files.length > 0) {
            const files = Array.from(e.target.files);
            setSelectedFiles(prev => [...prev, ...files]);
        }
    };

    const removeFile = (index) => {
        setSelectedFiles(prev => prev.filter((_, i) => i !== index));
    };

    const uploadFiles = async () => {
        if (!isFirebaseConfigured()) {
            if (onError) {
                onError(new Error('Firebase is not configured. Please add Firebase credentials.'));
            }
            return;
        }

        setUploading(true);

        try {
            for (let i = 0; i < selectedFiles.length; i++) {
                const file = selectedFiles[i];

                // Upload to Firebase
                const result = await uploadFile(
                    file,
                    userId,
                    category,
                    (progress) => {
                        setUploadProgress(prev => ({
                            ...prev,
                            [file.name]: progress.progress
                        }));
                    }
                );

                // Save metadata to backend
                try {
                    const response = await apiClient.post('/api/files/upload', {
                        fileName: result.fileName,
                        fileUrl: result.downloadURL,
                        filePath: result.filePath,
                        fileType: result.type,
                        category: category,
                        size: result.size
                    });

                    setUploadedFiles(prev => [...prev, response.data]);
                } catch (error) {
                    console.error('Failed to save file metadata:', error);
                }
            }

            // Clear selected files
            setSelectedFiles([]);
            setUploadProgress({});

            if (onUploadComplete) {
                onUploadComplete(uploadedFiles);
            }
        } catch (error) {
            console.error('Upload failed:', error);
            if (onError) {
                onError(error);
            }
        } finally {
            setUploading(false);
        }
    };

    const getFileIcon = (file) => {
        if (file.type.startsWith('image/')) {
            return <Image className="w-8 h-8 text-blue-500" />;
        } else if (file.type === 'application/pdf') {
            return <FileText className="w-8 h-8 text-red-500" />;
        } else {
            return <File className="w-8 h-8 text-gray-500" />;
        }
    };

    const formatFileSize = (bytes) => {
        if (bytes === 0) return '0 Bytes';
        const k = 1024;
        const sizes = ['Bytes', 'KB', 'MB', 'GB'];
        const i = Math.floor(Math.log(bytes) / Math.log(k));
        return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i];
    };

    if (!isFirebaseConfigured()) {
        return (
            <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4">
                <div className="flex items-start gap-3">
                    <AlertCircle className="w-5 h-5 text-yellow-600 mt-0.5" />
                    <div>
                        <h3 className="font-semibold text-yellow-900">Firebase Not Configured</h3>
                        <p className="text-sm text-yellow-700 mt-1">
                            File upload is disabled. Please configure Firebase in your environment variables.
                        </p>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="space-y-4">
            {/* Drop Zone */}
            <div
                onDragEnter={handleDrag}
                onDragLeave={handleDrag}
                onDragOver={handleDrag}
                onDrop={handleDrop}
                className={`border-2 border-dashed rounded-lg p-8 text-center transition-colors ${dragActive
                        ? 'border-blue-500 bg-blue-50'
                        : 'border-gray-300 hover:border-gray-400'
                    }`}
            >
                <Upload className={`w-12 h-12 mx-auto mb-4 ${dragActive ? 'text-blue-500' : 'text-gray-400'}`} />
                <p className="text-lg font-medium text-gray-700 mb-2">
                    {dragActive ? 'Drop files here' : 'Drag and drop files here'}
                </p>
                <p className="text-sm text-gray-500 mb-4">or</p>
                <label className="inline-block">
                    <input
                        type="file"
                        multiple
                        onChange={handleFileSelect}
                        className="hidden"
                        accept="image/*,.pdf,.doc,.docx"
                    />
                    <span className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 cursor-pointer transition-colors">
                        Browse Files
                    </span>
                </label>
                <p className="text-xs text-gray-500 mt-4">
                    Supported: Images, PDF, DOC, DOCX (Max 10MB)
                </p>
            </div>

            {/* Selected Files */}
            {selectedFiles.length > 0 && (
                <div className="space-y-2">
                    <h3 className="font-semibold text-gray-900">Selected Files ({selectedFiles.length})</h3>
                    <div className="space-y-2">
                        {selectedFiles.map((file, index) => (
                            <div key={index} className="flex items-center gap-3 p-3 bg-gray-50 rounded-lg">
                                {getFileIcon(file)}
                                <div className="flex-1 min-w-0">
                                    <p className="font-medium text-gray-900 truncate">{file.name}</p>
                                    <p className="text-sm text-gray-500">{formatFileSize(file.size)}</p>
                                    {uploadProgress[file.name] !== undefined && (
                                        <div className="mt-2">
                                            <div className="w-full bg-gray-200 rounded-full h-2">
                                                <div
                                                    className="bg-blue-600 h-2 rounded-full transition-all"
                                                    style={{ width: `${uploadProgress[file.name]}%` }}
                                                />
                                            </div>
                                            <p className="text-xs text-gray-600 mt-1">
                                                {Math.round(uploadProgress[file.name])}%
                                            </p>
                                        </div>
                                    )}
                                </div>
                                {!uploading && (
                                    <button
                                        onClick={() => removeFile(index)}
                                        className="p-2 hover:bg-gray-200 rounded-lg transition-colors"
                                    >
                                        <X className="w-5 h-5 text-gray-600" />
                                    </button>
                                )}
                                {uploadProgress[file.name] === 100 && (
                                    <CheckCircle className="w-5 h-5 text-green-500" />
                                )}
                            </div>
                        ))}
                    </div>

                    <button
                        onClick={uploadFiles}
                        disabled={uploading}
                        className="w-full px-4 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:bg-gray-400 disabled:cursor-not-allowed transition-colors flex items-center justify-center gap-2"
                    >
                        {uploading ? (
                            <>
                                <Loader className="w-5 h-5 animate-spin" />
                                Uploading...
                            </>
                        ) : (
                            <>
                                <Upload className="w-5 h-5" />
                                Upload {selectedFiles.length} File{selectedFiles.length !== 1 ? 's' : ''}
                            </>
                        )}
                    </button>
                </div>
            )}

            {/* Uploaded Files */}
            {uploadedFiles.length > 0 && (
                <div className="space-y-2">
                    <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                        <CheckCircle className="w-5 h-5 text-green-500" />
                        Successfully Uploaded ({uploadedFiles.length})
                    </h3>
                    <div className="space-y-2">
                        {uploadedFiles.map((file, index) => (
                            <div key={index} className="flex items-center gap-3 p-3 bg-green-50 border border-green-200 rounded-lg">
                                <CheckCircle className="w-5 h-5 text-green-600" />
                                <div className="flex-1">
                                    <p className="font-medium text-gray-900">{file.fileName}</p>
                                    <p className="text-sm text-gray-600">{formatFileSize(file.size)}</p>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            )}
        </div>
    );
};

export default FileUpload;
