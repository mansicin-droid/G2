package com.example.game3d

import android.content.Context
import android.opengl.GLSurfaceView

class AdventureGLSurfaceView(
    context: Context,
    renderer: AdventureRenderer
) : GLSurfaceView(context) {

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
