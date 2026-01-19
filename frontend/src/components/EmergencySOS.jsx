import { useState, useEffect } from 'react';
import { AlertTriangle, MapPin, Phone, Send } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import apiClient from '../services/apiClient';

function EmergencySOS() {
    const { user } = useAuth();
    const [location, setLocation] = useState(null);
    const [sending, setSending] = useState(false);
    const [sent, setSent] = useState(false);
    const [emergencyType, setEmergencyType] = useState('MEDICAL_EMERGENCY');

    useEffect(() => {
        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(
                (position) => {
                    setLocation({
                        latitude: position.coords.latitude,
                        longitude: position.coords.longitude
                    });
                },
                (error) => console.error('Error getting location:', error)
            );
        }
    }, []);

    const sendSOS = async () => {
        if (!location) {
            alert('Unable to get your location. Please enable location services.');
            return;
        }

        setSending(true);

        try {
            const response = await apiClient.post('/api/emergency/sos', {
                emergencyType,
                location,
                urgencyScore: 10
            });

            setSent(true);
            setTimeout(() => setSent(false), 5000);

            alert(`Emergency SOS sent successfully to ${response.data.sentTo.length} contacts!`);
        } catch (error) {
            console.error('Error sending SOS:', error);
            alert('Failed to send SOS. Please call emergency services directly.');
        } finally {
            setSending(false);
        }
    };

    return (
        <div className="max-w-md mx-auto p-6">
            <div className="bg-gradient-to-br from-red-500 to-red-600 rounded-2xl shadow-2xl p-8 text-white">
                <div className="text-center mb-6">
                    <AlertTriangle className="w-16 h-16 mx-auto mb-4 animate-pulse" />
                    <h1 className="text-3xl font-bold mb-2">Emergency SOS</h1>
                    <p className="text-red-100">
                        Press the button below to send emergency alert
                    </p>
                </div>

                {/* Emergency Type */}
                <div className="mb-6">
                    <label className="block text-sm font-semibold mb-2">Emergency Type</label>
                    <select
                        value={emergencyType}
                        onChange={(e) => setEmergencyType(e.target.value)}
                        className="w-full px-4 py-3 rounded-lg text-gray-800 focus:outline-none"
                    >
                        <option value="MEDICAL_EMERGENCY">Medical Emergency</option>
                        <option value="ACCIDENT">Accident</option>
                        <option value="CARDIAC_ARREST">Cardiac Arrest</option>
                        <option value="SEVERE_BLEEDING">Severe Bleeding</option>
                        <option value="CHOKING">Choking</option>
                        <option value="OTHER">Other</option>
                    </select>
                </div>

                {/* Location */}
                <div className="mb-6 p-4 bg-white/20 rounded-lg">
                    <div className="flex items-center gap-2 mb-2">
                        <MapPin className="w-5 h-5" />
                        <span className="font-semibold">Your Location</span>
                    </div>
                    {location ? (
                        <div className="text-sm">
                            <p>Lat: {location.latitude.toFixed(6)}</p>
                            <p>Lon: {location.longitude.toFixed(6)}</p>
                        </div>
                    ) : (
                        <p className="text-sm">Getting location...</p>
                    )}
                </div>

                {/* SOS Button */}
                <button
                    onClick={sendSOS}
                    disabled={sending || !location}
                    className={`w-full py-6 rounded-xl font-bold text-xl transition-all transform ${sending
                            ? 'bg-gray-400 cursor-not-allowed'
                            : sent
                                ? 'bg-green-500 scale-95'
                                : 'bg-white text-red-600 hover:scale-105 active:scale-95 shadow-lg'
                        }`}
                >
                    {sending ? (
                        <span className="flex items-center justify-center gap-2">
                            <div className="w-6 h-6 border-4 border-white border-t-transparent rounded-full animate-spin"></div>
                            Sending SOS...
                        </span>
                    ) : sent ? (
                        '✓ SOS Sent Successfully'
                    ) : (
                        <span className="flex items-center justify-center gap-2">
                            <Send className="w-6 h-6" />
                            SEND EMERGENCY SOS
                        </span>
                    )}
                </button>

                {/* Emergency Calls */}
                <div className="mt-4 flex gap-2">
                    <a
                        href="tel:911"
                        className="flex-1 py-3 bg-white/20 rounded-lg font-semibold text-center hover:bg-white/30 transition"
                    >
                        <Phone className="w-5 h-5 inline mr-2" />
                        Call 911
                    </a>
                    <a
                        href="tel:108"
                        className="flex-1 py-3 bg-white/20 rounded-lg font-semibold text-center hover:bg-white/30 transition"
                    >
                        <Phone className="w-5 h-5 inline mr-2" />
                        Call 108
                    </a>
                </div>
            </div>
        </div>
    );
}

export default EmergencySOS;
