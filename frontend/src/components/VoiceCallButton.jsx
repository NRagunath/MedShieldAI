import React, { useState } from 'react';
import { Phone, PhoneOff, Loader } from 'lucide-react';
import apiClient from '../services/apiClient';

const VoiceCallButton = ({ phoneNumber, message, onCallStarted, onCallEnded, onError }) => {
    const [calling, setCalling] = useState(false);
    const [callStatus, setCallStatus] = useState(null);

    const initiateCall = async () => {
        if (!phoneNumber) {
            if (onError) {
                onError(new Error('Phone number is required'));
            }
            return;
        }

        setCalling(true);
        setCallStatus('Initiating call...');

        try {
            const response = await apiClient.post('/api/voice/call', {
                toNumber: phoneNumber,
                message: message || 'This is a call from MedShield AI'
            });

            setCallStatus('Call connected');
            if (onCallStarted) {
                onCallStarted(response.data);
            }

            // Simulate call duration
            setTimeout(() => {
                setCallStatus(null);
                setCalling(false);
                if (onCallEnded) {
                    onCallEnded();
                }
            }, 5000);

        } catch (error) {
            console.error('Failed to initiate call:', error);
            setCallStatus('Call failed');
            setCalling(false);
            if (onError) {
                onError(error);
            }

            setTimeout(() => {
                setCallStatus(null);
            }, 3000);
        }
    };

    const endCall = () => {
        setCalling(false);
        setCallStatus(null);
        if (onCallEnded) {
            onCallEnded();
        }
    };

    return (
        <div className="flex flex-col items-center gap-2">
            <button
                onClick={calling ? endCall : initiateCall}
                disabled={calling && callStatus === 'Initiating call...'}
                className={`flex items-center gap-2 px-4 py-2 rounded-lg transition-colors ${calling
                        ? 'bg-red-600 hover:bg-red-700 text-white'
                        : 'bg-green-600 hover:bg-green-700 text-white'
                    } disabled:bg-gray-400 disabled:cursor-not-allowed`}
            >
                {calling && callStatus === 'Initiating call...' ? (
                    <>
                        <Loader className="w-5 h-5 animate-spin" />
                        Calling...
                    </>
                ) : calling ? (
                    <>
                        <PhoneOff className="w-5 h-5" />
                        End Call
                    </>
                ) : (
                    <>
                        <Phone className="w-5 h-5" />
                        Voice Call
                    </>
                )}
            </button>

            {callStatus && (
                <p className={`text-sm ${callStatus.includes('failed') ? 'text-red-600' : 'text-gray-600'
                    }`}>
                    {callStatus}
                </p>
            )}
        </div>
    );
};

export default VoiceCallButton;
