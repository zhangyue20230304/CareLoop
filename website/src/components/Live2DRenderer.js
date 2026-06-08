export class Live2DRenderer {
  constructor(canvas) {
    this.canvas = canvas
    this.ctx = canvas.getContext('2d')
    this.model = null
    this.images = {}
    this.params = {}
    this.targetParams = {}
    this.animationId = null
    this.time = 0
    this.loaded = false
  }

  async load(modelPath) {
    const res = await fetch(modelPath)
    this.model = await res.json()

    const basePath = modelPath.substring(0, modelPath.lastIndexOf('/') + 1)

    const loadPromises = this.model.parts.map(async (part) => {
      const img = new Image()
      img.src = basePath + part.image
      await new Promise((resolve, reject) => {
        img.onload = resolve
        img.onerror = reject
      })
      this.images[part.id] = img
    })

    await Promise.all(loadPromises)

    for (const [key, def] of Object.entries(this.model.parameters)) {
      this.params[key] = def.default
      this.targetParams[key] = def.default
    }

    // smile默认0会导致眼睛scale_y=0.6（眯眼），设为0.5让角色显示自然
    if (this.model.parameters.smile) {
      this.params.smile = 0.5
      this.targetParams.smile = 0.5
    }

    this.canvas.width = this.model.canvasSize[0]
    this.canvas.height = this.model.canvasSize[1]
    this.loaded = true
  }

  setParam(name, value) {
    if (this.model && this.model.parameters[name]) {
      const def = this.model.parameters[name]
      this.targetParams[name] = Math.max(def.min, Math.min(def.max, value))
    }
  }

  start() {
    let lastTime = performance.now()
    const tick = (now) => {
      const dt = (now - lastTime) / 1000
      lastTime = now
      this.time += dt
      this._updateParams()
      this._render()
      this.animationId = requestAnimationFrame(tick)
    }
    this.animationId = requestAnimationFrame(tick)
  }

  stop() {
    if (this.animationId) {
      cancelAnimationFrame(this.animationId)
      this.animationId = null
    }
  }

  _updateParams() {
    this.targetParams.breath = Math.sin(this.time * 2.5)

    for (const key of Object.keys(this.params)) {
      const current = this.params[key]
      const target = this.targetParams[key]
      this.params[key] += (target - current) * 0.08
    }
  }

  _computeBindings(part) {
    let tx = 0, ty = 0, rot = 0, sx = 1, sy = 1, opacity = 1

    if (!part.bindings) return { tx, ty, rot, sx, sy, opacity }

    for (const binding of part.bindings) {
      const paramDef = this.model.parameters[binding.param]
      if (!paramDef) continue
      const paramVal = this.params[binding.param] ?? paramDef.default
      const range = paramDef.max - paramDef.min
      const normalized = range === 0 ? 0 : (paramVal - paramDef.min) / range
      const mapped = binding.range[0] + normalized * (binding.range[1] - binding.range[0])

      switch (binding.property) {
        case 'translate_x': tx += mapped; break
        case 'translate_y': ty += mapped; break
        case 'rotate': rot += mapped; break
        case 'scale_x': sx *= mapped; break
        case 'scale_y': sy *= mapped; break
        case 'opacity': opacity *= Math.max(0, Math.min(1, mapped)); break
      }
    }

    return { tx, ty, rot, sx, sy, opacity }
  }

  _getParentChainTransform(part) {
    if (!part.parent) return { tx: 0, ty: 0, rot: 0, anchorX: 0, anchorY: 0 }

    const parentPart = this.model.parts.find(p => p.id === part.parent)
    if (!parentPart) return { tx: 0, ty: 0, rot: 0, anchorX: 0, anchorY: 0 }

    const parentBindings = this._computeBindings(parentPart)
    const grandparent = this._getParentChainTransform(parentPart)

    return {
      tx: grandparent.tx + parentBindings.tx,
      ty: grandparent.ty + parentBindings.ty,
      rot: grandparent.rot + parentBindings.rot,
      anchorX: parentPart.anchor[0] + grandparent.tx + parentBindings.tx,
      anchorY: parentPart.anchor[1] + grandparent.ty + parentBindings.ty
    }
  }

  _render() {
    if (!this.loaded) return
    const { ctx, canvas } = this
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    ctx.imageSmoothingEnabled = true
    ctx.imageSmoothingQuality = 'high'

    const sorted = [...this.model.parts].sort((a, b) => a.zIndex - b.zIndex)

    for (const part of sorted) {
      const img = this.images[part.id]
      if (!img) continue

      const bindings = this._computeBindings(part)
      if (bindings.opacity <= 0.01) continue

      const parent = this._getParentChainTransform(part)

      let drawX = part.anchor[0] + bindings.tx + parent.tx
      let drawY = part.anchor[1] + bindings.ty + parent.ty
      let drawRot = bindings.rot + parent.rot

      if (parent.rot !== 0) {
        const relX = drawX - parent.anchorX
        const relY = drawY - parent.anchorY
        const rad = parent.rot * Math.PI / 180
        const cos = Math.cos(rad)
        const sin = Math.sin(rad)
        drawX = parent.anchorX + relX * cos - relY * sin
        drawY = parent.anchorY + relX * sin + relY * cos
      }

      ctx.save()
      ctx.globalAlpha = bindings.opacity
      ctx.translate(drawX, drawY)
      ctx.rotate(drawRot * Math.PI / 180)
      ctx.scale(bindings.sx, bindings.sy)
      ctx.drawImage(img, -img.width / 2, -img.height / 2)
      ctx.restore()
    }
  }
}
