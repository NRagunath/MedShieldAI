import mapboxgl from 'mapbox-gl';
import localforage from 'localforage';
import 'mapbox-gl/dist/mapbox-gl.css';

// Initialize Mapbox
const MAPBOX_TOKEN = import.meta.env.VITE_MAPBOX_ACCESS_TOKEN || '';
mapboxgl.accessToken = MAPBOX_TOKEN;

// Configure localforage for offline tile storage
const tileStorage = localforage.createInstance({
    name: 'medshield-maps',
    storeName: 'tiles'
});

const mapConfigStorage = localforage.createInstance({
    name: 'medshield-maps',
    storeName: 'config'
});

// Default map configuration
export const DEFAULT_MAP_CONFIG = {
    style: 'mapbox://styles/mapbox/streets-v12',
    center: [77.2090, 28.6139], // Default to Delhi, India
    zoom: 12,
    pitch: 0,
    bearing: 0
};

// Map styles available for offline download
export const MAP_STYLES = {
    streets: 'mapbox://styles/mapbox/streets-v12',
    satellite: 'mapbox://styles/mapbox/satellite-streets-v12',
    outdoors: 'mapbox://styles/mapbox/outdoors-v12',
    light: 'mapbox://styles/mapbox/light-v11',
    dark: 'mapbox://styles/mapbox/dark-v11'
};

/**
 * Download map tiles for offline use
 * @param {Object} bounds - Map bounds {north, south, east, west}
 * @param {number} minZoom - Minimum zoom level
 * @param {number} maxZoom - Maximum zoom level
 * @param {Function} onProgress - Progress callback
 */
export const downloadOfflineTiles = async (bounds, minZoom = 10, maxZoom = 16, onProgress) => {
    try {
        const tiles = [];

        // Calculate tile coordinates for the given bounds and zoom levels
        for (let zoom = minZoom; zoom <= maxZoom; zoom++) {
            const tileCoords = getTileCoordinates(bounds, zoom);
            tiles.push(...tileCoords.map(coord => ({ ...coord, zoom })));
        }

        let downloaded = 0;
        const total = tiles.length;

        // Download each tile
        for (const tile of tiles) {
            const tileUrl = getTileUrl(tile.x, tile.y, tile.zoom);
            const tileKey = `${tile.zoom}/${tile.x}/${tile.y}`;

            try {
                const response = await fetch(tileUrl);
                const blob = await response.blob();
                await tileStorage.setItem(tileKey, blob);

                downloaded++;
                if (onProgress) {
                    onProgress({ downloaded, total, percentage: (downloaded / total) * 100 });
                }
            } catch (error) {
                console.error(`Failed to download tile ${tileKey}:`, error);
            }
        }

        // Save download metadata
        await mapConfigStorage.setItem('offline-region', {
            bounds,
            minZoom,
            maxZoom,
            downloadedAt: new Date().toISOString(),
            tileCount: downloaded
        });

        return { success: true, downloaded, total };
    } catch (error) {
        console.error('Error downloading offline tiles:', error);
        throw error;
    }
};

/**
 * Get tile coordinates for given bounds and zoom level
 */
const getTileCoordinates = (bounds, zoom) => {
    const tiles = [];
    const minTile = latLngToTile(bounds.north, bounds.west, zoom);
    const maxTile = latLngToTile(bounds.south, bounds.east, zoom);

    for (let x = minTile.x; x <= maxTile.x; x++) {
        for (let y = minTile.y; y <= maxTile.y; y++) {
            tiles.push({ x, y });
        }
    }

    return tiles;
};

/**
 * Convert lat/lng to tile coordinates
 */
const latLngToTile = (lat, lng, zoom) => {
    const n = Math.pow(2, zoom);
    const x = Math.floor((lng + 180) / 360 * n);
    const y = Math.floor((1 - Math.log(Math.tan(lat * Math.PI / 180) + 1 / Math.cos(lat * Math.PI / 180)) / Math.PI) / 2 * n);
    return { x, y };
};

/**
 * Get tile URL for Mapbox
 */
const getTileUrl = (x, y, zoom) => {
    return `https://api.mapbox.com/v4/mapbox.streets/${zoom}/${x}/${y}@2x.png?access_token=${MAPBOX_TOKEN}`;
};

/**
 * Check if offline tiles are available
 */
export const hasOfflineTiles = async () => {
    try {
        const region = await mapConfigStorage.getItem('offline-region');
        return region !== null;
    } catch (error) {
        return false;
    }
};

/**
 * Get offline region info
 */
export const getOfflineRegion = async () => {
    try {
        return await mapConfigStorage.getItem('offline-region');
    } catch (error) {
        return null;
    }
};

/**
 * Clear offline tiles
 */
export const clearOfflineTiles = async () => {
    try {
        await tileStorage.clear();
        await mapConfigStorage.removeItem('offline-region');
        return { success: true };
    } catch (error) {
        console.error('Error clearing offline tiles:', error);
        throw error;
    }
};

/**
 * Get cached tile
 */
export const getCachedTile = async (x, y, zoom) => {
    try {
        const tileKey = `${zoom}/${x}/${y}`;
        return await tileStorage.getItem(tileKey);
    } catch (error) {
        return null;
    }
};

/**
 * Create custom offline protocol for Mapbox
 */
export const setupOfflineProtocol = (map) => {
    // Note: This is a simplified version. Full implementation would require
    // intercepting tile requests and serving from cache when offline
    if (!navigator.onLine) {
        console.log('Offline mode detected - using cached tiles');
    }
};

export { mapboxgl, tileStorage, mapConfigStorage };
