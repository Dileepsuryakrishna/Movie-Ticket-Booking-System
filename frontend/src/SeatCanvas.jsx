import { Canvas } from '@react-three/fiber'
import { Html, OrbitControls } from '@react-three/drei'
import { Suspense, useEffect, useMemo, useRef, useState } from 'react'

const colors = { available: '#6cc995', selected: '#729aff', locked: '#f1a648', booked: '#e26a76', unavailable: '#e26a76' }

function Seat({ seat, position, state, onClick }) {
  const mesh = useRef()
  const [hovered, setHovered] = useState(false)
  const status = state === 'selected' ? 'selected' : seat.status
  const clickable = seat.id !== undefined && seat.id !== null && (seat.status === 'available' || seat.status === 'selected')
  const color = colors[status] || colors.booked
  const category = String(seat.category || '').toUpperCase()
  const width = category === 'RECLINER' ? 0.9 : category === 'PREMIUM' ? 0.82 : 0.74
  const backHeight = category === 'RECLINER' ? 0.57 : category === 'PREMIUM' ? 0.48 : 0.43
  return <group position={position}>
    <mesh ref={mesh} position={[0, 0.19, 0]} castShadow receiveShadow onClick={(event) => { event.stopPropagation(); if (clickable) onClick(seat) }} onPointerOver={(event) => { event.stopPropagation(); setHovered(true); document.body.style.cursor = clickable ? 'pointer' : 'default' }} onPointerOut={() => { setHovered(false); document.body.style.cursor = 'default' }}>
      <boxGeometry args={[width, category === 'RECLINER' ? 0.4 : 0.34, category === 'RECLINER' ? 0.84 : 0.76]} /><meshStandardMaterial color={color} roughness={0.45} emissive={color} emissiveIntensity={hovered && clickable ? 0.16 : 0} />
    </mesh>
    <mesh position={[0, 0.49, -0.3]} castShadow onClick={(event) => { event.stopPropagation(); if (clickable) onClick(seat) }}>
      <boxGeometry args={[width, backHeight, 0.15]} /><meshStandardMaterial color={color} roughness={0.5} />
    </mesh>
    <mesh position={[0, 0.07, 0]}><boxGeometry args={[width * 0.82, 0.09, category === 'RECLINER' ? 0.68 : 0.59]} /><meshStandardMaterial color="#303748" /></mesh>
    {category === 'RECLINER' && <mesh position={[0, 0.09, 0.53]}><boxGeometry args={[width * 0.72, 0.13, 0.35]} /><meshStandardMaterial color="#303748" /></mesh>}
    {category === 'PREMIUM' && <mesh position={[0, 0.04, 0.41]}><boxGeometry args={[width * 0.72, 0.07, 0.09]} /><meshStandardMaterial color="#c6a674" /></mesh>}
    {hovered && <Html position={[0, 1, 0]} center distanceFactor={10} style={{ pointerEvents: 'none' }}><span className="seat-tooltip">{seat.label} · {seat.category || 'Seat'}</span></Html>}
  </group>
}

export default function SeatCanvas({ seats, selectedIds, onToggle, resetKey }) {
  const controls = useRef()
  useEffect(() => {
    if (resetKey) controls.current?.reset()
  }, [resetKey])
  const layout = useMemo(() => {
    const byRow = new Map()
    seats.forEach((seat) => {
      const row = byRow.get(seat.row) || []
      row.push(seat)
      byRow.set(seat.row, row)
    })
    const positioned = []
    const rows = [...byRow.entries()].sort(([a], [b]) => a - b)
    const maxCols = Math.max(1, ...rows.map(([, row]) => row.length))
    rows.forEach(([, row], rowIndex) => {
      row.sort((a, b) => a.column - b.column)
      row.forEach((seat, columnIndex) => positioned.push({
        seat,
        position: [(columnIndex - (row.length - 1) / 2) * 0.92, 0, (rowIndex - (rows.length - 1) / 2) * 1.05],
      }))
    })
    return { positioned, width: Math.max(9, maxCols * 0.95), depth: Math.max(5, rows.length * 1.1) }
  }, [seats])

  return <div className="seat-canvas">
    <Canvas shadows camera={{ position: [0, 10, 13], fov: 43 }} dpr={[1, 1.7]}>
      <color attach="background" args={['#101520']} />
      <fog attach="fog" args={['#101520', 15, 40]} />
      <ambientLight intensity={1.8} />
      <directionalLight position={[4, 8, 4]} intensity={3} castShadow shadow-mapSize={[1024, 1024]} />
      <Suspense fallback={null}>
        <mesh position={[0, 0.7, -layout.depth / 2 - 1]} rotation={[-0.22, 0, 0]}>
          <boxGeometry args={[layout.width * 0.75, 0.13, 0.45]} /><meshStandardMaterial color="#d29c5d" emissive="#50351c" emissiveIntensity={0.3} />
        </mesh>
        <mesh position={[0, -0.25, 0]} receiveShadow>
          <boxGeometry args={[layout.width + 2, 0.35, layout.depth + 3]} /><meshStandardMaterial color="#1a2130" roughness={0.94} />
        </mesh>
        {layout.positioned.map(({ seat, position }) => <Seat key={seat.id ?? seat.label} seat={seat} position={position} state={selectedIds.has(String(seat.id)) ? 'selected' : seat.status} onClick={onToggle} />)}
      </Suspense>
      <OrbitControls ref={controls} makeDefault minDistance={7} maxDistance={25} minPolarAngle={0.2} maxPolarAngle={1.42} enableDamping dampingFactor={0.08} />
    </Canvas>
    <div className="screen-label">SCREEN</div>
  </div>
}
