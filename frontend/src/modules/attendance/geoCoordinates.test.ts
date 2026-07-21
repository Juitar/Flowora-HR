import { describe, expect, it } from 'vitest'
import { gcj02ToWgs84, wgs84ToGcj02 } from './geoCoordinates'
import { syncMapPreview } from './components/AttendanceMapPicker'

describe('attendance GPS coordinate conversion', () => {
  it('converts a Beijing point between browser WGS-84 and AMap GCJ-02', () => {
    const wgs84 = { longitude: 116.397428, latitude: 39.90923 }
    const gcj02 = wgs84ToGcj02(wgs84)

    expect(gcj02.longitude).not.toBe(wgs84.longitude)
    expect(gcj02.latitude).not.toBe(wgs84.latitude)
    expect(gcj02ToWgs84(gcj02).longitude).toBeCloseTo(wgs84.longitude, 5)
    expect(gcj02ToWgs84(gcj02).latitude).toBeCloseTo(wgs84.latitude, 5)
  })

  it('does not transform coordinates outside mainland China', () => {
    const point = { longitude: 2.3522, latitude: 48.8566 }
    expect(wgs84ToGcj02(point)).toEqual(point)
    expect(gcj02ToWgs84(point)).toEqual(point)
  })

  it('updates the marker and geofence circle together after selecting a point', () => {
    const positions: Array<[number, number]> = []
    const centers: Array<[number, number]> = []
    const radii: number[] = []

    syncMapPreview({ longitude: 116.397428, latitude: 39.90923 }, 200, {
      marker: { setPosition: (position) => positions.push(position) },
      circle: { setCenter: (center) => centers.push(center), setRadius: (radius) => radii.push(radius) },
    })

    expect(positions).toHaveLength(1)
    expect(centers).toEqual(positions)
    expect(radii).toEqual([200])
  })
})
