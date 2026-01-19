import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
    Users,
    MapPin,
    AlertTriangle,
    Activity,
    LogOut,
    TrendingUp,
    Hospital
} from 'lucide-react';
import apiClient from '../services/apiClient';

function AdminDashboard() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();
    const [stats, setStats] = useState({
        totalUsers: 0,
        totalDoctors: 0,
        totalFacilities: 0,
        activeOutbreaks: 0
    });
    const [outbreaks, setOutbreaks] = useState([]);
    const [recentUsers, setRecentUsers] = useState([]);

    useEffect(() => {
        if (user?.role !== 'ADMIN') {
            navigate('/dashboard');
            return;
        }
        fetchDashboardData();
    }, [user]);

    const fetchDashboardData = async () => {
        try {
            // Fetch outbreaks
            const outbreaksResponse = await apiClient.get('/api/outbreaks');
            setOutbreaks(outbreaksResponse.data);

            setStats({
                totalUsers: 150, // Mock data
                totalDoctors: 25,
                totalFacilities: 12,
                activeOutbreaks: outbreaksResponse.data.length
            });
        } catch (error) {
            console.error('Error fetching dashboard data:', error);
        }
    };

    const triggerOutbreakDetection = async () => {
        try {
            await apiClient.post('/api/outbreaks/detect');
            alert('Outbreak detection triggered successfully');
            fetchDashboardData();
        } catch (error) {
            console.error('Error triggering outbreak detection:', error);
        }
    };

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow-sm">
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
                    <div className="flex items-center justify-between">
                        <div>
                            <h1 className="text-2xl font-bold text-gray-900">Admin Dashboard</h1>
                            <p className="text-sm text-gray-600">System Overview & Management</p>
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

            <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
                {/* Stats Grid */}
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
                    <StatCard
                        icon={<Users className="w-8 h-8" />}
                        title="Total Users"
                        value={stats.totalUsers}
                        change="+12%"
                        color="blue"
                    />
                    <StatCard
                        icon={<Activity className="w-8 h-8" />}
                        title="Doctors"
                        value={stats.totalDoctors}
                        change="+5%"
                        color="green"
                    />
                    <StatCard
                        icon={<Hospital className="w-8 h-8" />}
                        title="Medical Facilities"
                        value={stats.totalFacilities}
                        change="+2"
                        color="purple"
                    />
                    <StatCard
                        icon={<AlertTriangle className="w-8 h-8" />}
                        title="Active Outbreaks"
                        value={stats.activeOutbreaks}
                        change={stats.activeOutbreaks > 0 ? "Alert" : "None"}
                        color="red"
                    />
                </div>

                {/* Disease Outbreaks */}
                <div className="bg-white rounded-xl shadow-md p-6 mb-8">
                    <div className="flex items-center justify-between mb-4">
                        <h2 className="text-xl font-bold">Disease Outbreak Alerts</h2>
                        <button
                            onClick={triggerOutbreakDetection}
                            className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
                        >
                            Run Detection
                        </button>
                    </div>

                    {outbreaks.length === 0 ? (
                        <div className="text-center py-8 text-gray-500">
                            <AlertTriangle className="w-12 h-12 mx-auto mb-4 text-gray-400" />
                            <p>No active disease outbreaks detected</p>
                        </div>
                    ) : (
                        <div className="space-y-4">
                            {outbreaks.map((outbreak) => (
                                <div
                                    key={outbreak.id}
                                    className={`border-l-4 p-4 rounded-lg ${outbreak.severity === 'CRITICAL'
                                            ? 'border-red-500 bg-red-50'
                                            : outbreak.severity === 'HIGH'
                                                ? 'border-orange-500 bg-orange-50'
                                                : 'border-yellow-500 bg-yellow-50'
                                        }`}
                                >
                                    <div className="flex items-start justify-between">
                                        <div className="flex-1">
                                            <h3 className="font-bold text-lg">{outbreak.diseaseName}</h3>
                                            <p className="text-sm text-gray-600 mt-1">
                                                Location: {outbreak.locationName || 'Unknown'}
                                            </p>
                                            <div className="flex items-center gap-4 mt-2 text-sm">
                                                <span className="font-semibold">
                                                    Cases: {outbreak.caseCount}
                                                </span>
                                                <span className={`px-2 py-1 rounded ${outbreak.severity === 'CRITICAL'
                                                        ? 'bg-red-200 text-red-800'
                                                        : outbreak.severity === 'HIGH'
                                                            ? 'bg-orange-200 text-orange-800'
                                                            : 'bg-yellow-200 text-yellow-800'
                                                    }`}>
                                                    {outbreak.severity}
                                                </span>
                                                <span className="text-gray-600">
                                                    Detected: {new Date(outbreak.detectedAt).toLocaleDateString()}
                                                </span>
                                            </div>
                                            {outbreak.commonSymptoms && (
                                                <p className="text-sm text-gray-600 mt-2">
                                                    Symptoms: {outbreak.commonSymptoms.join(', ')}
                                                </p>
                                            )}
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>

                {/* System Activity */}
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                    <div className="bg-white rounded-xl shadow-md p-6">
                        <h2 className="text-xl font-bold mb-4">Recent Activity</h2>
                        <div className="space-y-3">
                            <ActivityItem
                                icon={<Users className="w-5 h-5" />}
                                text="New user registered"
                                time="5 minutes ago"
                            />
                            <ActivityItem
                                icon={<MapPin className="w-5 h-5" />}
                                text="Medical facility added"
                                time="1 hour ago"
                            />
                            <ActivityItem
                                icon={<AlertTriangle className="w-5 h-5" />}
                                text="Emergency SOS sent"
                                time="2 hours ago"
                            />
                        </div>
                    </div>

                    <div className="bg-white rounded-xl shadow-md p-6">
                        <h2 className="text-xl font-bold mb-4">Quick Actions</h2>
                        <div className="space-y-3">
                            <button className="w-full px-4 py-3 bg-blue-50 text-blue-700 rounded-lg hover:bg-blue-100 transition text-left">
                                Manage Users
                            </button>
                            <button className="w-full px-4 py-3 bg-green-50 text-green-700 rounded-lg hover:bg-green-100 transition text-left">
                                Add Medical Facility
                            </button>
                            <button className="w-full px-4 py-3 bg-purple-50 text-purple-700 rounded-lg hover:bg-purple-100 transition text-left">
                                View Reports
                            </button>
                            <button className="w-full px-4 py-3 bg-orange-50 text-orange-700 rounded-lg hover:bg-orange-100 transition text-left">
                                System Settings
                            </button>
                        </div>
                    </div>
                </div>
            </main>
        </div>
    );
}

function StatCard({ icon, title, value, change, color }) {
    const colorClasses = {
        blue: 'bg-blue-50 text-blue-600',
        green: 'bg-green-50 text-green-600',
        purple: 'bg-purple-50 text-purple-600',
        red: 'bg-red-50 text-red-600'
    };

    return (
        <div className="bg-white rounded-xl shadow-md p-6">
            <div className="flex items-center gap-4">
                <div className={`p-3 rounded-lg ${colorClasses[color]}`}>
                    {icon}
                </div>
                <div className="flex-1">
                    <p className="text-sm text-gray-600">{title}</p>
                    <div className="flex items-center justify-between">
                        <p className="text-3xl font-bold text-gray-900">{value}</p>
                        <span className="text-sm text-gray-500 flex items-center gap-1">
                            <TrendingUp className="w-4 h-4" />
                            {change}
                        </span>
                    </div>
                </div>
            </div>
        </div>
    );
}

function ActivityItem({ icon, text, time }) {
    return (
        <div className="flex items-center gap-3 p-3 bg-gray-50 rounded-lg">
            <div className="text-gray-600">{icon}</div>
            <div className="flex-1">
                <p className="text-sm font-medium text-gray-900">{text}</p>
                <p className="text-xs text-gray-500">{time}</p>
            </div>
        </div>
    );
}

export default AdminDashboard;
