export interface GeoCoordinates {
  longitude: number
  latitude: number
}

const PI = Math.PI
const AXIS = 6378245.0
const ECCENTRICITY_SQUARED = 0.00669342162296594323

function outsideChina({ longitude, latitude }: GeoCoordinates) {
  return longitude < 72.004 || longitude > 137.8347 || latitude < 0.8293 || latitude > 55.8271
}

function transformLatitude(longitude: number, latitude: number) {
  let value = -100 + 2 * longitude + 3 * latitude + 0.2 * latitude * latitude + 0.1 * longitude * latitude + 0.2 * Math.sqrt(Math.abs(longitude))
  value += (20 * Math.sin(6 * longitude * PI) + 20 * Math.sin(2 * longitude * PI)) * 2 / 3
  value += (20 * Math.sin(latitude * PI) + 40 * Math.sin(latitude / 3 * PI)) * 2 / 3
  return value + (160 * Math.sin(latitude / 12 * PI) + 320 * Math.sin(latitude * PI / 30)) * 2 / 3
}

function transformLongitude(longitude: number, latitude: number) {
  let value = 300 + longitude + 2 * latitude + 0.1 * longitude * longitude + 0.1 * longitude * latitude + 0.1 * Math.sqrt(Math.abs(longitude))
  value += (20 * Math.sin(6 * longitude * PI) + 20 * Math.sin(2 * longitude * PI)) * 2 / 3
  value += (20 * Math.sin(longitude * PI) + 40 * Math.sin(longitude / 3 * PI)) * 2 / 3
  return value + (150 * Math.sin(longitude / 12 * PI) + 300 * Math.sin(longitude / 30 * PI)) * 2 / 3
}

/** Browser geolocation uses WGS-84; AMap renders GCJ-02. */
export function wgs84ToGcj02(point: GeoCoordinates): GeoCoordinates {
  if (outsideChina(point)) return point
  const longitude = point.longitude - 105
  const latitude = point.latitude - 35
  const latitudeDelta = transformLatitude(longitude, latitude)
  const longitudeDelta = transformLongitude(longitude, latitude)
  const radians = point.latitude / 180 * PI
  const magic = 1 - ECCENTRICITY_SQUARED * Math.sin(radians) * Math.sin(radians)
  const rootMagic = Math.sqrt(magic)
  return {
    longitude: point.longitude + longitudeDelta * 180 / (AXIS / rootMagic * Math.cos(radians) * PI),
    latitude: point.latitude + latitudeDelta * 180 / ((AXIS * (1 - ECCENTRICITY_SQUARED)) / (magic * rootMagic) * PI),
  }
}

export function gcj02ToWgs84(point: GeoCoordinates): GeoCoordinates {
  if (outsideChina(point)) return point
  const converted = wgs84ToGcj02(point)
  return {
    longitude: point.longitude * 2 - converted.longitude,
    latitude: point.latitude * 2 - converted.latitude,
  }
}

export function roundedCoordinates(point: GeoCoordinates): GeoCoordinates {
  return {
    longitude: Number(point.longitude.toFixed(6)),
    latitude: Number(point.latitude.toFixed(6)),
  }
}
