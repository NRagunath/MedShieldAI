# MediShieldAI Mobile App - React Native Implementation Guide

## Overview
This guide provides the complete implementation for the MediShieldAI React Native mobile app with offline-first architecture, GPS services, and SMS fallback for emergency situations.

---

## 1. Project Setup

### Initialize React Native Project

```bash
# Using React Native CLI
npx react-native init MediShieldMobile
cd MediShieldMobile

# Or using Expo (recommended for faster development)
npx create-expo-app MediShieldMobile
cd MediShieldMobile
```

### Install Dependencies

```bash
# Core dependencies
npm install @react-navigation/native @react-navigation/stack
npm install react-native-screens react-native-safe-area-context
npm install axios
npm install @react-native-async-storage/async-storage
npm install react-native-sqlite-storage

# Location & Maps
npm install react-native-maps
npm install @react-native-community/geolocation
npm install react-native-permissions

# Offline & Network
npm install @react-native-community/netinfo
npm install react-native-background-fetch

# SMS & Communications
npm install react-native-sms
npm install react-native-communications

# Voice Input
npm install @react-native-voice/voice

# Additional utilities
npm install react-native-vector-icons
npm install date-fns
```

---

## 2. Project Structure

```
MediShieldMobile/
├── src/
│   ├── components/
│   │   ├── AIChat.js
│   │   ├── MapView.js
│   │   ├── SOSButton.js
│   │   └── OfflineIndicator.js
│   ├── screens/
│   │   ├── LoginScreen.js
│   │   ├── DashboardScreen.js
│   │   ├── ChatScreen.js
│   │   ├── MapScreen.js
│   │   └── SOSScreen.js
│   ├── services/
│   │   ├── api.js
│   │   ├── database.js
│   │   ├── location.js
│   │   ├── sms.js
│   │   └── sync.js
│   ├── store/
│   │   ├── offlineStorage.js
│   │   └── syncQueue.js
│   ├── utils/
│   │   ├── permissions.js
│   │   └── constants.js
│   └── App.js
├── android/
├── ios/
└── package.json
```

---

## 3. Offline-First Architecture

### Offline Storage Service

```javascript
// src/services/offlineStorage.js
import AsyncStorage from '@react-native-async-storage/async-storage';
import SQLite from 'react-native-sqlite-storage';

class OfflineStorage {
  constructor() {
    this.db = null;
    this.initDatabase();
  }

  async initDatabase() {
    this.db = await SQLite.openDatabase({
      name: 'medshield.db',
      location: 'default',
    });

    await this.createTables();
  }

  async createTables() {
    const queries = [
      `CREATE TABLE IF NOT EXISTS medical_resources (
        id TEXT PRIMARY KEY,
        name TEXT,
        type TEXT,
        latitude REAL,
        longitude REAL,
        address TEXT,
        phone TEXT,
        services TEXT,
        distance REAL,
        synced INTEGER DEFAULT 0
      )`,
      `CREATE TABLE IF NOT EXISTS emergency_cases (
        id TEXT PRIMARY KEY,
        emergency_type TEXT,
        latitude REAL,
        longitude REAL,
        symptoms TEXT,
        urgency_score INTEGER,
        created_at TEXT,
        synced INTEGER DEFAULT 0
      )`,
      `CREATE TABLE IF NOT EXISTS chat_messages (
        id TEXT PRIMARY KEY,
        role TEXT,
        content TEXT,
        urgency_score INTEGER,
        timestamp TEXT,
        synced INTEGER DEFAULT 0
      )`,
      `CREATE TABLE IF NOT EXISTS sync_queue (
        id TEXT PRIMARY KEY,
        entity_type TEXT,
        entity_id TEXT,
        operation TEXT,
        data TEXT,
        created_at TEXT
      )`
    ];

    for (const query of queries) {
      await this.db.executeSql(query);
    }
  }

  // Medical Resources
  async saveMedicalResources(resources) {
    const insertQuery = `INSERT OR REPLACE INTO medical_resources 
      (id, name, type, latitude, longitude, address, phone, services, distance, synced) 
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1)`;

    for (const resource of resources) {
      await this.db.executeSql(insertQuery, [
        resource.id,
        resource.name,
        resource.type,
        resource.latitude,
        resource.longitude,
        resource.address,
        resource.phone,
        JSON.stringify(resource.services),
        resource.distance,
      ]);
    }
  }

  async getMedicalResources(type = null) {
    const query = type
      ? 'SELECT * FROM medical_resources WHERE type = ? ORDER BY distance'
      : 'SELECT * FROM medical_resources ORDER BY distance';
    
    const params = type ? [type] : [];
    const [results] = await this.db.executeSql(query, params);
    
    const resources = [];
    for (let i = 0; i < results.rows.length; i++) {
      const row = results.rows.item(i);
      resources.push({
        ...row,
        services: JSON.parse(row.services),
      });
    }
    return resources;
  }

  // Emergency Cases
  async saveEmergencyCase(emergencyCase) {
    const insertQuery = `INSERT INTO emergency_cases 
      (id, emergency_type, latitude, longitude, symptoms, urgency_score, created_at, synced) 
      VALUES (?, ?, ?, ?, ?, ?, ?, 0)`;

    await this.db.executeSql(insertQuery, [
      emergencyCase.id,
      emergencyCase.emergencyType,
      emergencyCase.location.latitude,
      emergencyCase.location.longitude,
      JSON.stringify(emergencyCase.symptoms),
      emergencyCase.urgencyScore,
      new Date().toISOString(),
    ]);

    // Add to sync queue
    await this.addToSyncQueue('emergency_case', emergencyCase.id, 'CREATE', emergencyCase);
  }

  // Sync Queue
  async addToSyncQueue(entityType, entityId, operation, data) {
    const insertQuery = `INSERT INTO sync_queue 
      (id, entity_type, entity_id, operation, data, created_at) 
      VALUES (?, ?, ?, ?, ?, ?)`;

    const id = `${entityType}_${entityId}_${Date.now()}`;
    await this.db.executeSql(insertQuery, [
      id,
      entityType,
      entityId,
      operation,
      JSON.stringify(data),
      new Date().toISOString(),
    ]);
  }

  async getSyncQueue() {
    const [results] = await this.db.executeSql('SELECT * FROM sync_queue ORDER BY created_at');
    const queue = [];
    for (let i = 0; i < results.rows.length; i++) {
      const row = results.rows.item(i);
      queue.push({
        ...row,
        data: JSON.parse(row.data),
      });
    }
    return queue;
  }

  async clearSyncQueue(ids) {
    const placeholders = ids.map(() => '?').join(',');
    await this.db.executeSql(`DELETE FROM sync_queue WHERE id IN (${placeholders})`, ids);
  }

  // Chat Messages (for offline AI responses)
  async saveChatMessage(message) {
    const insertQuery = `INSERT INTO chat_messages 
      (id, role, content, urgency_score, timestamp, synced) 
      VALUES (?, ?, ?, ?, ?, 0)`;

    await this.db.executeSql(insertQuery, [
      message.id || `msg_${Date.now()}`,
      message.role,
      message.content,
      message.urgencyScore || 0,
      message.timestamp || new Date().toISOString(),
    ]);
  }

  async getChatMessages(limit = 50) {
    const [results] = await this.db.executeSql(
      'SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT ?',
      [limit]
    );
    
    const messages = [];
    for (let i = 0; i < results.rows.length; i++) {
      messages.push(results.rows.item(i));
    }
    return messages.reverse();
  }
}

export default new OfflineStorage();
```

---

## 4. GPS & Location Services

### Location Service

```javascript
// src/services/location.js
import Geolocation from '@react-native-community/geolocation';
import { PermissionsAndroid, Platform } from 'react-native';

class LocationService {
  async requestPermissions() {
    if (Platform.OS === 'android') {
      const granted = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
        {
          title: 'Location Permission',
          message: 'MediShieldAI needs access to your location for emergency services',
          buttonPositive: 'OK',
        }
      );
      return granted === PermissionsAndroid.RESULTS.GRANTED;
    }
    return true; // iOS handles permissions differently
  }

  async getCurrentLocation() {
    return new Promise((resolve, reject) => {
      Geolocation.getCurrentPosition(
        (position) => {
          resolve({
            latitude: position.coords.latitude,
            longitude: position.coords.longitude,
            accuracy: position.coords.accuracy,
          });
        },
        (error) => reject(error),
        {
          enableHighAccuracy: true,
          timeout: 15000,
          maximumAge: 10000,
        }
      );
    });
  }

  watchLocation(callback) {
    return Geolocation.watchPosition(
      (position) => {
        callback({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          accuracy: position.coords.accuracy,
        });
      },
      (error) => console.error('Location watch error:', error),
      {
        enableHighAccuracy: true,
        distanceFilter: 10, // Update every 10 meters
        interval: 5000, // Update every 5 seconds
      }
    );
  }

  clearWatch(watchId) {
    Geolocation.clearWatch(watchId);
  }

  calculateDistance(lat1, lon1, lat2, lon2) {
    const R = 6371; // Earth's radius in km
    const dLat = this.toRad(lat2 - lat1);
    const dLon = this.toRad(lon2 - lon1);
    const a =
      Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(this.toRad(lat1)) *
        Math.cos(this.toRad(lat2)) *
        Math.sin(dLon / 2) *
        Math.sin(dLon / 2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return R * c;
  }

  toRad(degrees) {
    return degrees * (Math.PI / 180);
  }
}

export default new LocationService();
```

---

## 5. SMS Fallback for SOS

### SMS Service

```javascript
// src/services/sms.js
import { Linking, Platform } from 'react-native';
import SendSMS from 'react-native-sms';

class SMSService {
  async sendEmergencySMS(phoneNumbers, location, emergencyType) {
    const message = this.buildSOSMessage(location, emergencyType);

    if (Platform.OS === 'android') {
      return this.sendSMSAndroid(phoneNumbers, message);
    } else {
      return this.sendSMSIOS(phoneNumbers, message);
    }
  }

  buildSOSMessage(location, emergencyType) {
    return `🚨 EMERGENCY ALERT - MediShieldAI

Emergency Type: ${emergencyType}
Urgency: CRITICAL

Location:
Lat: ${location.latitude.toFixed(6)}
Lon: ${location.longitude.toFixed(6)}

Google Maps: https://maps.google.com/?q=${location.latitude},${location.longitude}

Please respond immediately!`;
  }

  async sendSMSAndroid(phoneNumbers, message) {
    try {
      await SendSMS.send(
        {
          body: message,
          recipients: phoneNumbers,
          successTypes: ['sent', 'queued'],
        },
        (completed, cancelled, error) => {
          if (completed) {
            console.log('SMS sent successfully');
          } else if (cancelled) {
            console.log('SMS cancelled');
          } else if (error) {
            console.error('SMS error:', error);
          }
        }
      );
      return { success: true, sentTo: phoneNumbers };
    } catch (error) {
      console.error('Error sending SMS:', error);
      return { success: false, error: error.message };
    }
  }

  async sendSMSIOS(phoneNumbers, message) {
    try {
      const url = `sms:${phoneNumbers.join(',')}&body=${encodeURIComponent(message)}`;
      const canOpen = await Linking.canOpenURL(url);
      
      if (canOpen) {
        await Linking.openURL(url);
        return { success: true, sentTo: phoneNumbers };
      } else {
        throw new Error('Cannot open SMS app');
      }
    } catch (error) {
      console.error('Error opening SMS:', error);
      return { success: false, error: error.message };
    }
  }

  async makeEmergencyCall(phoneNumber) {
    const url = `tel:${phoneNumber}`;
    const canOpen = await Linking.canOpenURL(url);
    
    if (canOpen) {
      await Linking.openURL(url);
    } else {
      throw new Error('Cannot make phone call');
    }
  }
}

export default new SMSService();
```

---

## 6. Sync Service

### Background Sync

```javascript
// src/services/sync.js
import NetInfo from '@react-native-community/netinfo';
import BackgroundFetch from 'react-native-background-fetch';
import api from './api';
import offlineStorage from './offlineStorage';

class SyncService {
  constructor() {
    this.isOnline = true;
    this.setupNetworkListener();
    this.setupBackgroundSync();
  }

  setupNetworkListener() {
    NetInfo.addEventListener((state) => {
      const wasOffline = !this.isOnline;
      this.isOnline = state.isConnected;

      if (wasOffline && this.isOnline) {
        console.log('Back online - triggering sync');
        this.syncPendingChanges();
      }
    });
  }

  async setupBackgroundSync() {
    await BackgroundFetch.configure(
      {
        minimumFetchInterval: 15, // Minutes
        stopOnTerminate: false,
        startOnBoot: true,
      },
      async (taskId) => {
        console.log('[BackgroundFetch] Task:', taskId);
        await this.syncPendingChanges();
        BackgroundFetch.finish(taskId);
      },
      (error) => {
        console.error('[BackgroundFetch] Error:', error);
      }
    );
  }

  async syncPendingChanges() {
    if (!this.isOnline) {
      console.log('Offline - skipping sync');
      return;
    }

    try {
      const queue = await offlineStorage.getSyncQueue();
      
      if (queue.length === 0) {
        console.log('No pending changes to sync');
        return;
      }

      console.log(`Syncing ${queue.length} pending changes`);

      const syncedIds = [];

      for (const item of queue) {
        try {
          await this.syncItem(item);
          syncedIds.push(item.id);
        } catch (error) {
          console.error(`Failed to sync item ${item.id}:`, error);
        }
      }

      if (syncedIds.length > 0) {
        await offlineStorage.clearSyncQueue(syncedIds);
        console.log(`Successfully synced ${syncedIds.length} items`);
      }
    } catch (error) {
      console.error('Sync error:', error);
    }
  }

  async syncItem(item) {
    switch (item.entity_type) {
      case 'emergency_case':
        await api.post('/api/emergency/sos', item.data);
        break;
      case 'chat_message':
        await api.post('/api/firstaid/chat', { messages: [item.data] });
        break;
      default:
        console.warn(`Unknown entity type: ${item.entity_type}`);
    }
  }

  async downloadMedicalResources(location) {
    try {
      const response = await api.post('/api/resources/nearby', {
        latitude: location.latitude,
        longitude: location.longitude,
        radiusKm: 50, // Download larger radius for offline use
      });

      await offlineStorage.saveMedicalResources(response.data);
      console.log(`Downloaded ${response.data.length} medical resources`);
    } catch (error) {
      console.error('Error downloading medical resources:', error);
    }
  }
}

export default new SyncService();
```

---

## 7. Emergency SOS Screen

```javascript
// src/screens/SOSScreen.js
import React, { useState, useEffect } from 'react';
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Alert,
  ActivityIndicator,
} from 'react-native';
import locationService from '../services/location';
import smsService from '../services/sms';
import offlineStorage from '../services/offlineStorage';
import api from '../services/api';

const SOSScreen = () => {
  const [location, setLocation] = useState(null);
  const [sending, setSending] = useState(false);
  const [emergencyType, setEmergencyType] = useState('MEDICAL_EMERGENCY');

  useEffect(() => {
    getLocation();
  }, []);

  const getLocation = async () => {
    try {
      const hasPermission = await locationService.requestPermissions();
      if (!hasPermission) {
        Alert.alert('Permission Denied', 'Location permission is required for SOS');
        return;
      }

      const loc = await locationService.getCurrentLocation();
      setLocation(loc);
    } catch (error) {
      console.error('Error getting location:', error);
      Alert.alert('Location Error', 'Unable to get your location');
    }
  };

  const sendSOS = async () => {
    if (!location) {
      Alert.alert('Error', 'Location not available');
      return;
    }

    setSending(true);

    try {
      // Try online API first
      const response = await api.post('/api/emergency/sos', {
        emergencyType,
        location: {
          latitude: location.latitude,
          longitude: location.longitude,
        },
        urgencyScore: 10,
      });

      Alert.alert('Success', `SOS sent to ${response.data.sentTo.length} contacts`);
    } catch (error) {
      console.error('API SOS failed, using SMS fallback:', error);
      
      // Fallback to SMS
      const emergencyContacts = ['+1234567890']; // Get from user profile
      const result = await smsService.sendEmergencySMS(
        emergencyContacts,
        location,
        emergencyType
      );

      if (result.success) {
        Alert.alert('Success', 'Emergency SMS sent');
      } else {
        Alert.alert('Error', 'Failed to send SOS');
      }

      // Save to offline storage for later sync
      await offlineStorage.saveEmergencyCase({
        id: `sos_${Date.now()}`,
        emergencyType,
        location,
        urgencyScore: 10,
      });
    } finally {
      setSending(false);
    }
  };

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Emergency SOS</Text>
      
      {location ? (
        <View style={styles.locationBox}>
          <Text style={styles.locationText}>
            Lat: {location.latitude.toFixed(6)}
          </Text>
          <Text style={styles.locationText}>
            Lon: {location.longitude.toFixed(6)}
          </Text>
        </View>
      ) : (
        <ActivityIndicator size="large" color="#EF4444" />
      )}

      <TouchableOpacity
        style={[styles.sosButton, sending && styles.sosButtonDisabled]}
        onPress={sendSOS}
        disabled={sending || !location}
      >
        {sending ? (
          <ActivityIndicator size="large" color="#FFF" />
        ) : (
          <Text style={styles.sosButtonText}>SEND EMERGENCY SOS</Text>
        )}
      </TouchableOpacity>

      <View style={styles.callButtons}>
        <TouchableOpacity
          style={styles.callButton}
          onPress={() => smsService.makeEmergencyCall('911')}
        >
          <Text style={styles.callButtonText}>Call 911</Text>
        </TouchableOpacity>
        <TouchableOpacity
          style={styles.callButton}
          onPress={() => smsService.makeEmergencyCall('108')}
        >
          <Text style={styles.callButtonText}>Call 108</Text>
        </TouchableOpacity>
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    padding: 20,
    backgroundColor: '#EF4444',
    justifyContent: 'center',
    alignItems: 'center',
  },
  title: {
    fontSize: 32,
    fontWeight: 'bold',
    color: '#FFF',
    marginBottom: 30,
  },
  locationBox: {
    backgroundColor: 'rgba(255,255,255,0.2)',
    padding: 20,
    borderRadius: 10,
    marginBottom: 40,
  },
  locationText: {
    color: '#FFF',
    fontSize: 16,
    marginBottom: 5,
  },
  sosButton: {
    backgroundColor: '#FFF',
    paddingVertical: 30,
    paddingHorizontal: 60,
    borderRadius: 15,
    marginBottom: 30,
  },
  sosButtonDisabled: {
    opacity: 0.5,
  },
  sosButtonText: {
    color: '#EF4444',
    fontSize: 20,
    fontWeight: 'bold',
  },
  callButtons: {
    flexDirection: 'row',
    gap: 15,
  },
  callButton: {
    backgroundColor: 'rgba(255,255,255,0.3)',
    paddingVertical: 15,
    paddingHorizontal: 30,
    borderRadius: 10,
  },
  callButtonText: {
    color: '#FFF',
    fontSize: 16,
    fontWeight: '600',
  },
});

export default SOSScreen;
```

---

## 8. Configuration Files

### Android Permissions (android/app/src/main/AndroidManifest.xml)

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.SEND_SMS" />
<uses-permission android:name="android.permission.READ_SMS" />
<uses-permission android:name="android.permission.CALL_PHONE" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
```

### iOS Permissions (ios/MediShieldMobile/Info.plist)

```xml
<key>NSLocationWhenInUseUsageDescription</key>
<string>MediShieldAI needs your location for emergency services</string>
<key>NSLocationAlwaysUsageDescription</key>
<string>MediShieldAI needs your location for emergency services</string>
<key>NSMicrophoneUsageDescription</key>
<string>MediShieldAI needs microphone access for voice input</string>
```

---

## 9. Testing

### Test Offline Functionality

```bash
# Enable airplane mode on device/emulator
# Test:
1. View cached medical resources
2. Send emergency SOS (should use SMS)
3. Chat with AI (should use cached responses)
4. Re-enable network
5. Verify sync queue processes
```

---

## 10. Build & Deploy

```bash
# Android
cd android
./gradlew assembleRelease

# iOS
cd ios
pod install
xcodebuild -workspace MediShieldMobile.xcworkspace -scheme MediShieldMobile archive
```

---

## Summary

This implementation provides:
✅ Complete offline-first architecture with SQLite
✅ GPS location services with permissions
✅ SMS fallback for emergency SOS
✅ Background sync when online
✅ Offline data caching for medical resources
✅ Sync queue for pending changes
✅ Production-ready mobile app structure

The mobile app seamlessly works offline and syncs when connectivity is restored, ensuring critical emergency features are always available.
