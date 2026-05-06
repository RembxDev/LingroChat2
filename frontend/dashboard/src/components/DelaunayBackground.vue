<template>
  <canvas ref="canvas" class="delaunay-background" :style="{ opacity: props.opacity }"></canvas>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'


const props = withDefaults(defineProps<{
  opacity?: number
  intensity?: 'low' | 'medium' | 'high'
}>(), {
  opacity: 0.6,
  intensity: 'low'
})

const canvas = ref<HTMLCanvasElement | null>(null)
let animationId: number | null = null
let ctx: CanvasRenderingContext2D | null = null
let points: Point[] = []
let mouseX = -1000
let mouseY = -1000

interface Point {
  x: number
  y: number
  vx: number
  vy: number
  originalX: number
  originalY: number
}

interface Triangle {
  p1: Point
  p2: Point
  p3: Point
}


const config = {
  low: { numPoints: 35, speed: 0.15, lineOpacity: 0.12, mouseRadius: 120 },
  medium: { numPoints: 50, speed: 0.25, lineOpacity: 0.2, mouseRadius: 150 },
  high: { numPoints: 70, speed: 0.4, lineOpacity: 0.35, mouseRadius: 180 }
}

const getConfig = () => config[props.intensity]


function generatePoints(width: number, height: number): Point[] {
  const pts: Point[] = []
  const cfg = getConfig()
  const cols = Math.ceil(Math.sqrt(cfg.numPoints * (width / height)))
  const rows = Math.ceil(cfg.numPoints / cols)
  const cellWidth = width / cols
  const cellHeight = height / rows

  for (let i = 0; i <= cols; i++) {
    for (let j = 0; j <= rows; j++) {
      const x = i * cellWidth + (Math.random() - 0.5) * cellWidth * 0.8
      const y = j * cellHeight + (Math.random() - 0.5) * cellHeight * 0.8
      pts.push({
        x,
        y,
        vx: (Math.random() - 0.5) * cfg.speed,
        vy: (Math.random() - 0.5) * cfg.speed,
        originalX: x,
        originalY: y
      })
    }
  }

  // Punkty brzegowe - mniej dla subtelniejszego efektu
  const edgePoints = props.intensity === 'low' ? 5 : 10
  for (let i = 0; i < edgePoints; i++) {
    pts.push({ x: Math.random() * width, y: 0, vx: 0, vy: 0, originalX: 0, originalY: 0 })
    pts.push({ x: Math.random() * width, y: height, vx: 0, vy: 0, originalX: 0, originalY: 0 })
    pts.push({ x: 0, y: Math.random() * height, vx: 0, vy: 0, originalX: 0, originalY: 0 })
    pts.push({ x: width, y: Math.random() * height, vx: 0, vy: 0, originalX: 0, originalY: 0 })
  }

  return pts
}


function triangulate(pts: Point[]): Triangle[] {
  if (pts.length < 3) return []

  const triangles: Triangle[] = []
  const n = pts.length


  const sorted = [...pts].sort((a, b) => a.x - b.x)


  for (let i = 0; i < n; i++) {
    const p = sorted[i]
    if (!p) continue


    const distances: { point: Point; dist: number }[] = []
    for (let j = 0; j < n; j++) {
      const sj = sorted[j]
      if (i !== j && sj) {
        const dx = sj.x - p.x
        const dy = sj.y - p.y
        distances.push({ point: sj, dist: Math.sqrt(dx * dx + dy * dy) })
      }
    }

    distances.sort((a, b) => a.dist - b.dist)


    const neighbors = distances.slice(0, 6)
    for (let j = 0; j < neighbors.length - 1; j++) {
      const n1 = neighbors[j]
      const n2 = neighbors[j + 1]
      if (n1 && n2) {
        triangles.push({
          p1: p,
          p2: n1.point,
          p3: n2.point
        })
      }
    }
  }

  return triangles
}

function updatePoints(width: number, height: number) {
  const cfg = getConfig()
  for (const point of points) {
    if (point.vx === 0 && point.vy === 0) continue


    point.x += point.vx
    point.y += point.vy


    if (point.x < 0 || point.x > width) point.vx *= -1
    if (point.y < 0 || point.y > height) point.vy *= -1


    point.x += (point.originalX - point.x) * 0.002
    point.y += (point.originalY - point.y) * 0.002


    const dx = point.x - mouseX
    const dy = point.y - mouseY
    const dist = Math.sqrt(dx * dx + dy * dy)
    if (dist < cfg.mouseRadius && dist > 0) {
      const force = (cfg.mouseRadius - dist) / cfg.mouseRadius
      const pushStrength = props.intensity === 'low' ? 1.5 : (props.intensity === 'medium' ? 2 : 3)
      point.x += (dx / dist) * force * pushStrength
      point.y += (dy / dist) * force * pushStrength
    }
  }
}

function getColor(triangle: Triangle): string {
  const cx = (triangle.p1.x + triangle.p2.x + triangle.p3.x) / 3
  const cy = (triangle.p1.y + triangle.p2.y + triangle.p3.y) / 3

  const dx = cx - mouseX
  const dy = cy - mouseY
  const dist = Math.sqrt(dx * dx + dy * dy)
  const maxDist = 350


  const baseBrightness = props.intensity === 'low' ? 0.04 : (props.intensity === 'medium' ? 0.06 : 0.08)
  const maxBrightness = props.intensity === 'low' ? 0.12 : (props.intensity === 'medium' ? 0.18 : 0.28)
  const brightness = Math.max(baseBrightness, Math.min(maxBrightness, (1 - dist / maxDist) * 0.2))

  const width = canvas.value?.width || 1
  const height = canvas.value?.height || 1
  const hue = 230 + (cx / width) * 25
  const saturation = 50 + (cy / height) * 20
  const lightness = 45 + (1 - dist / maxDist) * 10

  return `hsla(${hue}, ${saturation}%, ${lightness}%, ${brightness})`
}

function draw() {
  if (!ctx || !canvas.value) return

  const cfg = getConfig()
  const width = canvas.value.width
  const height = canvas.value.height


  ctx.clearRect(0, 0, width, height)


  updatePoints(width, height)


  const triangles = triangulate(points)


  for (const tri of triangles) {
    ctx.beginPath()
    ctx.moveTo(tri.p1.x, tri.p1.y)
    ctx.lineTo(tri.p2.x, tri.p2.y)
    ctx.lineTo(tri.p3.x, tri.p3.y)
    ctx.closePath()


    ctx.fillStyle = getColor(tri)
    ctx.fill()


    ctx.strokeStyle = `rgba(99, 102, 241, ${cfg.lineOpacity})`
    ctx.lineWidth = 0.5
    ctx.stroke()
  }


  const baseSize = props.intensity === 'low' ? 1.5 : (props.intensity === 'medium' ? 2 : 2.5)
  const baseOpacity = props.intensity === 'low' ? 0.2 : (props.intensity === 'medium' ? 0.3 : 0.4)

  for (const point of points) {
    if (point.vx === 0 && point.vy === 0) continue

    const dx = point.x - mouseX
    const dy = point.y - mouseY
    const dist = Math.sqrt(dx * dx + dy * dy)
    const cfg = getConfig()

    ctx.beginPath()
    ctx.arc(point.x, point.y, baseSize, 0, Math.PI * 2)
    ctx.fillStyle = `rgba(129, 140, 248, ${baseOpacity})`
    ctx.fill()


    if (dist < cfg.mouseRadius) {
      const intensity = (1 - dist / cfg.mouseRadius) * 0.7  // Zmniejszona intensywność
      const glowSize = baseSize + intensity * 4


      const gradient = ctx.createRadialGradient(
        point.x, point.y, 0,
        point.x, point.y, glowSize * 1.5
      )
      gradient.addColorStop(0, `rgba(165, 180, 252, ${0.5 * intensity})`)
      gradient.addColorStop(0.5, `rgba(99, 102, 241, ${0.25 * intensity})`)
      gradient.addColorStop(1, `rgba(79, 70, 229, 0)`)

      ctx.beginPath()
      ctx.arc(point.x, point.y, glowSize * 1.5, 0, Math.PI * 2)
      ctx.fillStyle = gradient
      ctx.fill()


      ctx.beginPath()
      ctx.arc(point.x, point.y, baseSize + intensity * 1.5, 0, Math.PI * 2)
      ctx.fillStyle = `rgba(199, 210, 254, ${0.6 * intensity + 0.15})`
      ctx.fill()
    }
  }

  animationId = requestAnimationFrame(draw)
}

function handleResize() {
  if (!canvas.value) return

  const rect = canvas.value.parentElement?.getBoundingClientRect()
  if (rect) {
    canvas.value.width = rect.width
    canvas.value.height = rect.height
    points = generatePoints(rect.width, rect.height)
  }
}

function handleMouseMove(e: MouseEvent) {
  if (!canvas.value) return
  const rect = canvas.value.getBoundingClientRect()
  mouseX = e.clientX - rect.left
  mouseY = e.clientY - rect.top
}

function handleMouseLeave() {
  mouseX = -1000
  mouseY = -1000
}

onMounted(() => {
  if (canvas.value) {
    ctx = canvas.value.getContext('2d')
    handleResize()

    window.addEventListener('resize', handleResize)
    window.addEventListener('mousemove', handleMouseMove)
    canvas.value.addEventListener('mouseleave', handleMouseLeave)

    draw()
  }
})

onUnmounted(() => {
  if (animationId) {
    cancelAnimationFrame(animationId)
  }
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('mousemove', handleMouseMove)
})
</script>

<style scoped>
.delaunay-background {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
}
</style>
