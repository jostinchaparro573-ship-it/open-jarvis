package com.openjarvis.ui.dashboard

import androidx.compose.animation.*
import android.graphics.Bitmap
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.openjarvis.vision.VisionModule
import com.openjarvis.vision.SimpleSketchGenerator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.graphify.nodes.AppNode
import com.openjarvis.graphify.nodes.TaskNode
import com.openjarvis.ui.theme.VoidColor
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onStartOverlay: () -> Unit,
    onOpenSettings: () -> Unit,
    graphifyRepo: GraphifyRepository,
    modifier: Modifier = Modifier
) {
    var recentTasks by remember { mutableStateOf<List<TaskNode>>(emptyList()) }
    var mostUsedApps by remember { mutableStateOf<List<AppNode>>(emptyList()) }
    var activePatternCount by remember { mutableIntStateOf(0) }
    
    var heroAlpha by remember { mutableFloatStateOf(0f) }
    var statsAlpha by remember { mutableFloatStateOf(0f) }
    var tasksAlpha by remember { mutableFloatStateOf(0f) }
    var appsAlpha by remember { mutableFloatStateOf(0f) }
    
    LaunchedEffect(Unit) {
        recentTasks = graphifyRepo.getRecentTasks(10)
        mostUsedApps = graphifyRepo.getMostUsedApps(4)
        activePatternCount = graphifyRepo.getActivePatterns(
            System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000,
            0.3f
        ).size
    }
    
    LaunchedEffect(Unit) {
        heroAlpha = 1f
        delay(150)
        statsAlpha = 1f
        delay(150)
        tasksAlpha = 1f
        delay(200)
        appsAlpha = 1f
    }
    
    val scrollState = rememberScrollState()
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidColor.Void950)
    ) {
        OrbBackground()
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(56.dp))
            
            HeroSection(onStartOverlay = onStartOverlay)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            StatsRow(tasks = recentTasks, appsCount = mostUsedApps.size, patternCount = activePatternCount, alpha = statsAlpha)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            RecentTasksSection(tasks = recentTasks, alpha = tasksAlpha)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            QuickAppsSection(apps = mostUsedApps, alpha = appsAlpha)

            Spacer(modifier = Modifier.height(24.dp))

            VisionImageSection()

            Spacer(modifier = Modifier.height(24.dp))

            SimpleDrawingSection()
            
            Spacer(modifier = Modifier.height(32.dp))
        }
        
        BottomNavBar(
            onSettingsClick = onOpenSettings,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun OrbBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -20f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_y"
    )
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, 200.dp.toPx() + offsetY.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    VoidColor.Violet.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = center,
                radius = 200.dp.toPx()
            ),
            center = center,
            radius = 200.dp.toPx()
        )
    }
}

@Composable
private fun HeroSection(onStartOverlay: () -> Unit) {
    Column {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = VoidColor.Void800,
            border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderGlow)
        ) {
            Text(
                text = "AI AGENT v0.1",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(500),
                    fontSize = 10.sp,
                    letterSpacing = 4.sp,
                    color = VoidColor.Violet
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        val annotatedText = buildAnnotatedString {
            withStyle(androidx.compose.ui.text.SpanStyle(color = VoidColor.TextPrimary)) {
                append("OPEN")
            }
            append(" ")
            withStyle(androidx.compose.ui.text.SpanStyle(
                brush = Brush.linearGradient(
                    colors = listOf(VoidColor.Violet, VoidColor.Cyan)
                )
            )) {
                append("JARVIS")
            }
        }
        
        Text(
            text = annotatedText,
            style = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight(700),
                fontSize = 38.sp,
                letterSpacing = (-0.5).sp
            )
        )
        
        Text(
            text = "Your device. Your commands.",
            style = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight(400),
                fontSize = 13.sp,
                color = VoidColor.TextDisabled
            )
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        StatusBadge()

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartOverlay,
            colors = ButtonDefaults.buttonColors(
                containerColor = VoidColor.Violet,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = "Start Jarvis overlay",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(600))
            )
        }
    }
}

@Composable
private fun StatusBadge() {
    val infiniteTransition = rememberInfiniteTransition(label = "badge")
    
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )
    
    val bgColor = VoidColor.Violet.copy(alpha = 0.08f)
    val borderColor = VoidColor.BorderGlow
    val textColor = VoidColor.TextSecondary
    val dotColor = VoidColor.Violet
    
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .scale(dotScale)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = dotColor)
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = "Dashboard Ready",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(500),
                    fontSize = 12.sp,
                    color = textColor
                )
            )
        }
    }
}

@Composable
private fun StatsRow(tasks: List<TaskNode>, appsCount: Int, patternCount: Int, alpha: Float) {
    val animatedCount by animateIntAsState(
        targetValue = tasks.size.coerceAtLeast(0),
        animationSpec = tween(500, easing = EaseOutQuart),
        label = "count"
    )
    
    Column(modifier = Modifier.alpha(alpha)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                count = animatedCount,
                label = "Recent Tasks",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                count = appsCount,
                label = "Top Apps",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                count = patternCount,
                label = "Active Patterns",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(count: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(14.dp),
        color = VoidColor.Void800,
        border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = count.toString(),
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(700),
                    fontSize = 22.sp,
                    color = VoidColor.TextPrimary
                )
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(400),
                    fontSize = 11.sp,
                    color = VoidColor.TextDisabled
                )
            )
        }
    }
}

@Composable
private fun RecentTasksSection(tasks: List<TaskNode>, alpha: Float) {
    Column(modifier = Modifier.alpha(alpha)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RECENT TASKS",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(600),
                    fontSize = 10.sp,
                    letterSpacing = 3.sp,
                    color = VoidColor.TextDisabled
                )
            )

        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        if (tasks.isEmpty()) {
            Text(
                text = "No tasks yet. Try opening an app!",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(400),
                    fontSize = 13.sp,
                    color = VoidColor.TextDisabled
                )
            )
        } else {
            tasks.take(5).forEachIndexed { index, task ->
                TaskCard(task = task)
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun TaskCard(task: TaskNode) {
    val normalizedResult = task.result.lowercase()
    val isSuccess = normalizedResult.contains("opened") ||
        normalizedResult.contains("success") ||
        normalizedResult.contains("done")
    val outcomeColor = if (isSuccess) VoidColor.Green else VoidColor.Red
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(16.dp),
        color = VoidColor.Void900,
        border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        color = outcomeColor,
                        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                    )
            )
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = task.command,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = VoidColor.TextPrimary
                        ),
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Text(
                        text = formatRelativeTime(task.timestamp),
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontSize = 10.sp,
                            color = VoidColor.TextDisabled
                        )
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppInitialBadge(label = task.command)
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Text(
                        text = task.providerUsed ?: "Local action",
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontSize = 11.sp,
                            color = VoidColor.TextDisabled
                        )
                    )
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VoidColor.Green.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isSuccess) "done" else "failed",
                            style = TextStyle(
                                fontFamily = FontFamily.Default,
                                fontWeight = FontWeight(500),
                                fontSize = 10.sp,
                                color = outcomeColor
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppInitialBadge(label: String) {
    val colors = listOf(VoidColor.Violet, VoidColor.Cyan, VoidColor.Green, VoidColor.Amber)
    val colorIndex = label.hashCode().mod(colors.size)
    val bgColor = colors[colorIndex]
    val initial = label.firstOrNull()?.uppercaseChar() ?: 'J'
    
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.toString(),
            style = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight(700),
                fontSize = 8.sp,
                color = Color.White
            )
        )
    }
}

@Composable
private fun QuickAppsSection(apps: List<AppNode>, alpha: Float) {
    Column(modifier = Modifier.alpha(alpha)) {
        Text(
            text = "QUICK APPS",
            style = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight(600),
                fontSize = 10.sp,
                letterSpacing = 3.sp,
                color = VoidColor.TextDisabled
            )
        )
        
        Spacer(modifier = Modifier.height(10.dp))
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.height(220.dp)
        ) {
            items(apps.ifEmpty { emptyList() }) { app ->
                AppTile(app = app)
            }
        }
    }
}

@Composable
private fun AppTile(app: AppNode) {
    Surface(
        modifier = Modifier
            .aspectRatio(1f)
            .height(100.dp),
        shape = RoundedCornerShape(20.dp),
        color = VoidColor.Void900,
        border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppInitialBadge(label = app.label)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = app.label,
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(500),
                    fontSize = 12.sp,
                    color = VoidColor.TextSecondary
                )
            )
        }
    }
}



private fun decodePhotoForOcr(context: android.content.Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    // Read EXIF before decoding so camera rotation/mirroring is applied to the
    // downsampled bitmap, avoiding an extra full-resolution allocation.
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).let { it.rotationDegrees to it.isFlipped }
        }
    }.getOrNull() ?: (0 to false)

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    } ?: return null

    val (rotationDegrees, isFlipped) = orientation
    if (rotationDegrees == 0 && !isFlipped) return decoded

    return try {
        val transform = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
            if (isFlipped) postScale(-1f, 1f)
        }
        Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, transform, true
        ).also { corrected ->
            if (corrected !== decoded) decoded.recycle()
        }
    } catch (error: Exception) {
        Log.w("VisionImageSection", "Could not apply photo EXIF orientation", error)
        decoded
    }
}

@Composable
private fun VisionImageSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var recognizedText by remember { mutableStateOf<String?>(null) }
    var imageLabels by remember { mutableStateOf<List<VisionModule.ImageTag>>(emptyList()) }
    var status by remember { mutableStateOf("Elige una foto para leer el texto y reconocer elementos básicos.") }
    var isProcessing by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) {
            status = "No seleccionaste ninguna imagen."
        } else {
            scope.launch {
                isProcessing = true
                recognizedText = null
                imageLabels = emptyList()
                status = "Analizando imagen en este dispositivo…"
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        decodePhotoForOcr(context, uri)
                    } ?: throw IllegalArgumentException("No se pudo abrir esta imagen.")

                    try {
                        val vision = VisionModule.getInstance(context)
                        // Bitmap copies and model preprocessing can be expensive on entry-level
                        // phones; keep both local analysis steps off the UI thread.
                        val (result, labels) = withContext(Dispatchers.Default) {
                            val text = vision.extractText(bitmap)
                            // Labeling is optional: retain OCR output if this model fails.
                            val detectedLabels = try {
                                vision.labelImage(bitmap)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                Log.w("VisionImageSection", "On-device image labeling unavailable", error)
                                emptyList()
                            }
                            text to detectedLabels
                        }
                        recognizedText = result
                        imageLabels = labels
                        status = when {
                            result.isBlank() && labels.isEmpty() ->
                                "No encontré texto ni etiquetas claras. Prueba con una foto más nítida."
                            labels.isEmpty() ->
                                "Texto leído localmente; no fue posible generar etiquetas."
                            else ->
                                "Análisis local completado. La foto no se envió a un servidor."
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    status = "No pude leer la imagen: ${error.message ?: "error desconocido"}"
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "VISION & IMAGES",
            style = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight(600),
                fontSize = 10.sp,
                letterSpacing = 3.sp,
                color = VoidColor.TextDisabled
            )
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = VoidColor.Void900,
            border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Leer una fotografía",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight(600),
                        color = VoidColor.TextPrimary
                    )
                )
                Text(
                    text = "Selecciona una foto de un cuaderno, taller o documento. El reconocimiento de texto se procesa localmente; la imagen no se envía a un servidor.",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = VoidColor.TextSecondary
                    )
                )
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isProcessing) "Procesando imagen…" else "Seleccionar fotografía")
                }
                Text(
                    text = status,
                    style = TextStyle(fontSize = 12.sp, color = VoidColor.TextDisabled)
                )
                if (imageLabels.isNotEmpty()) {
                    Divider(color = VoidColor.BorderSubtle)
                    Text(
                        text = "ELEMENTOS DETECTADOS (ORIENTATIVO)",
                        style = TextStyle(
                            fontSize = 10.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight(600),
                            color = VoidColor.Cyan
                        )
                    )
                    Text(
                        text = imageLabels.joinToString(" · ") { tag ->
                            "${tag.label} (${(tag.confidence * 100).toInt()}%)"
                        },
                        style = TextStyle(fontSize = 13.sp, color = VoidColor.TextPrimary)
                    )
                }
                recognizedText?.let { text ->
                    if (text.isNotBlank()) {
                        Divider(color = VoidColor.BorderSubtle)
                        Text(
                            text = "TEXTO RECONOCIDO",
                            style = TextStyle(
                                fontSize = 10.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight(600),
                                color = VoidColor.Cyan
                            )
                        )
                        Text(
                            text = text,
                            style = TextStyle(fontSize = 13.sp, color = VoidColor.TextPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleDrawingSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("Dibujo sencillo de la contracultura") }
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("Bocetos locales: contracultura, paz, medio ambiente, ciencia o escuela.") }
    var isGenerating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val ownedBitmaps = remember { mutableListOf<Bitmap>() }

    DisposableEffect(ownedBitmaps) {
        onDispose {
            ownedBitmaps.forEach { bitmap -> if (!bitmap.isRecycled) bitmap.recycle() }
            ownedBitmaps.clear()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "SIMPLE DRAWING STUDIO",
            style = TextStyle(fontWeight = FontWeight(600), fontSize = 10.sp,
                letterSpacing = 3.sp, color = VoidColor.TextDisabled)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = VoidColor.Void900,
            border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Crear un dibujo básico",
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight(600),
                        color = VoidColor.TextPrimary))
                Text(
                    "Se dibuja en el teléfono con plantillas vectoriales: gratis, sin internet y sin subir tu texto. No es todavía generación libre con IA.",
                    style = TextStyle(fontSize = 12.sp, color = VoidColor.TextSecondary)
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("¿Qué dibujo necesitas?") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isGenerating
                )
                Button(
                    onClick = {
                        scope.launch {
                            isGenerating = true
                            status = "Creando boceto local…"
                            try {
                                val bitmap = withContext(Dispatchers.Default) {
                                    SimpleSketchGenerator.generate(prompt.trim(), size = 768)
                                }
                                ownedBitmaps.add(bitmap)
                                generatedBitmap = bitmap
                                status = "Boceto creado en el teléfono. Puedes guardarlo en Imágenes."
                            } catch (error: Exception) {
                                status = "No pude crear el boceto: ${error.message ?: "error"}"
                            } finally {
                                isGenerating = false
                            }
                        }
                    },
                    enabled = prompt.isNotBlank() && !isGenerating && !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isGenerating) "Creando…" else "Crear dibujo sencillo") }

                generatedBitmap?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Boceto sencillo creado localmente por Jarvis",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isSaving = true
                                try {
                                    saveSketchToGallery(context, bitmap)
                                    status = "Dibujo guardado en Imágenes/OpenJarvis."
                                } catch (error: Exception) {
                                    status = "No pude guardar el dibujo: ${error.message ?: "error"}"
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        enabled = !isSaving && !isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isSaving) "Guardando…" else "Guardar dibujo en galería") }
                }
                Text(status, style = TextStyle(fontSize = 12.sp, color = VoidColor.TextDisabled))
            }
        }
    }
}

private suspend fun saveSketchToGallery(context: android.content.Context, bitmap: Bitmap): Uri =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Jarvis_sketch_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/OpenJarvis")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("No se pudo crear el archivo de imagen")
        try {
            val output = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("No se pudo abrir el archivo para guardar")
            output.use {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                    throw IllegalStateException("La imagen no se pudo codificar")
                }
            }
            val completed = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completed, null, null)
            uri
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
    }

@Composable
private fun BottomNavBar(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = VoidColor.Void900
    ) {
        Column {
            Divider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = VoidColor.BorderSubtle
            )
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val items = listOf("Home", "Settings")
                
                items.forEachIndexed { index, item ->
                    val isSelected = item == "Home"
                    val isSettings = item == "Settings"
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            if (isSettings) onSettingsClick()
                        }
                    ) {
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = VoidColor.Violet.copy(alpha = 0.08f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (item == "Home") Icons.Filled.Task else Icons.Filled.Task,
                                        contentDescription = item,
                                        tint = VoidColor.Violet,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = item,
                                tint = VoidColor.TextDisabled,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m"
        else -> "${minutes / 60}h"
    }
}