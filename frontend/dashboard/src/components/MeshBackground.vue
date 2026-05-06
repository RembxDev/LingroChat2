<template>
  <canvas ref="canvas" class="mesh-background"></canvas>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'

interface Props {
  opacity?: number
  color?: string
  interactive?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  opacity: 0.4,
  color: '#4F46E5',
  interactive: true
})

const canvas = ref<HTMLCanvasElement | null>(null)
let animationId: number | null = null
let ctx: CanvasRenderingContext2D | null = null
let nodes: Node[] = []
let mouseX = -1000
let mouseY = -1000
let time = 0

interface Node {
  x: number
  y: number
  vx: number
  vy: number
  radius: number
  phase: number
  pulsePhase: number
}


const NUM_NODES = 55
const CONNECTION_DISTANCE = 200
const MOUSE_RADIUS = 150

function hexToRgb(hex: string): { r: number; g: number; b: number } {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex)
  return result ? {
    r: parseInt(result[1] || '4F', 16),
    g: parseInt(result[2] || '46', 16),
    b: parseInt(result[3] || 'E5', 16)
  } : { r: 79, g: 70, b: 229 }
}


function adjustBrightness(r: number, g: number, b: number, factor: number): { r: number; g: number; b: number } {
  return {
    r: Math.min(255, Math.floor(r * factor)),
    g: Math.min(255, Math.floor(g * factor)),
    b: Math.min(255, Math.floor(b * factor))
  }
}

function generateNodes(width: number, height: number): Node[] {
  const nodes: Node[] = []
  for (let i = 0; i < NUM_NODES; i++) {
    nodes.push({
      x: Math.random() * width,
      y: Math.random() * height,
      vx: (Math.random() - 0.5) * 0.5,
      vy: (Math.random() - 0.5) * 0.5,
      radius: Math.random() * 3 + 2,
      phase: Math.random() * Math.PI * 2,
      pulsePhase: Math.random() * Math.PI * 2
    })
  }
  return nodes
}

function updateNodes(width: number, height: number) {
  time += 0.008

  for (const node of nodes) {

    node.x += node.vx + Math.sin(time + node.phase) * 0.3
    node.y += node.vy + Math.cos(time + node.phase * 0.7) * 0.3


    if (node.x < -20) node.x = width + 20
    if (node.x > width + 20) node.x = -20
    if (node.y < -20) node.y = height + 20
    if (node.y > height + 20) node.y = -20

    if (props.interactive) {
      const dx = node.x - mouseX
      const dy = node.y - mouseY
      const dist = Math.sqrt(dx * dx + dy * dy)
      if (dist < MOUSE_RADIUS && dist > 0) {
        const force = (MOUSE_RADIUS - dist) / MOUSE_RADIUS * 3
        node.x += (dx / dist) * force
        node.y += (dy / dist) * force
      }
    }
  }
}

function draw() {
  if (!ctx || !canvas.value) return

  const width = canvas.value.width
  const height = canvas.value.height
  const rgb = hexToRgb(props.color)
  const brightRgb = adjustBrightness(rgb.r, rgb.g, rgb.b, 1.4)  // Jaśniejszy wariant

  ctx.clearRect(0, 0, width, height)

  updateNodes(width, height)


  for (let i = 0; i < nodes.length; i++) {
    const nodeA = nodes[i]
    if (!nodeA) continue

    for (let j = i + 1; j < nodes.length; j++) {
      const nodeB = nodes[j]
      if (!nodeB) continue

      const dx = nodeA.x - nodeB.x
      const dy = nodeA.y - nodeB.y
      const dist = Math.sqrt(dx * dx + dy * dy)

      if (dist < CONNECTION_DISTANCE) {
        for (let k = j + 1; k < nodes.length; k++) {
          const nodeC = nodes[k]
          if (!nodeC) continue

          const distAC = Math.sqrt((nodeA.x - nodeC.x) ** 2 + (nodeA.y - nodeC.y) ** 2)
          const distBC = Math.sqrt((nodeB.x - nodeC.x) ** 2 + (nodeB.y - nodeC.y) ** 2)

          if (distAC < CONNECTION_DISTANCE && distBC < CONNECTION_DISTANCE) {
            const avgDist = (dist + distAC + distBC) / 3

            const fillOpacity = (1 - avgDist / CONNECTION_DISTANCE) * 0.25 * props.opacity

            ctx.beginPath()
            ctx.moveTo(nodeA.x, nodeA.y)
            ctx.lineTo(nodeB.x, nodeB.y)
            ctx.lineTo(nodeC.x, nodeC.y)
            ctx.closePath()


            const cx = (nodeA.x + nodeB.x + nodeC.x) / 3
            const cy = (nodeA.y + nodeB.y + nodeC.y) / 3
            const gradient = ctx.createRadialGradient(cx, cy, 0, cx, cy, avgDist)
            gradient.addColorStop(0, `rgba(${brightRgb.r}, ${brightRgb.g}, ${brightRgb.b}, ${fillOpacity * 1.5})`)
            gradient.addColorStop(1, `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, ${fillOpacity * 0.5})`)
            ctx.fillStyle = gradient
            ctx.fill()
          }
        }
      }
    }
  }


  for (let i = 0; i < nodes.length; i++) {
    const nodeA = nodes[i]
    if (!nodeA) continue

    for (let j = i + 1; j < nodes.length; j++) {
      const nodeB = nodes[j]
      if (!nodeB) continue

      const dx = nodeA.x - nodeB.x
      const dy = nodeA.y - nodeB.y
      const dist = Math.sqrt(dx * dx + dy * dy)

      if (dist < CONNECTION_DISTANCE) {

        const lineOpacity = (1 - dist / CONNECTION_DISTANCE) * 0.5 * props.opacity

        ctx.beginPath()
        ctx.moveTo(nodeA.x, nodeA.y)
        ctx.lineTo(nodeB.x, nodeB.y)
        ctx.strokeStyle = `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, ${lineOpacity})`
        ctx.lineWidth = 1.2
        ctx.stroke()
      }
    }
  }


  for (let i = 0; i < nodes.length; i++) {
    const nodeA = nodes[i]
    if (!nodeA) continue


    const pulse = 0.7 + 0.3 * Math.sin(time * 2 + nodeA.pulsePhase)
    const currentRadius = nodeA.radius * pulse


    const glowSize = currentRadius * 4
    const glowGradient = ctx.createRadialGradient(
      nodeA.x, nodeA.y, 0,
      nodeA.x, nodeA.y, glowSize
    )
    glowGradient.addColorStop(0, `rgba(${brightRgb.r}, ${brightRgb.g}, ${brightRgb.b}, ${0.3 * props.opacity})`)
    glowGradient.addColorStop(0.5, `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, ${0.1 * props.opacity})`)
    glowGradient.addColorStop(1, `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0)`)

    ctx.beginPath()
    ctx.arc(nodeA.x, nodeA.y, glowSize, 0, Math.PI * 2)
    ctx.fillStyle = glowGradient
    ctx.fill()


    ctx.beginPath()
    ctx.arc(nodeA.x, nodeA.y, currentRadius, 0, Math.PI * 2)
    ctx.fillStyle = `rgba(${brightRgb.r}, ${brightRgb.g}, ${brightRgb.b}, ${0.8 * props.opacity})`
    ctx.fill()


    if (props.interactive) {
      const dx = nodeA.x - mouseX
      const dy = nodeA.y - mouseY
      const dist = Math.sqrt(dx * dx + dy * dy)
      if (dist < MOUSE_RADIUS) {
        const intensity = (1 - dist / MOUSE_RADIUS)
        const hoverGlow = currentRadius * (3 + intensity * 5)

        const hoverGradient = ctx.createRadialGradient(
          nodeA.x, nodeA.y, 0,
          nodeA.x, nodeA.y, hoverGlow
        )
        hoverGradient.addColorStop(0, `rgba(255, 255, 255, ${0.5 * intensity * props.opacity})`)
        hoverGradient.addColorStop(0.3, `rgba(${brightRgb.r}, ${brightRgb.g}, ${brightRgb.b}, ${0.4 * intensity * props.opacity})`)
        hoverGradient.addColorStop(1, `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0)`)

        ctx.beginPath()
        ctx.arc(nodeA.x, nodeA.y, hoverGlow, 0, Math.PI * 2)
        ctx.fillStyle = hoverGradient
        ctx.fill()
      }
    }
  }

  animationId = requestAnimationFrame(draw)
}

function handleResize() {
  if (!canvas.value) return

  const parent = canvas.value.parentElement
  if (parent) {
    canvas.value.width = parent.offsetWidth
    canvas.value.height = parent.offsetHeight
    nodes = generateNodes(canvas.value.width, canvas.value.height)
  }
}

function handleMouseMove(e: MouseEvent) {
  if (!canvas.value || !props.interactive) return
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
    if (props.interactive) {
      window.addEventListener('mousemove', handleMouseMove)
      canvas.value.addEventListener('mouseleave', handleMouseLeave)
    }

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
.mesh-background {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
  opacity: 0.8;
}
</style>
