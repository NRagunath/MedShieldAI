import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Calendar, Users, Activity, LogOut, Video, Clock, CheckCircle } from 'lucide-react';
import apiClient from '../services/apiClient';
import TelemedicineConsultation from '../components/TelemedicineConsultation';

function DoctorDashboard() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();
    const [appointments, setAppointments] = useState([]);
    const [activeConsultation, setActiveConsultation] = useState(null);
    const [stats, setStats] = useState({
        today: 0,
        upcoming: 0,
        completed: 0
    });

    useEffect(() => {
        if (user?.role !== 'DOCTOR') {
            navigate('/dashboard');
            return;
        }
        fetchAppointments();
    }, [user]);

    const fetchAppointments = async () => {
        try {
            const response = await apiClient.get('/api/appointments/doctor?status=SCHEDULED');
            setAppointments(response.data);

            // Calculate stats
            const today = new Date().toDateString();
            const todayCount = response.data.filter(
                apt => new Date(apt.scheduledTime).toDateString() === today
            ).length;

            setStats({
                today: todayCount,
                upcoming: response.data.length,
                completed: 0 // Would fetch from COMPLETED status
            });
        } catch (error) {
            console.error('Error fetching appointments:', error);
        }
    };

    const startConsultation = async (appointmentId) => {
        try {
            await apiClient.put(`/api/appointments/${appointmentId}/status?status=IN_PROGRESS`);
            setActiveConsultation(appointmentId);
        } catch (error) {
            console.error('Error starting consultation:', error);
        }
    };

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    if (activeConsultation) {
        return (
            <TelemedicineConsultation
                appointmentId={activeConsultation}
                onClose={() => {
                    setActiveConsultation(null);
                    fetchAppointments();
                }}
            />
        );
    }

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow-sm">
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
                    <div className="flex items-center justify-between">
                        <div>
                            <h1 className="text-2xl font-bold text-gray-900">Doctor Dashboard</h1>
                            <p className="text-sm text-gray-600">Welcome, Dr. {user?.fullName}</p>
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
                {/* Stats */}
                <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
                    <StatCard
                        icon={<Calendar className="w-8 h-8" />}
                        title="Today's Appointments"
                        value={stats.today}
                        color="blue"
                    />
                    <StatCard
                        icon={<Clock className="w-8 h-8" />}
                        title="Upcoming"
                        value={stats.upcoming}
                        color="orange"
                    />
                    <StatCard
                        icon={<CheckCircle className="w-8 h-8" />}
                        title="Completed"
                        value={stats.completed}
                        color="green"
                    />
                </div>

                {/* Appointments Queue */}
                <div className="bg-white rounded-xl shadow-md p-6">
                    <h2 className="text-xl font-bold mb-4">Patient Queue</h2>

                    {appointments.length === 0 ? (
                        <div className="text-center py-12 text-gray-500">
                            <Users className="w-16 h-16 mx-auto mb-4 text-gray-400" />
                            <p>No scheduled appointments</p>
                        </div>
                    ) : (
                        <div className="space-y-4">
                            {appointments.map((appointment) => (
                                <div
                                    key={appointment.id}
                                    className="border rounded-lg p-4 hover:shadow-md transition"
                                >
                                    <div className="flex items-center justify-between">
                                        <div className="flex-1">
                                            <h3 className="font-semibold text-lg">{appointment.patientName}</h3>
                                            <p className="text-sm text-gray-600">
                                                {appointment.chiefComplaint || 'General consultation'}
                                            </p>
                                            <div className="flex items-center gap-4 mt-2 text-sm text-gray-500">
                                                <span className="flex items-center gap-1">
                                                    <Calendar className="w-4 h-4" />
                                                    {new Date(appointment.scheduledTime).toLocaleDateString()}
                                                </span>
                                                <span className="flex items-center gap-1">
                                                    <Clock className="w-4 h-4" />
                                                    {new Date(appointment.scheduledTime).toLocaleTimeString()}
                                                </span>
                                                <span className="flex items-center gap-1">
                                                    <Video className="w-4 h-4" />
                                                    {appointment.consultationType}
                                                </span>
                                            </div>
                                        </div>

                                        <button
                                            onClick={() => startConsultation(appointment.id)}
                                            className="px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition font-semibold"
                                        >
                                            Start Consultation
                                        </button>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            </main>
        </div>
    );
}

function StatCard({ icon, title, value, color }) {
    const colorClasses = {
        blue: 'bg-blue-50 text-blue-600',
        orange: 'bg-orange-50 text-orange-600',
        green: 'bg-green-50 text-green-600'
    };

    return (
        <div className="bg-white rounded-xl shadow-md p-6">
            <div className="flex items-center gap-4">
                <div className={`p-3 rounded-lg ${colorClasses[color]}`}>
                    {icon}
                </div>
                <div>
                    <p className="text-sm text-gray-600">{title}</p>
                    <p className="text-3xl font-bold text-gray-900">{value}</p>
                </div>
            </div>
        </div>
    );
}

export default DoctorDashboard;
