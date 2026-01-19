import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Heart, AlertCircle, Map, MessageSquare, User, LogOut, Calendar, Activity } from 'lucide-react';
import AIFirstAidChat from '../components/AIFirstAidChat';
import MedicalMap from '../components/MedicalMap';
import EmergencySOS from '../components/EmergencySOS';

function PatientDashboard() {
    const { user, logout, loading } = useAuth();
    const navigate = useNavigate();
    const [activeTab, setActiveTab] = useState('dashboard');

    useEffect(() => {
        if (!loading && !user) {
            navigate('/login');
        }
    }, [user, loading, navigate]);

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    if (loading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="text-center">
                    <div className="w-16 h-16 border-4 border-blue-500 border-t-transparent rounded-full animate-spin mx-auto"></div>
                    <p className="mt-4 text-gray-600">Loading...</p>
                </div>
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow-sm">
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
                    <div className="flex items-center justify-between">
                        <div className="flex items-center gap-3">
                            <Heart className="w-8 h-8 text-blue-600" />
                            <div>
                                <h1 className="text-2xl font-bold text-gray-900">MediShieldAI</h1>
                                <p className="text-sm text-gray-600">Welcome, {user?.fullName || user?.email}</p>
                            </div>
                        </div>
                        <button
                            onClick={handleLogout}
                            className="flex items-center gap-2 px-4 py-2 text-gray-700 hover:text-gray-900 hover:bg-gray-100 rounded-lg transition"
                        >
                            <LogOut className="w-5 h-5" />
                            <span>Logout</span>
                        </button>
                    </div>
                </div>
            </header>

            {/* Navigation Tabs */}
            <div className="bg-white border-b">
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                    <div className="flex gap-4 overflow-x-auto">
                        {[
                            { id: 'dashboard', label: 'Dashboard', icon: Activity },
                            { id: 'chat', label: 'AI First-Aid', icon: MessageSquare },
                            { id: 'map', label: 'Find Hospital', icon: Map },
                            { id: 'sos', label: 'Emergency SOS', icon: AlertCircle },
                            { id: 'appointments', label: 'Appointments', icon: Calendar }
                        ].map((tab) => (
                            <button
                                key={tab.id}
                                onClick={() => setActiveTab(tab.id)}
                                className={`flex items-center gap-2 px-4 py-3 border-b-2 transition ${activeTab === tab.id
                                        ? 'border-blue-500 text-blue-600'
                                        : 'border-transparent text-gray-600 hover:text-gray-900'
                                    }`}
                            >
                                <tab.icon className="w-5 h-5" />
                                <span className="whitespace-nowrap">{tab.label}</span>
                            </button>
                        ))}
                    </div>
                </div>
            </div>

            {/* Main Content */}
            <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
                {activeTab === 'dashboard' && <DashboardView />}
                {activeTab === 'chat' && (
                    <div className="h-[600px]">
                        <AIFirstAidChat />
                    </div>
                )}
                {activeTab === 'map' && (
                    <div className="h-[600px]">
                        <MedicalMap />
                    </div>
                )}
                {activeTab === 'sos' && <EmergencySOS />}
                {activeTab === 'appointments' && <AppointmentsView />}
            </main>
        </div>
    );
}

function DashboardView() {
    return (
        <div>
            {/* Emergency SOS Button */}
            <div className="mb-8">
                <button className="w-full bg-gradient-to-r from-red-500 to-red-600 text-white rounded-2xl shadow-2xl p-8 hover:from-red-600 hover:to-red-700 transition-all transform hover:scale-105">
                    <div className="flex items-center justify-center gap-4">
                        <AlertCircle className="w-12 h-12 animate-pulse" />
                        <div className="text-left">
                            <h2 className="text-3xl font-bold">EMERGENCY SOS</h2>
                            <p className="text-red-100">Send emergency alert with GPS location</p>
                        </div>
                    </div>
                </button>
            </div>

            {/* Quick Actions */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
                <QuickActionCard
                    icon={<MessageSquare className="w-8 h-8" />}
                    title="AI First-Aid"
                    description="Get immediate emergency guidance"
                    color="blue"
                />
                <QuickActionCard
                    icon={<Map className="w-8 h-8" />}
                    title="Find Hospital"
                    description="Locate nearby medical facilities"
                    color="green"
                />
                <QuickActionCard
                    icon={<Heart className="w-8 h-8" />}
                    title="Book Doctor"
                    description="Schedule telemedicine consultation"
                    color="purple"
                />
                <QuickActionCard
                    icon={<User className="w-8 h-8" />}
                    title="Medical Kit"
                    description="Personalized health kit checker"
                    color="orange"
                />
            </div>

            {/* Info Cards */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <div className="bg-white rounded-xl shadow-md p-6">
                    <h3 className="text-lg font-semibold text-gray-900 mb-4">Nearby Medical Facilities</h3>
                    <div className="space-y-3">
                        <FacilityItem name="City General Hospital" distance="5.2 km" type="Hospital" />
                        <FacilityItem name="Community Health Clinic" distance="3.8 km" type="Clinic" />
                        <FacilityItem name="MedPlus Pharmacy" distance="1.5 km" type="Pharmacy" />
                    </div>
                </div>

                <div className="bg-white rounded-xl shadow-md p-6">
                    <h3 className="text-lg font-semibold text-gray-900 mb-4">Upcoming Appointments</h3>
                    <div className="text-center py-8 text-gray-500">
                        <p>No upcoming appointments</p>
                        <button className="mt-4 px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition">
                            Book Consultation
                        </button>
                    </div>
                </div>
            </div>
        </div>
    );
}

function AppointmentsView() {
    return (
        <div className="bg-white rounded-xl shadow-md p-6">
            <h2 className="text-2xl font-bold mb-4">My Appointments</h2>
            <div className="text-center py-12 text-gray-500">
                <Calendar className="w-16 h-16 mx-auto mb-4 text-gray-400" />
                <p>No appointments scheduled</p>
                <button className="mt-4 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition">
                    Schedule Consultation
                </button>
            </div>
        </div>
    );
}

function QuickActionCard({ icon, title, description, color }) {
    const colorClasses = {
        blue: 'bg-blue-50 text-blue-600 hover:bg-blue-100',
        green: 'bg-green-50 text-green-600 hover:bg-green-100',
        purple: 'bg-purple-50 text-purple-600 hover:bg-purple-100',
        orange: 'bg-orange-50 text-orange-600 hover:bg-orange-100'
    };

    return (
        <button className={`${colorClasses[color]} rounded-xl p-6 transition-all hover:shadow-lg transform hover:scale-105`}>
            <div className="flex flex-col items-center text-center gap-3">
                {icon}
                <div>
                    <h3 className="font-semibold text-lg">{title}</h3>
                    <p className="text-sm opacity-80 mt-1">{description}</p>
                </div>
            </div>
        </button>
    );
}

function FacilityItem({ name, distance, type }) {
    return (
        <div className="flex items-center justify-between p-3 bg-gray-50 rounded-lg">
            <div>
                <p className="font-medium text-gray-900">{name}</p>
                <p className="text-sm text-gray-600">{type}</p>
            </div>
            <span className="text-sm text-gray-600">{distance}</span>
        </div>
    );
}

export default PatientDashboard;
