import { useState, useEffect } from 'react';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';
import { Navigation, Phone, MapPin } from 'lucide-react';
import L from 'leaflet';
import apiClient from '../services/apiClient';

// Fix Leaflet default marker icons
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
    iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon-2x.png',
    iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon.png',
    shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png',
});

function MedicalMap() {
    const [userLocation, setUserLocation] = useState(null);
    const [medicalResources, setMedicalResources] = useState([]);
    const [selectedType, setSelectedType] = useState('ALL');
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        getUserLocation();
    }, []);

    useEffect(() => {
        if (userLocation) {
            fetchNearbyResources();
        }
    }, [userLocation, selectedType]);

    const getUserLocation = () => {
        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(
                (position) => {
                    setUserLocation({
                        lat: position.coords.latitude,
                        lng: position.coords.longitude
                    });
                },
                (error) => {
                    console.error('Error getting location:', error);
                    // Default to Delhi, India
                    setUserLocation({ lat: 28.6139, lng: 77.2090 });
                }
            );
        } else {
            setUserLocation({ lat: 28.6139, lng: 77.2090 });
        }
    };

    const fetchNearbyResources = async () => {
        setLoading(true);
        try {
            const response = await apiClient.post('/api/resources/nearby', {
                latitude: userLocation.lat,
                longitude: userLocation.lng,
                radiusKm: 10,
                type: selectedType === 'ALL' ? null : selectedType
            });
            setMedicalResources(response.data);
        } catch (error) {
            console.error('Error fetching medical resources:', error);
        } finally {
            setLoading(false);
        }
    };

    const getDirections = (lat, lng) => {
        const url = `https://www.google.com/maps/dir/?api=1&origin=${userLocation.lat},${userLocation.lng}&destination=${lat},${lng}`;
        window.open(url, '_blank');
    };

    if (!userLocation) {
        return (
            <div className="flex items-center justify-center h-full">
                <div className="text-center">
                    <MapPin className="w-12 h-12 mx-auto mb-4 text-blue-500 animate-pulse" />
                    <p className="text-gray-600">Getting your location...</p>
                </div>
            </div>
        );
    }

    return (
        <div className="h-full flex flex-col">
            {/* Filter Buttons */}
            <div className="p-4 bg-white border-b">
                <div className="flex gap-2 overflow-x-auto">
                    {['ALL', 'HOSPITAL', 'CLINIC', 'PHARMACY'].map((type) => (
                        <button
                            key={type}
                            onClick={() => setSelectedType(type)}
                            className={`px-4 py-2 rounded-lg whitespace-nowrap transition ${selectedType === type
                                    ? 'bg-blue-500 text-white'
                                    : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
                                }`}
                        >
                            {type}
                        </button>
                    ))}
                </div>
            </div>

            {/* Map */}
            <div className="flex-1">
                <MapContainer
                    center={[userLocation.lat, userLocation.lng]}
                    zoom={13}
                    style={{ height: '100%', width: '100%' }}
                >
                    <TileLayer
                        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
                        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                    />

                    {/* User Location */}
                    <Marker position={[userLocation.lat, userLocation.lng]}>
                        <Popup>
                            <div className="text-center">
                                <p className="font-bold">Your Location</p>
                            </div>
                        </Popup>
                    </Marker>

                    {/* Medical Resources */}
                    {medicalResources.map((resource) => (
                        <Marker
                            key={resource.id}
                            position={[resource.latitude, resource.longitude]}
                        >
                            <Popup>
                                <div className="min-w-[200px]">
                                    <h3 className="font-bold text-lg mb-2">{resource.name}</h3>
                                    <div className="space-y-2 text-sm">
                                        <div className="flex items-start gap-2">
                                            <MapPin className="w-4 h-4 mt-0.5 text-gray-500" />
                                            <p>{resource.address}</p>
                                        </div>
                                        {resource.phone && (
                                            <div className="flex items-center gap-2">
                                                <Phone className="w-4 h-4 text-gray-500" />
                                                <a href={`tel:${resource.phone}`} className="text-blue-500 hover:underline">
                                                    {resource.phone}
                                                </a>
                                            </div>
                                        )}
                                        <div className="flex items-center gap-2">
                                            <Navigation className="w-4 h-4 text-gray-500" />
                                            <p>{resource.distance?.toFixed(2)} km away</p>
                                        </div>
                                        <button
                                            onClick={() => getDirections(resource.latitude, resource.longitude)}
                                            className="w-full mt-2 px-4 py-2 bg-blue-500 text-white rounded-lg hover:bg-blue-600 transition"
                                        >
                                            Get Directions
                                        </button>
                                    </div>
                                </div>
                            </Popup>
                        </Marker>
                    ))}
                </MapContainer>
            </div>

            {/* Resource List */}
            <div className="p-4 bg-white border-t max-h-48 overflow-y-auto">
                <h3 className="font-bold mb-2">
                    Nearby Facilities ({medicalResources.length})
                </h3>
                <div className="space-y-2">
                    {medicalResources.slice(0, 5).map((resource) => (
                        <div key={resource.id} className="p-2 bg-gray-50 rounded-lg text-sm">
                            <p className="font-semibold">{resource.name}</p>
                            <p className="text-gray-600 text-xs">
                                {resource.distance?.toFixed(2)} km • {resource.type}
                            </p>
                        </div>
                    ))}
                </div>
            </div>
        </div>
    );
}

export default MedicalMap;
