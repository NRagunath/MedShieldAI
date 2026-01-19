import React, { useState, useEffect, useRef } from 'react';
import { X, Mic, MicOff, Video, VideoOff, Monitor, MonitorOff, Phone, Users } from 'lucide-react';
import { JITSI_DOMAIN, JITSI_EVENTS, createJitsiConfig } from '../services/jitsiConfig';

const VideoCallRoom = ({ roomName, user, onClose, onError }) => {
    const [isAudioMuted, setIsAudioMuted] = useState(false);
    const [isVideoMuted, setIsVideoMuted] = useState(false);
    const [isScreenSharing, setIsScreenSharing] = useState(false);
    const [participants, setParticipants] = useState([]);
    const [isLoading, setIsLoading] = useState(true);
    const jitsiContainerRef = useRef(null);
    const jitsiApiRef = useRef(null);

    useEffect(() => {
        // Load Jitsi Meet External API
        const loadJitsiScript = () => {
            return new Promise((resolve, reject) => {
                if (window.JitsiMeetExternalAPI) {
                    resolve();
                    return;
                }

                const script = document.createElement('script');
                script.src = `https://${JITSI_DOMAIN}/external_api.js`;
                script.async = true;
                script.onload = resolve;
                script.onerror = reject;
                document.body.appendChild(script);
            });
        };

        const initializeJitsi = async () => {
            try {
                await loadJitsiScript();

                const config = createJitsiConfig(roomName, user);
                config.parentNode = jitsiContainerRef.current;

                // Initialize Jitsi API
                const api = new window.JitsiMeetExternalAPI(JITSI_DOMAIN, config);
                jitsiApiRef.current = api;

                // Event listeners
                api.addEventListener(JITSI_EVENTS.VIDEO_CONFERENCE_JOINED, () => {
                    setIsLoading(false);
                    console.log('Joined video conference');
                });

                api.addEventListener(JITSI_EVENTS.VIDEO_CONFERENCE_LEFT, () => {
                    console.log('Left video conference');
                    if (onClose) onClose();
                });

                api.addEventListener(JITSI_EVENTS.PARTICIPANT_JOINED, (event) => {
                    console.log('Participant joined:', event);
                    setParticipants(prev => [...prev, event.id]);
                });

                api.addEventListener(JITSI_EVENTS.PARTICIPANT_LEFT, (event) => {
                    console.log('Participant left:', event);
                    setParticipants(prev => prev.filter(id => id !== event.id));
                });

                api.addEventListener(JITSI_EVENTS.AUDIO_MUTE_STATUS_CHANGED, (event) => {
                    setIsAudioMuted(event.muted);
                });

                api.addEventListener(JITSI_EVENTS.VIDEO_MUTE_STATUS_CHANGED, (event) => {
                    setIsVideoMuted(event.muted);
                });

                api.addEventListener(JITSI_EVENTS.SCREEN_SHARING_STATUS_CHANGED, (event) => {
                    setIsScreenSharing(event.on);
                });

                api.addEventListener(JITSI_EVENTS.ERROR_OCCURRED, (error) => {
                    console.error('Jitsi error:', error);
                    if (onError) onError(error);
                });

                api.addEventListener(JITSI_EVENTS.READY_TO_CLOSE, () => {
                    if (onClose) onClose();
                });

            } catch (error) {
                console.error('Failed to initialize Jitsi:', error);
                setIsLoading(false);
                if (onError) onError(error);
            }
        };

        initializeJitsi();

        // Cleanup
        return () => {
            if (jitsiApiRef.current) {
                jitsiApiRef.current.dispose();
            }
        };
    }, [roomName, user, onClose, onError]);

    const toggleAudio = () => {
        if (jitsiApiRef.current) {
            jitsiApiRef.current.executeCommand('toggleAudio');
        }
    };

    const toggleVideo = () => {
        if (jitsiApiRef.current) {
            jitsiApiRef.current.executeCommand('toggleVideo');
        }
    };

    const toggleScreenShare = () => {
        if (jitsiApiRef.current) {
            jitsiApiRef.current.executeCommand('toggleShareScreen');
        }
    };

    const hangUp = () => {
        if (jitsiApiRef.current) {
            jitsiApiRef.current.executeCommand('hangup');
        }
    };

    return (
        <div className="fixed inset-0 bg-black z-50 flex flex-col">
            {/* Header */}
            <div className="bg-gray-900 text-white p-4 flex items-center justify-between">
                <div className="flex items-center gap-3">
                    <Video className="w-6 h-6 text-blue-400" />
                    <div>
                        <h2 className="font-semibold">Video Consultation</h2>
                        <p className="text-sm text-gray-400">Room: {roomName}</p>
                    </div>
                </div>
                <div className="flex items-center gap-4">
                    <div className="flex items-center gap-2 text-sm">
                        <Users className="w-4 h-4" />
                        <span>{participants.length + 1} participant{participants.length !== 0 ? 's' : ''}</span>
                    </div>
                    <button
                        onClick={onClose}
                        className="p-2 hover:bg-gray-800 rounded-lg transition-colors"
                        title="Close"
                    >
                        <X className="w-5 h-5" />
                    </button>
                </div>
            </div>

            {/* Video Container */}
            <div className="flex-1 relative">
                {isLoading && (
                    <div className="absolute inset-0 flex items-center justify-center bg-gray-900">
                        <div className="text-center">
                            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500 mx-auto mb-4"></div>
                            <p className="text-white">Connecting to video call...</p>
                        </div>
                    </div>
                )}
                <div ref={jitsiContainerRef} className="w-full h-full" />
            </div>

            {/* Controls */}
            <div className="bg-gray-900 p-4 flex items-center justify-center gap-4">
                <button
                    onClick={toggleAudio}
                    className={`p-4 rounded-full transition-colors ${isAudioMuted ? 'bg-red-600 hover:bg-red-700' : 'bg-gray-700 hover:bg-gray-600'
                        }`}
                    title={isAudioMuted ? 'Unmute' : 'Mute'}
                >
                    {isAudioMuted ? <MicOff className="w-6 h-6 text-white" /> : <Mic className="w-6 h-6 text-white" />}
                </button>

                <button
                    onClick={toggleVideo}
                    className={`p-4 rounded-full transition-colors ${isVideoMuted ? 'bg-red-600 hover:bg-red-700' : 'bg-gray-700 hover:bg-gray-600'
                        }`}
                    title={isVideoMuted ? 'Start Video' : 'Stop Video'}
                >
                    {isVideoMuted ? <VideoOff className="w-6 h-6 text-white" /> : <Video className="w-6 h-6 text-white" />}
                </button>

                <button
                    onClick={toggleScreenShare}
                    className={`p-4 rounded-full transition-colors ${isScreenSharing ? 'bg-blue-600 hover:bg-blue-700' : 'bg-gray-700 hover:bg-gray-600'
                        }`}
                    title={isScreenSharing ? 'Stop Sharing' : 'Share Screen'}
                >
                    {isScreenSharing ? <MonitorOff className="w-6 h-6 text-white" /> : <Monitor className="w-6 h-6 text-white" />}
                </button>

                <button
                    onClick={hangUp}
                    className="p-4 rounded-full bg-red-600 hover:bg-red-700 transition-colors"
                    title="Hang Up"
                >
                    <Phone className="w-6 h-6 text-white transform rotate-135" />
                </button>
            </div>
        </div>
    );
};

export default VideoCallRoom;
