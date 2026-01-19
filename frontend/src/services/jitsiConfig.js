/**
 * Jitsi Meet Configuration
 */

// Jitsi domain from environment or use public server
export const JITSI_DOMAIN = import.meta.env.VITE_JITSI_DOMAIN || 'meet.jit.si';
export const JITSI_APP_ID = import.meta.env.VITE_JITSI_APP_ID || '';

/**
 * Default Jitsi configuration options
 */
export const DEFAULT_JITSI_OPTIONS = {
    roomName: '',
    width: '100%',
    height: '100%',
    parentNode: null,
    configOverwrite: {
        startWithAudioMuted: false,
        startWithVideoMuted: false,
        enableWelcomePage: false,
        prejoinPageEnabled: false,
        disableDeepLinking: true,
        enableClosePage: false,
        toolbarButtons: [
            'microphone',
            'camera',
            'closedcaptions',
            'desktop',
            'fullscreen',
            'fodeviceselection',
            'hangup',
            'chat',
            'recording',
            'livestreaming',
            'etherpad',
            'sharedvideo',
            'settings',
            'raisehand',
            'videoquality',
            'filmstrip',
            'stats',
            'shortcuts',
            'tileview',
            'videobackgroundblur',
            'download',
            'help',
            'mute-everyone'
        ]
    },
    interfaceConfigOverwrite: {
        DISABLE_JOIN_LEAVE_NOTIFICATIONS: true,
        SHOW_JITSI_WATERMARK: false,
        SHOW_WATERMARK_FOR_GUESTS: false,
        TOOLBAR_ALWAYS_VISIBLE: false,
        DEFAULT_REMOTE_DISPLAY_NAME: 'Participant',
        MOBILE_APP_PROMO: false
    }
};

/**
 * Generate unique room name
 * @param {string} prefix - Room name prefix (e.g., 'consultation', 'emergency')
 * @param {string|number} id - Unique identifier (appointment ID, etc.)
 */
export const generateRoomName = (prefix = 'medshield', id = null) => {
    const timestamp = Date.now();
    const randomStr = Math.random().toString(36).substring(2, 8);
    const roomId = id || randomStr;
    return `${prefix}-${roomId}-${timestamp}`;
};

/**
 * Create Jitsi configuration for a specific user
 * @param {string} roomName - Room name
 * @param {Object} user - User object with name and email
 * @param {Object} customOptions - Custom Jitsi options
 */
export const createJitsiConfig = (roomName, user, customOptions = {}) => {
    return {
        ...DEFAULT_JITSI_OPTIONS,
        roomName,
        userInfo: {
            displayName: user.name || 'Guest',
            email: user.email || ''
        },
        ...customOptions
    };
};

/**
 * Get Jitsi iframe URL
 * @param {string} roomName - Room name
 * @param {Object} options - Additional URL parameters
 */
export const getJitsiIframeUrl = (roomName, options = {}) => {
    const params = new URLSearchParams({
        ...options,
        '#config.startWithAudioMuted': options.audioMuted || false,
        '#config.startWithVideoMuted': options.videoMuted || false
    });

    return `https://${JITSI_DOMAIN}/${roomName}?${params.toString()}`;
};

/**
 * Jitsi event handlers
 */
export const JITSI_EVENTS = {
    VIDEO_CONFERENCE_JOINED: 'videoConferenceJoined',
    VIDEO_CONFERENCE_LEFT: 'videoConferenceLeft',
    PARTICIPANT_JOINED: 'participantJoined',
    PARTICIPANT_LEFT: 'participantLeft',
    AUDIO_MUTE_STATUS_CHANGED: 'audioMuteStatusChanged',
    VIDEO_MUTE_STATUS_CHANGED: 'videoMuteStatusChanged',
    SCREEN_SHARING_STATUS_CHANGED: 'screenSharingStatusChanged',
    READY_TO_CLOSE: 'readyToClose',
    ERROR_OCCURRED: 'errorOccurred'
};

/**
 * Parse room name to extract metadata
 * @param {string} roomName - Room name
 */
export const parseRoomName = (roomName) => {
    const parts = roomName.split('-');
    return {
        prefix: parts[0],
        id: parts[1],
        timestamp: parts[2] ? parseInt(parts[2]) : null
    };
};

/**
 * Validate room name format
 * @param {string} roomName - Room name to validate
 */
export const isValidRoomName = (roomName) => {
    if (!roomName || typeof roomName !== 'string') return false;
    // Room name should be alphanumeric with hyphens
    return /^[a-zA-Z0-9-]+$/.test(roomName);
};

export default {
    JITSI_DOMAIN,
    JITSI_APP_ID,
    DEFAULT_JITSI_OPTIONS,
    generateRoomName,
    createJitsiConfig,
    getJitsiIframeUrl,
    JITSI_EVENTS,
    parseRoomName,
    isValidRoomName
};
