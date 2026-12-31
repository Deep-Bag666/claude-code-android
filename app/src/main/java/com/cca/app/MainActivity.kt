package com.cca.app

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cca.app.runtime.AutoSetupManager
import com.cca.app.runtime.BaseRuntimeService
import com.cca.app.runtime.PRootLauncher
import com.cca.app.runtime.ProcessBudgeter
import com.cca.app.runtime.RootfsManager
import com.cca.app.ui.ShortcutBar
import com.cca.app.x11.TouchGestureController
import com.cca.app.x11.X11SurfaceBridge

class MainActivity : ComponentActivity() {

    private lateinit var prootLauncher: PRootLauncher
    private lateinit var rootfsManager: RootfsManager
    private lateinit var autoSetupManager: AutoSetupManager
    private lateinit var x11Bridge: X11SurfaceBridge
    private val processBudgeter = ProcessBudgeter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prootLauncher = PRootLauncher(this)
        rootfsManager = RootfsManager(this)
        autoSetupManager = AutoSetupManager(this, rootfsManager, prootLauncher)
        x11Bridge = X11SurfaceBridge(this)

        rootfsManager.syncDnsConfig()
        startBaseService()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFD97757),
                    surface = Color(0xFF121212),
                    background = Color(0xFF0A0A0A)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0A)) {
                    CCAScreen(
                        autoSetupManager = autoSetupManager,
                        x11Bridge = x11Bridge,
                        processBudgeter = processBudgeter
                    )
                }
            }
        }
    }

    private fun startBaseService() {
        val intent = Intent(this, BaseRuntimeService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CCAScreen(
    autoSetupManager: AutoSetupManager,
    x11Bridge: X11SurfaceBridge,
    processBudgeter: ProcessBudgeter
) {
    val setupState by autoSetupManager.state.collectAsState()
    var ctrlActive by remember { mutableStateOf(false) }
    var altActive by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Initializing CCA...") }

    LaunchedEffect(Unit) {
        autoSetupManager.ensureInstalled()
    }

    LaunchedEffect(setupState) {
        statusText = when (val s = setupState) {
            is AutoSetupManager.SetupState.Checking -> "Checking Base & Claude Code Desktop..."
            is AutoSetupManager.SetupState.Installing -> s.step
            is AutoSetupManager.SetupState.Ready -> "CCA Ready • Claude Code Desktop"
            is AutoSetupManager.SetupState.Error -> "Setup error: ${s.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Telemetry & Control Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF161618))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CCA",
                    color = Color(0xFFF5F5F7),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = statusText,
                    color = Color(0xFFA0A0A8),
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    val budget = processBudgeter.checkBudget()
                    val (w, h) = x11Bridge.getCurrentResolution()
                    statusText = "Procs: ${budget.activeProcesses}/32 • ${w}x${h} • DNS synced"
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF26262A),
                    contentColor = Color(0xFFE5E5EA)
                )
            ) {
                Text("Telemetry", fontSize = 11.sp)
            }
        }

        // X11 SurfaceView Viewport with TouchGestureController
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        val gestureController = TouchGestureController(
                            view = this,
                            onPointerMove = { _, _ -> },
                            onLeftClick = { x, y ->
                                statusText = "Tap (${x.toInt()}, ${y.toInt()})"
                            },
                            onRightClick = { x, y ->
                                statusText = "Right-click (${x.toInt()}, ${y.toInt()})"
                            },
                            onScroll = { _, _ -> },
                            onZoom = { _ -> }
                        )
                        setOnTouchListener { _, event -> gestureController.onTouchEvent(event) }

                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) {
                                x11Bridge.attachSurface(
                                    holder.surface,
                                    width,
                                    height,
                                    ctx.resources.displayMetrics.density
                                )
                            }

                            override fun surfaceChanged(
                                holder: SurfaceHolder,
                                format: Int,
                                width: Int,
                                height: Int
                            ) {
                                x11Bridge.updateViewport(
                                    width,
                                    height,
                                    ctx.resources.displayMetrics.density
                                )
                            }

                            override fun surfaceDestroyed(holder: SurfaceHolder) {
                                x11Bridge.detachSurface()
                            }
                        })
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Collapsible mobile shortcut bar
        ShortcutBar(
            ctrlActive = ctrlActive,
            altActive = altActive,
            onToggleCtrl = { ctrlActive = !ctrlActive },
            onToggleAlt = { altActive = !altActive },
            onSendKey = { key ->
                statusText = "Sent key: $key"
            }
        )
    }
}
