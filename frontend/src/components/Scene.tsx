import { Canvas } from '@react-three/fiber'
import { Float, MeshDistortMaterial, OrbitControls, Sparkles, Sphere } from '@react-three/drei'

function Core({ reducedMotion }: { reducedMotion: boolean }) {
  return (
    <Float speed={reducedMotion ? 0 : 1.15} rotationIntensity={reducedMotion ? 0 : 0.28} floatIntensity={reducedMotion ? 0 : 0.7}>
      <Sphere args={[1.28, 96, 96]} scale={1.05}>
        <MeshDistortMaterial color="#37e69a" roughness={0.16} metalness={0.72} distort={0.38} speed={2.1} />
      </Sphere>
      <mesh scale={1.58}>
        <icosahedronGeometry args={[1, 2]} />
        <meshBasicMaterial color="#70ffc0" wireframe transparent opacity={0.13} />
      </mesh>
    </Float>
  )
}

export default function Scene() {
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  return (
    <div className="scene-canvas" aria-hidden="true">
      <Canvas camera={{ position: [0, 0, 5.4], fov: 42 }} dpr={[1, 1.5]} frameloop={reducedMotion ? 'demand' : 'always'} fallback={<div className="scene-fallback">DAIRYOS</div>}>
        <ambientLight intensity={1.1} />
        <pointLight position={[3, 3, 4]} intensity={32} color="#7bffc1" />
        <pointLight position={[-4, -2, 1]} intensity={18} color="#087c50" />
        <Core reducedMotion={reducedMotion} />
        <Sparkles count={reducedMotion ? 0 : 95} scale={6} size={2.1} speed={reducedMotion ? 0 : 0.22} opacity={0.55} color="#a4ffd1" />
        <OrbitControls enableZoom={false} enablePan={false} autoRotate={!reducedMotion} autoRotateSpeed={0.38} />
      </Canvas>
    </div>
  )
}