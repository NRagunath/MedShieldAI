import React, { useState } from 'react';
import axios from 'axios';

const MedicalKitChecker = () => {
    const [kitItems, setKitItems] = useState([{ name: '', quantity: 1, category: 'SUPPLY', expiryDate: '' }]);
    const [locationType, setLocationType] = useState('SUBURBAN');
    const [familySize, setFamilySize] = useState(4);
    const [specialConditions, setSpecialConditions] = useState('');
    const [analysis, setAnalysis] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const addItem = () => {
        setKitItems([...kitItems, { name: '', quantity: 1, category: 'SUPPLY', expiryDate: '' }]);
    };

    const removeItem = (index) => {
        setKitItems(kitItems.filter((_, i) => i !== index));
    };

    const updateItem = (index, field, value) => {
        const updated = [...kitItems];
        updated[index][field] = value;
        setKitItems(updated);
    };

    const analyzeKit = async () => {
        setLoading(true);
        setError(null);

        try {
            const response = await axios.post('/api/medical-kit/analyze', {
                items: kitItems.filter(item => item.name.trim() !== ''),
                locationType,
                familySize,
                specialConditions: specialConditions ? specialConditions.split(',').map(s => s.trim()) : []
            });

            setAnalysis(response.data);
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to analyze medical kit');
        } finally {
            setLoading(false);
        }
    };

    const getScoreColor = (score) => {
        if (score >= 80) return 'text-green-600';
        if (score >= 60) return 'text-yellow-600';
        return 'text-red-600';
    };

    const getPriorityColor = (priority) => {
        switch (priority) {
            case 'CRITICAL': return 'bg-red-100 text-red-800';
            case 'HIGH': return 'bg-orange-100 text-orange-800';
            case 'MEDIUM': return 'bg-yellow-100 text-yellow-800';
            default: return 'bg-blue-100 text-blue-800';
        }
    };

    return (
        <div className="max-w-4xl mx-auto p-6">
            <h1 className="text-3xl font-bold mb-6 text-gray-800">Medical Kit Checker</h1>

            {/* Kit Configuration */}
            <div className="bg-white rounded-lg shadow-md p-6 mb-6">
                <h2 className="text-xl font-semibold mb-4">Kit Configuration</h2>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
                    <div>
                        <label className="block text-sm font-medium text-gray-700 mb-2">Location Type</label>
                        <select
                            value={locationType}
                            onChange={(e) => setLocationType(e.target.value)}
                            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        >
                            <option value="RURAL">Rural</option>
                            <option value="SUBURBAN">Suburban</option>
                            <option value="URBAN">Urban</option>
                        </select>
                    </div>

                    <div>
                        <label className="block text-sm font-medium text-gray-700 mb-2">Family Size</label>
                        <input
                            type="number"
                            value={familySize}
                            onChange={(e) => setFamilySize(parseInt(e.target.value))}
                            min="1"
                            max="20"
                            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        />
                    </div>

                    <div>
                        <label className="block text-sm font-medium text-gray-700 mb-2">Special Conditions</label>
                        <input
                            type="text"
                            value={specialConditions}
                            onChange={(e) => setSpecialConditions(e.target.value)}
                            placeholder="diabetes, asthma"
                            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        />
                    </div>
                </div>
            </div>

            {/* Kit Items */}
            <div className="bg-white rounded-lg shadow-md p-6 mb-6">
                <h2 className="text-xl font-semibold mb-4">Kit Items</h2>

                {kitItems.map((item, index) => (
                    <div key={index} className="grid grid-cols-1 md:grid-cols-5 gap-3 mb-3">
                        <input
                            type="text"
                            placeholder="Item name"
                            value={item.name}
                            onChange={(e) => updateItem(index, 'name', e.target.value)}
                            className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        />

                        <input
                            type="number"
                            placeholder="Quantity"
                            value={item.quantity}
                            onChange={(e) => updateItem(index, 'quantity', parseInt(e.target.value))}
                            min="1"
                            className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        />

                        <select
                            value={item.category}
                            onChange={(e) => updateItem(index, 'category', e.target.value)}
                            className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        >
                            <option value="MEDICATION">Medication</option>
                            <option value="BANDAGE">Bandage</option>
                            <option value="TOOL">Tool</option>
                            <option value="SUPPLY">Supply</option>
                        </select>

                        <input
                            type="date"
                            value={item.expiryDate}
                            onChange={(e) => updateItem(index, 'expiryDate', e.target.value)}
                            className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                        />

                        <button
                            onClick={() => removeItem(index)}
                            className="px-3 py-2 bg-red-500 text-white rounded-md hover:bg-red-600 transition"
                        >
                            Remove
                        </button>
                    </div>
                ))}

                <button
                    onClick={addItem}
                    className="mt-3 px-4 py-2 bg-blue-500 text-white rounded-md hover:bg-blue-600 transition"
                >
                    + Add Item
                </button>
            </div>

            {/* Analyze Button */}
            <button
                onClick={analyzeKit}
                disabled={loading}
                className="w-full py-3 bg-green-600 text-white rounded-md hover:bg-green-700 transition disabled:bg-gray-400 font-semibold text-lg"
            >
                {loading ? 'Analyzing...' : 'Analyze Medical Kit'}
            </button>

            {/* Error Message */}
            {error && (
                <div className="mt-4 p-4 bg-red-100 border border-red-400 text-red-700 rounded-md">
                    {error}
                </div>
            )}

            {/* Analysis Results */}
            {analysis && (
                <div className="mt-6 space-y-6">
                    {/* Completeness Score */}
                    <div className="bg-white rounded-lg shadow-md p-6">
                        <h2 className="text-xl font-semibold mb-4">Completeness Score</h2>
                        <div className="flex items-center">
                            <div className={`text-6xl font-bold ${getScoreColor(analysis.completenessScore)}`}>
                                {analysis.completenessScore}%
                            </div>
                            <div className="ml-6">
                                <div className="w-64 h-4 bg-gray-200 rounded-full overflow-hidden">
                                    <div
                                        className={`h-full ${analysis.completenessScore >= 80 ? 'bg-green-600' : analysis.completenessScore >= 60 ? 'bg-yellow-600' : 'bg-red-600'}`}
                                        style={{ width: `${analysis.completenessScore}%` }}
                                    ></div>
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* AI Analysis Summary */}
                    {analysis.analysisSummary && (
                        <div className="bg-blue-50 rounded-lg shadow-md p-6">
                            <h2 className="text-xl font-semibold mb-3 text-blue-900">AI Analysis</h2>
                            <p className="text-gray-700 whitespace-pre-line">{analysis.analysisSummary}</p>
                        </div>
                    )}

                    {/* Missing Items */}
                    {analysis.missingItems && analysis.missingItems.length > 0 && (
                        <div className="bg-white rounded-lg shadow-md p-6">
                            <h2 className="text-xl font-semibold mb-4">Missing Items</h2>
                            <div className="space-y-3">
                                {analysis.missingItems.map((item, index) => (
                                    <div key={index} className="flex items-start p-3 border border-gray-200 rounded-md">
                                        <span className={`px-2 py-1 rounded text-xs font-semibold mr-3 ${getPriorityColor(item.priority)}`}>
                                            {item.priority}
                                        </span>
                                        <div className="flex-1">
                                            <div className="font-medium text-gray-800">{item.itemName}</div>
                                            <div className="text-sm text-gray-600">{item.reason}</div>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    )}

                    {/* Expiring Items */}
                    {analysis.expiringItems && analysis.expiringItems.length > 0 && (
                        <div className="bg-yellow-50 rounded-lg shadow-md p-6">
                            <h2 className="text-xl font-semibold mb-4 text-yellow-900">⚠️ Expiring Soon</h2>
                            <div className="space-y-2">
                                {analysis.expiringItems.map((item, index) => (
                                    <div key={index} className="flex justify-between items-center p-3 bg-white rounded-md">
                                        <span className="font-medium">{item.itemName}</span>
                                        <span className="text-sm text-gray-600">
                                            Expires in {item.daysUntilExpiry} days ({item.expiryDate})
                                        </span>
                                    </div>
                                ))}
                            </div>
                        </div>
                    )}

                    {/* Recommendations */}
                    {analysis.recommendations && analysis.recommendations.length > 0 && (
                        <div className="bg-white rounded-lg shadow-md p-6">
                            <h2 className="text-xl font-semibold mb-4">Recommendations</h2>
                            <ul className="list-disc list-inside space-y-2">
                                {analysis.recommendations.map((rec, index) => (
                                    <li key={index} className="text-gray-700">{rec}</li>
                                ))}
                            </ul>
                        </div>
                    )}
                </div>
            )}
        </div>
    );
};

export default MedicalKitChecker;
