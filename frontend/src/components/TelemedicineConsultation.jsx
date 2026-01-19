import { useState, useEffect } from 'react';
import { Video, Phone, MessageSquare, X, Mic, MicOff, VideoOff, Upload, FileText } from 'lucide-react';
import apiClient from '../services/apiClient';
import VideoCallRoom from './VideoCallRoom';
import FileUpload from './FileUpload';
import VoiceCallButton from './VoiceCallButton';

function TelemedicineConsultation({ appointmentId, onClose }) {
    const [appointment, setAppointment] = useState(null);
    const [messages, setMessages] = useState([]);
    const [messageInput, setMessageInput] = useState('');
    const [isMuted, setIsMuted] = useState(false);
    const [isVideoOff, setIsVideoOff] = useState(false);
    const [activeTab, setActiveTab] = useState('video');
    const [showVideoCall, setShowVideoCall] = useState(false);
    const [videoSession, setVideoSession] = useState(null);
    const [showFileUpload, setShowFileUpload] = useState(false);

    useEffect(() => {
        fetchAppointment();
    }, [appointmentId]);

    const fetchAppointment = async () => {
        try {
            const response = await apiClient.get(`/api/appointments/${appointmentId}`);
            setAppointment(response.data);
        } catch (error) {
            console.error('Error fetching appointment:', error);
        }
    };

    const sendMessage = () => {
        if (!messageInput.trim()) return;

        const newMessage = {
            sender: 'You',
            content: messageInput,
            timestamp: new Date().toLocaleTimeString()
        };

        setMessages([...messages, newMessage]);
        setMessageInput('');
    };

    const startVideoCall = async () => {
        try {
            const response = await apiClient.post('/api/video/sessions', {
                appointmentId: appointmentId
            });
            setVideoSession(response.data.session);
            setShowVideoCall(true);
        } catch (error) {
            console.error('Error starting video call:', error);
        }
    };

    const endConsultation = async () => {
        try {
            if (videoSession) {
                await apiClient.put(`/api/video/sessions/${videoSession.id}/end`);
            }
            await apiClient.put(`/api/appointments/${appointmentId}/status?status=COMPLETED`);
            onClose();
        } catch (error) {
            console.error('Error ending consultation:', error);
        }
    };

    const handleFileUploadComplete = (files) => {
        console.log('Files uploaded:', files);
        setShowFileUpload(false);
    };

    if (!appointment) {
        return (
            <div className="flex items-center justify-center h-full">
                <div className="text-center">
                    <div className="w-12 h-12 border-4 border-blue-500 border-t-transparent rounded-full animate-spin mx-auto mb-4"></div>
                    <p>Loading consultation...</p>
                </div>
            </div>
        );
    }

    return (
        <div className="h-screen flex flex-col bg-gray-900">
            {/* Header */}
            <div className="bg-gray-800 p-4 flex items-center justify-between">
                <div className="text-white">
                    <h2 className="text-xl font-bold">
                        {appointment.consultationType === 'VIDEO' ? 'Video' : 'Voice'} Consultation
                    </h2>
                    <p className="text-sm text-gray-400">
                        with Dr. {appointment.doctorName}
                    </p>
                </div>
                <button
                    onClick={onClose}
                    className="p-2 text-gray-400 hover:text-white transition"
                >
                    <X className="w-6 h-6" />
                </button>
            </div>

            {/* Main Content */}
            <div className="flex-1 flex">
                {/* Video/Voice Area */}
                <div className="flex-1 bg-black relative">
                    {activeTab === 'video' && (
                        <div className="h-full flex items-center justify-center">
                            {/* Placeholder for video stream */}
                            <div className="w-full h-full bg-gray-800 flex items-center justify-center">
                                <div className="text-center text-white">
                                    <Video className="w-24 h-24 mx-auto mb-4 text-gray-600" />
                                    <p className="text-xl">Video Call Active</p>
                                    <button
                                        onClick={startVideoCall}
                                        className="mt-4 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
                                    >
                                        Start Video Call
                                    </button>
                                    <div className="mt-4">
                                        <VoiceCallButton
                                            phoneNumber={appointment.doctorPhone}
                                            message="Calling for telemedicine consultation"
                                        />
                                    </div>
                                </div>
                            </div>

                            {/* Controls */}
                            <div className="absolute bottom-8 left-1/2 transform -translate-x-1/2 flex gap-4">
                                <button
                                    onClick={() => setIsMuted(!isMuted)}
                                    className={`p-4 rounded-full transition ${isMuted ? 'bg-red-600' : 'bg-gray-700 hover:bg-gray-600'
                                        }`}
                                >
                                    {isMuted ? (
                                        <MicOff className="w-6 h-6 text-white" />
                                    ) : (
                                        <Mic className="w-6 h-6 text-white" />
                                    )}
                                </button>

                                <button
                                    onClick={() => setIsVideoOff(!isVideoOff)}
                                    className={`p-4 rounded-full transition ${isVideoOff ? 'bg-red-600' : 'bg-gray-700 hover:bg-gray-600'
                                        }`}
                                >
                                    {isVideoOff ? (
                                        <VideoOff className="w-6 h-6 text-white" />
                                    ) : (
                                        <Video className="w-6 h-6 text-white" />
                                    )}
                                </button>

                                <button
                                    onClick={endConsultation}
                                    className="px-6 py-4 bg-red-600 text-white rounded-full hover:bg-red-700 transition font-semibold"
                                >
                                    End Call
                                </button>
                            </div>
                        </div>
                    )}

                    {activeTab === 'chat' && (
                        <div className="h-full flex flex-col bg-white">
                            {/* Messages */}
                            <div className="flex-1 overflow-y-auto p-4 space-y-3">
                                {messages.map((msg, index) => (
                                    <div key={index} className="bg-gray-100 rounded-lg p-3">
                                        <p className="font-semibold text-sm text-gray-600">{msg.sender}</p>
                                        <p className="text-gray-800">{msg.content}</p>
                                        <p className="text-xs text-gray-500 mt-1">{msg.timestamp}</p>
                                    </div>
                                ))}
                            </div>

                            {/* Input */}
                            <div className="p-4 border-t">
                                <div className="flex gap-2">
                                    <input
                                        type="text"
                                        value={messageInput}
                                        onChange={(e) => setMessageInput(e.target.value)}
                                        onKeyPress={(e) => e.key === 'Enter' && sendMessage()}
                                        placeholder="Type a message..."
                                        className="flex-1 px-4 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                                    />
                                    <button
                                        onClick={sendMessage}
                                        className="px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
                                    >
                                        Send
                                    </button>
                                </div>
                            </div>
                        </div>
                    )}
                </div>

                {/* Sidebar */}
                <div className="w-80 bg-white border-l flex flex-col">
                    {/* Tabs */}
                    <div className="flex border-b">
                        <button
                            onClick={() => setActiveTab('video')}
                            className={`flex-1 py-3 ${activeTab === 'video'
                                ? 'border-b-2 border-blue-600 text-blue-600'
                                : 'text-gray-600'
                                }`}
                        >
                            <Video className="w-5 h-5 mx-auto" />
                        </button>
                        <button
                            onClick={() => setActiveTab('chat')}
                            className={`flex-1 py-3 ${activeTab === 'chat'
                                ? 'border-b-2 border-blue-600 text-blue-600'
                                : 'text-gray-600'
                                }`}
                        >
                            <MessageSquare className="w-5 h-5 mx-auto" />
                        </button>
                    </div>

                    {/* Patient Info */}
                    <div className="p-4 border-b">
                        <h3 className="font-bold mb-2">Patient Information</h3>
                        <div className="space-y-2 text-sm">
                            <div>
                                <span className="text-gray-600">Name:</span>
                                <span className="ml-2 font-medium">{appointment.patientName}</span>
                            </div>
                            <div>
                                <span className="text-gray-600">Chief Complaint:</span>
                                <span className="ml-2">{appointment.chiefComplaint || 'N/A'}</span>
                            </div>
                            <div>
                                <span className="text-gray-600">Scheduled:</span>
                                <span className="ml-2">
                                    {new Date(appointment.scheduledTime).toLocaleString()}
                                </span>
                            </div>
                        </div>
                    </div>

                    {/* File Upload */}
                    <div className="p-4 border-b">
                        <h3 className="font-bold mb-2 flex items-center gap-2">
                            <FileText className="w-5 h-5" />
                            Medical Records
                        </h3>
                        <button
                            onClick={() => setShowFileUpload(!showFileUpload)}
                            className="w-full px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition flex items-center justify-center gap-2"
                        >
                            <Upload className="w-4 h-4" />
                            Upload Files
                        </button>
                    </div>

                    {/* Notes */}
                    <div className="flex-1 p-4">
                        <h3 className="font-bold mb-2">Consultation Notes</h3>
                        <textarea
                            className="w-full h-32 p-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                            placeholder="Add notes..."
                        ></textarea>
                    </div>
                </div>
            </div>

            {/* Video Call Modal */}
            {showVideoCall && videoSession && (
                <VideoCallRoom
                    roomName={videoSession.roomName}
                    user={{ name: appointment.patientName }}
                    onClose={() => setShowVideoCall(false)}
                    onError={(error) => console.error('Video call error:', error)}
                />
            )}

            {/* File Upload Modal */}
            {showFileUpload && (
                <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
                    <div className="bg-white rounded-lg p-6 max-w-2xl w-full max-h-[80vh] overflow-y-auto">
                        <div className="flex items-center justify-between mb-4">
                            <h2 className="text-xl font-bold">Upload Medical Records</h2>
                            <button
                                onClick={() => setShowFileUpload(false)}
                                className="p-2 hover:bg-gray-100 rounded-lg transition"
                            >
                                <X className="w-5 h-5" />
                            </button>
                        </div>
                        <FileUpload
                            userId={appointment.patientId}
                            category="consultation"
                            onUploadComplete={handleFileUploadComplete}
                            onError={(error) => console.error('Upload error:', error)}
                        />
                    </div>
                </div>
            )}
        </div>
    );
}

export default TelemedicineConsultation;
