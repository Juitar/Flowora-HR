import { AimOutlined, EnvironmentOutlined } from '@ant-design/icons'
import { Alert, Button, Spin, message } from 'antd'
import { useEffect, useRef, useState } from 'react'
import { gcj02ToWgs84, roundedCoordinates, wgs84ToGcj02, type GeoCoordinates } from '../geoCoordinates'

interface AMapInstance {
  setCenter: (center: [number, number]) => void
  setZoom: (zoom: number) => void
  on: (eventName: string, listener: (event: { lnglat: { getLng: () => number; getLat: () => number } }) => void) => void
  destroy: () => void
}

interface AMapConstructor {
  Map: new (container: HTMLDivElement, options: Record<string, unknown>) => AMapInstance
  Marker: new (options: Record<string, unknown>) => { setPosition: (position: [number, number]) => void; setMap: (map: AMapInstance) => void }
  Circle: new (options: Record<string, unknown>) => { setCenter: (center: [number, number]) => void; setRadius: (radius: number) => void; setMap: (map: AMapInstance) => void }
}

declare global {
  interface Window { AMap?: AMapConstructor }
}

let amapLoader: Promise<AMapConstructor> | undefined

function loadAMap(): Promise<AMapConstructor> {
  if (window.AMap) return Promise.resolve(window.AMap)
  if (amapLoader) return amapLoader
  const key = (import.meta.env as ImportMetaEnv & { VITE_AMAP_WEB_KEY?: string }).VITE_AMAP_WEB_KEY
  if (!key) return Promise.reject(new Error('未配置高德地图 Key'))
  amapLoader = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(key)}`
    script.async = true
    script.onload = () => window.AMap ? resolve(window.AMap) : reject(new Error('高德地图脚本未正确加载'))
    script.onerror = () => reject(new Error('高德地图加载失败，请检查网络、域名白名单或浏览器拦截设置'))
    document.head.appendChild(script)
  })
  return amapLoader
}

function positionOf(point: GeoCoordinates) {
  const gcj02 = wgs84ToGcj02(point)
  return [gcj02.longitude, gcj02.latitude] as [number, number]
}

export function syncMapPreview(point: GeoCoordinates, radiusMeters: number, preview: {
  marker?: { setPosition: (position: [number, number]) => void }
  circle?: { setCenter: (center: [number, number]) => void; setRadius: (radius: number) => void }
}) {
  const position = positionOf(point)
  preview.marker?.setPosition(position)
  preview.circle?.setCenter(position)
  preview.circle?.setRadius(radiusMeters)
}

export function AttendanceMapPicker({ value, radiusMeters, onChange }: {
  value: GeoCoordinates
  radiusMeters: number
  onChange: (point: GeoCoordinates) => void
}) {
  const elementRef = useRef<HTMLDivElement>(null)
  const mapRef = useRef<AMapInstance>()
  const markerRef = useRef<{ setPosition: (position: [number, number]) => void }>()
  const circleRef = useRef<{ setCenter: (center: [number, number]) => void; setRadius: (radius: number) => void }>()
  const onChangeRef = useRef(onChange)
  const radiusRef = useRef(radiusMeters)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string>()
  const [locating, setLocating] = useState(false)

  const selectPoint = (point: GeoCoordinates) => {
    const selected = roundedCoordinates(point)
    onChangeRef.current(selected)
    syncMapPreview(selected, radiusRef.current, { marker: markerRef.current, circle: circleRef.current })
  }

  useEffect(() => {
    let disposed = false
    void loadAMap().then((AMap) => {
      if (disposed || !elementRef.current) return
      const map = new AMap.Map(elementRef.current, { zoom: 15, center: positionOf(value), viewMode: '2D' })
      const marker = new AMap.Marker({ position: positionOf(value), title: 'GPS 打卡点' })
      const circle = new AMap.Circle({ center: positionOf(value), radius: radiusMeters, strokeColor: '#6f82ff', strokeOpacity: 0.72, strokeWeight: 2, fillColor: '#a887ff', fillOpacity: 0.16 })
      marker.setMap(map)
      circle.setMap(map)
      map.on('click', (event) => selectPoint(gcj02ToWgs84({ longitude: event.lnglat.getLng(), latitude: event.lnglat.getLat() })))
      mapRef.current = map
      markerRef.current = marker
      circleRef.current = circle
      setLoading(false)
    }).catch((error: unknown) => {
      if (!disposed) { setLoadError(error instanceof Error ? error.message : '地图加载失败'); setLoading(false) }
    })
    return () => { disposed = true; mapRef.current?.destroy(); mapRef.current = undefined }
  }, [])

  useEffect(() => {
    onChangeRef.current = onChange
    radiusRef.current = radiusMeters
    if (mapRef.current) syncMapPreview(value, radiusMeters, { marker: markerRef.current, circle: circleRef.current })
  }, [onChange, value.longitude, value.latitude, radiusMeters])

  const locateCurrentPosition = () => {
    if (!navigator.geolocation) { message.error('当前浏览器不支持定位，请在地图上点击选点'); return }
    setLocating(true)
    navigator.geolocation.getCurrentPosition((position) => {
      const point = { longitude: position.coords.longitude, latitude: position.coords.latitude }
      selectPoint(point)
      mapRef.current?.setCenter(positionOf(point))
      mapRef.current?.setZoom(17)
      setLocating(false)
    }, (error) => {
      const detail = error.code === error.PERMISSION_DENIED ? '请允许浏览器访问位置后重试' : error.code === error.TIMEOUT ? '定位超时，请重试' : '暂时无法获取当前位置，请检查网络或浏览器拦截设置'
      message.error(detail)
      setLocating(false)
    }, { enableHighAccuracy: true, timeout: 10_000, maximumAge: 0 })
  }

  if (loadError) return <Alert showIcon type="warning" message="地图暂不可用" description={`${loadError}。仍可在下方手动填写经纬度。`} />
  return <section className="attendance-map-picker"><div className="attendance-map-picker-toolbar"><span><EnvironmentOutlined /> 点击地图设置打卡点</span><Button icon={<AimOutlined />} loading={locating} onClick={locateCurrentPosition}>定位到我</Button></div><div className="attendance-map-picker-canvas" ref={elementRef}>{loading && <Spin tip="正在加载地图" />}</div><small>地图仅用于选点；系统将按 WGS‑84 保存坐标，并实时预览 {radiusMeters} 米打卡范围。</small></section>
}
