package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Settings
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentLogEntry
import com.example.data.Goal
import com.example.data.PomodoroBlock
import com.example.data.Task
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Custom design theme colors overrides
val ColorNearBlack = Color(0xFF0E0F13)
val ColorSurfaceDark = Color(0xFF1A1B23)
val ColorBriefingDark = Color(0xFF16171D)
val ColorConsoleDark = Color(0xFF050507)
val ColorElectricIndigo = Color(0xFF6366F1)
val ColorAmberUrgent = Color(0xFFF59E0B)
val ColorMutedGreen = Color(0xFF10B981)
val ColorSlateText = Color(0xFFE2E8F0)
val ColorSlateSecondary = Color(0xFF94A3B8)

@Composable
fun TimePilotApp(viewModel: TimePilotViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val briefing by viewModel.dailyBriefing.collectAsState()
    val driftStatus by viewModel.driftStatus.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val toast by viewModel.toastMessage.collectAsState()
    val activeSuggestionTask by viewModel.activeTaskForSuggestion.collectAsState()
    val aiSuggestionText by viewModel.aiSuggestionText.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    var showAddTaskDialog by varShowAddTaskDialog()

    // Trigger auto-clear toasts after delay
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(3000)
            viewModel.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // ZONE 1: Left Sidebar (Wide screen only, else we render a collapsible overlay or standard bottom bar)
            if (isWideScreen) {
                LeftSidebar(
                    selectedTab = selectedTab,
                    onTabSelected = { viewModel.selectTab(it) },
                    onAddTaskClicked = { showAddTaskDialog = true },
                    isAnalyzing = isAnalyzing
                )
            }

            // ZONE 2: Center Canvas (Switches based on nav selection)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Top Bar with Greeting + Daily Briefing
                TopBar(
                    briefing = briefing,
                    driftStatus = driftStatus,
                    isAnalyzing = isAnalyzing,
                    onDriftCheckClicked = { viewModel.triggerDriftCheckAndReplan() },
                    onRefreshBriefing = { viewModel.refreshBriefing() },
                    isWideScreen = isWideScreen,
                    onMenuClicked = { viewModel.selectTab(if (selectedTab == "logs") "dashboard" else "logs") },
                    themeMode = themeMode,
                    onThemeModeChanged = { viewModel.setThemeMode(it) }
                )

                // Subview Router
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    when (selectedTab) {
                        "dashboard" -> DashboardView(
                            tasks = tasks,
                            viewModel = viewModel
                        )
                        "matrix" -> MatrixView(
                            tasks = tasks,
                            viewModel = viewModel
                        )
                        "calendar" -> CalendarView(
                            tasks = tasks,
                            viewModel = viewModel
                        )
                        "goals" -> GoalsView(
                            goals = goals,
                            tasks = tasks
                        )
                        "logs" -> LogsView(
                            logs = logs,
                            onClearLogs = { viewModel.clearAllLogs() }
                        )
                    }
                }

                // Mobile Console View (Agent Activity Log Console)
                if (!isWideScreen && selectedTab == "dashboard") {
                    MobileConsolePanel(logs = logs)
                }

                // Bottom bar for mobile viewports
                if (!isWideScreen) {
                    MobileBottomNav(
                        selectedTab = selectedTab,
                        onTabSelected = { viewModel.selectTab(it) },
                        onAddTaskClicked = { showAddTaskDialog = true }
                    )
                }
            }

            // ZONE 3: Right Sidebar (Agent activity logs - wide screen only)
            if (isWideScreen) {
                RightActivityLogPanel(
                    logs = logs,
                    isAnalyzing = isAnalyzing,
                    onClearLogs = { viewModel.clearAllLogs() }
                )
            }
        }

        // --- GLOBAL TOAST / ALERTS ---
        toast?.let {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 100.dp)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ColorElectricIndigo),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Action",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = it,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // --- ADD TASK DIALOG ---
        if (showAddTaskDialog) {
            AddTaskDialog(
                onDismiss = { showAddTaskDialog = false },
                onAdd = { title, desc, deadline, minutes ->
                    viewModel.addTaskAutonomously(title, desc, deadline, minutes)
                    showAddTaskDialog = false
                }
            )
        }

        // --- AI DELEGATION / ELIMINATION DECISION DIALOG ---
        activeSuggestionTask?.let { task ->
            AIRecommendationDialog(
                task = task,
                suggestionText = aiSuggestionText,
                onDismiss = { viewModel.clearSuggestion() },
                onActionConfirmed = { action ->
                    if (action == "delegate") {
                        viewModel.completeTaskDirectly(task, 0)
                    } else if (action == "eliminate") {
                        viewModel.deleteTask(task)
                    }
                    viewModel.clearSuggestion()
                }
            )
        }
    }
}

// Helpers for state tracking
@Composable
fun varShowAddTaskDialog() = remember { mutableStateOf(false) }

// --- LEFT SIDEBAR COMPONENT ---
@Composable
fun LeftSidebar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onAddTaskClicked: () -> Unit,
    isAnalyzing: Boolean
) {
    Column(
        modifier = Modifier
            .width(240.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(0.dp))
            .padding(16.dp)
    ) {
        // App Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            // Logo Container: Custom Vector App Icon Logo (replacing generic box)
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "Pilot Logo",
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.inverseSurface)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "TimePilot",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                )
                Text(
                    text = "Autonomous Agent",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Navigation Menu Items
        val menuItems = listOf(
            Triple("dashboard", "Dashboard", Icons.Default.Dashboard),
            Triple("matrix", "Eisenhower Matrix", Icons.Default.Grid4x4),
            Triple("calendar", "Calendar", Icons.Default.DateRange),
            Triple("goals", "Strategic Goals", Icons.Default.Flag),
            Triple("logs", "Agent Activity", Icons.Default.Terminal)
        )

        menuItems.forEach { (route, label, icon) ->
            val isSelected = selectedTab == route
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) ColorElectricIndigo.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable { onTabSelected(route) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("nav_item_$route"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    color = if (isSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Add Task Primary CTA Button
        Button(
            onClick = onAddTaskClicked,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_task_sidebar_button"),
            colors = ButtonDefaults.buttonColors(containerColor = ColorElectricIndigo),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add",
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Plan New Task",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

// --- TOP BAR COMPONENT ---
@Composable
fun TopBar(
    briefing: String,
    driftStatus: String,
    isAnalyzing: Boolean,
    onDriftCheckClicked: () -> Unit,
    onRefreshBriefing: () -> Unit,
    isWideScreen: Boolean,
    onMenuClicked: () -> Unit,
    themeMode: String,
    onThemeModeChanged: (String) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 12.dp)
    ) {
        // Top Row: Logo, Title, and On Track Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo & Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Logo Container: Custom Vector App Icon Logo (replacing unstyled TP box)
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "App Logo",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                )
                
                Text(
                    text = "TimePilot",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp
                )

                if (isAnalyzing) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Analyzing",
                        tint = ColorElectricIndigo,
                        modifier = Modifier
                            .size(14.dp)
                            .alpha(alphaAnim)
                    )
                    Text(
                        text = "REASONING...",
                        color = ColorElectricIndigo,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // On Track Badge & Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Drift Status badge
                val (statusColor, statusLabel) = when (driftStatus) {
                    "on_track" -> Pair(ColorMutedGreen, "On Track")
                    "minor_drift" -> Pair(ColorAmberUrgent, "Minor Drift")
                    else -> Pair(Color(0xFFEF4444), "Drift Correcting")
                }

                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(100.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(if (driftStatus == "major_drift") alphaAnim else 1.0f)
                            .background(statusColor, CircleShape)
                    )
                    Text(
                        text = statusLabel,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                }

                // Theme selection dropdown button
                Box {
                    var showThemeMenu by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { showThemeMenu = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .size(28.dp)
                    ) {
                        Icon(
                            imageVector = when (themeMode) {
                                "dark" -> Icons.Default.DarkMode
                                "white" -> Icons.Default.LightMode
                                else -> Icons.Default.Palette
                            },
                            contentDescription = "Change UI Theme",
                            tint = ColorElectricIndigo,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showThemeMenu,
                        onDismissRequest = { showThemeMenu = false },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.inverseSurface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Light Theme (White)", color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = null, tint = ColorAmberUrgent, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                onThemeModeChanged("white")
                                showThemeMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cinematic Dark Theme", color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = null, tint = ColorElectricIndigo, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                onThemeModeChanged("dark")
                                showThemeMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Default Theme (White)", color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = ColorMutedGreen, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                onThemeModeChanged("default")
                                showThemeMenu = false
                            }
                        )
                    }
                }

                // Diagnostic controls (Refresh and Simulate Drift as compact icons/buttons)
                IconButton(
                    onClick = onRefreshBriefing,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = onDriftCheckClicked,
                    modifier = Modifier
                        .background(ColorAmberUrgent.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .border(1.dp, ColorAmberUrgent, RoundedCornerShape(8.dp))
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Simulate Drift",
                        tint = ColorAmberUrgent,
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (!isWideScreen) {
                    IconButton(
                        onClick = onMenuClicked,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = "Logs",
                            tint = ColorElectricIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Daily Briefing Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ColorBriefingDark, RoundedCornerShape(16.dp))
                .border(0.5.dp, Color(0xFF2E2F38).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            // Sparkle icon in top right with opacity 20%
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.2f),
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.TopEnd)
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Daily Briefing • 09:00 AM",
                    color = ColorSlateSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = briefing,
                    color = ColorSlateText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(end = 24.dp) // Leave room for sparkle icon
                )
            }
        }
    }
}

// --- DASHBOARD: TODAY'S TIMELINE ---
@Composable
fun DashboardView(
    tasks: List<Task>,
    viewModel: TimePilotViewModel
) {
    val todayTasks = tasks.filter { it.scheduledSlot != null && it.status != "deleted" }
        .sortedBy { it.scheduledSlot?.startTime }

    // Dynamic date string matching the design layout (e.g. "Oct 24, 2023" or "Jun 24, 2026")
    val currentDateStr = remember {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Today's Plan Title Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "Today's Plan",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = currentDateStr,
                color = ColorElectricIndigo,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (todayTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tasks planned for today. Add a new task to engage the AI pilot.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
            }
        } else {
            // Timeline Box containing the vertical line and the task stream
            Box(modifier = Modifier.weight(1f)) {
                // Vertical Timeline Line: absolute left-[11px]
                Box(
                    modifier = Modifier
                        .padding(start = 11.dp)
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(Color(0xFF2E2F38)) // slate-800 equivalent
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Item 1: Current Time Indicator
                    item {
                        val currentTimeStr = remember {
                            SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Current time dot: w-6 h-6, border-4, ring-1
                            Box(
                                modifier = Modifier
                                    .padding(start = 0.dp) // center of 24dp size is 12dp which aligns perfectly with 11dp timeline line!
                                    .size(24.dp)
                                    .background(ColorNearBlack, CircleShape)
                                    .border(4.dp, ColorNearBlack, CircleShape)
                                    .border(1.dp, ColorElectricIndigo.copy(alpha = 0.3f), CircleShape) // Ring
                                    .background(ColorElectricIndigo, CircleShape)
                            )
                            
                            // Horizontal separator line
                            Box(
                                modifier = Modifier
                                    .height(1.dp)
                                    .weight(1f)
                                    .background(ColorElectricIndigo.copy(alpha = 0.5f))
                            )
                            
                            Text(
                                text = "NOW • $currentTimeStr",
                                color = ColorElectricIndigo,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }
                    }

                    // Item 2...N: Tasks
                    items(todayTasks) { task ->
                        TaskTimelineItem(task = task, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskTimelineItem(task: Task, viewModel: TimePilotViewModel) {
    val slot = task.scheduledSlot ?: return
    val urgentColor = if (task.quadrant == 1) ColorAmberUrgent else ColorElectricIndigo
    val quadrantLabel = when (task.quadrant) {
        1 -> "URGENT"
        2 -> "SCHEDULED"
        3 -> "DELEGATE"
        else -> "ELIMINATE"
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Timeline Dot: center aligned with the vertical line at 12dp
        Box(
            modifier = Modifier
                .padding(start = 4.dp, top = 16.dp) // start at 4dp with size 16dp puts center at 12dp! PERFECT!
                .size(16.dp)
                .background(MaterialTheme.colorScheme.background, CircleShape)
                .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                .background(urgentColor, CircleShape)
        )

        // Card Container: ml-10 relative
        Card(
            modifier = Modifier
                .padding(start = 36.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max) // For filling accent bar height
            ) {
                // Left Accent Stripe: border-l-4
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(urgentColor)
                )

                // Main details padding
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Quadrant Tag Badge & Time Range
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(urgentColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Q${task.quadrant} • $quadrantLabel",
                                    color = urgentColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            
                            Text(
                                text = "${slot.startTime} - ${slot.endTime}",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Complete Action Circle
                        if (task.status != "done") {
                            IconButton(
                                onClick = { viewModel.completeTaskDirectly(task, task.estimatedMinutes) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Complete",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Done",
                                tint = ColorMutedGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = task.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (task.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    // Render Pomodoro blocks as custom progress capsules:
                    if (task.pomodoroBlocks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Focus Sessions (${task.pomodoroBlocks.count { it.completed }}/${task.pomodoroBlocks.size})",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            task.pomodoroBlocks.forEach { block ->
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(
                                            if (block.completed) ColorMutedGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                        .clickable { viewModel.togglePomodoroBlock(task, block.id) }
                                )
                            }
                        }
                    }

                    // AI Suggestion delegation trigger
                    if (task.quadrant >= 3 && task.status != "done") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.analyzeTaskOptimization(task) },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorElectricIndigo.copy(alpha = 0.15f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ColorElectricIndigo),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(28.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Optimize",
                                tint = ColorElectricIndigo,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (task.quadrant == 3) "AI Delegation Assistant" else "AI Elimination Inspector",
                                color = ColorElectricIndigo,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- EISENHOWER MATRIX VIEW ---
@Composable
fun MatrixView(
    tasks: List<Task>,
    viewModel: TimePilotViewModel
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Eisenhower Decision Matrix",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "AI-evaluated cognitive categorization. Drag or switch quadrants to update priorities.",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2x2 Grid of Quadrants
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuadrantCard(
                    title = "Q1: DO NOW",
                    subtitle = "Urgent & Important",
                    tasks = tasks.filter { it.quadrant == 1 && it.status != "done" },
                    backgroundColor = ColorAmberUrgent.copy(alpha = 0.08f),
                    borderColor = ColorAmberUrgent,
                    modifier = Modifier.weight(1f),
                    onMoveTask = { task, q -> viewModel.moveTaskToQuadrant(task, q) }
                )
                QuadrantCard(
                    title = "Q2: SCHEDULE",
                    subtitle = "Important, Not Urgent",
                    tasks = tasks.filter { it.quadrant == 2 && it.status != "done" },
                    backgroundColor = ColorElectricIndigo.copy(alpha = 0.08f),
                    borderColor = ColorElectricIndigo,
                    modifier = Modifier.weight(1f),
                    onMoveTask = { task, q -> viewModel.moveTaskToQuadrant(task, q) }
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuadrantCard(
                    title = "Q3: DELEGATE",
                    subtitle = "Urgent, Not Important",
                    tasks = tasks.filter { it.quadrant == 3 && it.status != "done" },
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f),
                    onMoveTask = { task, q -> viewModel.moveTaskToQuadrant(task, q) }
                )
                QuadrantCard(
                    title = "Q4: ELIMINATE",
                    subtitle = "Neither urgent nor important",
                    tasks = tasks.filter { it.quadrant == 4 && it.status != "done" },
                    backgroundColor = Color(0xFFEF4444).copy(alpha = 0.06f),
                    borderColor = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f),
                    onMoveTask = { task, q -> viewModel.moveTaskToQuadrant(task, q) }
                )
            }
        }
    }
}

@Composable
fun QuadrantCard(
    title: String,
    subtitle: String,
    tasks: List<Task>,
    backgroundColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onMoveTask: (Task, Int) -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxHeight()
            .border(1.dp, borderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 10.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .background(borderColor.copy(alpha = 0.2f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${tasks.size}",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.5f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Quadrant Clear",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tasks) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = task.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${task.estimatedMinutes}m · ${task.deadline}",
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontSize = 10.sp
                                    )

                                    // Quick toggle selector to transfer quadrants
                                    Row {
                                        val otherQuadrants = (1..4).filter { it != task.quadrant }
                                        otherQuadrants.forEach { targetQ ->
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp)
                                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), CircleShape)
                                                    .clickable { onMoveTask(task, targetQ) }
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "Q$targetQ",
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- WEEK CALENDAR VIEW ---
@Composable
fun CalendarView(
    tasks: List<Task>,
    viewModel: TimePilotViewModel
) {
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val todayIndex = 2 // Simulated Wednesday for demonstration consistency

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Calendar Board",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Weekly scheduled block-outs, managed autonomously",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Week Day Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weekDays.forEachIndexed { index, day ->
                val isToday = index == todayIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (isToday) ColorElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, if (isToday) ColorElectricIndigo else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day,
                            color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${22 + index}", // June 2026 dummy dates
                            color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Schedule Items List in Calendar
        Text(
            text = "Scheduled Timeblocks",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        val scheduledItems = tasks.filter { it.scheduledSlot != null && it.status != "deleted" }
            .sortedBy { it.scheduledSlot?.startTime }

        if (scheduledItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No scheduled blocks.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(scheduledItems) { task ->
                    val slot = task.scheduledSlot ?: return@items
                    val categoryColor = if (task.quadrant == 1) ColorAmberUrgent else ColorElectricIndigo
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp, 36.dp)
                                    .background(categoryColor, RoundedCornerShape(3.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Scheduled Slot: ${slot.startTime} - ${slot.endTime} (${task.estimatedMinutes} mins)",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 12.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(categoryColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Q${task.quadrant}",
                                    color = categoryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- STRATEGIC GOALS VIEW ---
@Composable
fun GoalsView(
    goals: List<Goal>,
    tasks: List<Task>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Strategic Goals",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Connect messy, daily tasks to long-term accomplishments",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (goals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No goal tracking active.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(goals) { goal ->
                    val goalTasks = tasks.filter { goal.linkedTaskIds.contains(it.id) }
                    val progress = goal.progressPercent / 100f

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = goal.title,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (goal.type == "short_term") "Short-term objective" else "Long-term vision",
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = "${goal.progressPercent}%",
                                    color = ColorElectricIndigo,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ColorElectricIndigo,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Contributing Tasks (${goalTasks.count { it.status == "done" }}/${goalTasks.size}):",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            if (goalTasks.isEmpty()) {
                                Text(
                                    text = "No tasks linked yet.",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            } else {
                                goalTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (task.status == "done") Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                            contentDescription = "Status",
                                            tint = if (task.status == "done") ColorMutedGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = task.title,
                                            color = if (task.status == "done") MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- AGENT ACTIVITY LOGS VIEW ---
@Composable
fun LogsView(
    logs: List<AgentLogEntry>,
    onClearLogs: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Agent Activity Logs",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Real-time stream of autonomous pilot reasoning",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
            TextButton(onClick = onClearLogs) {
                Text("Clear History", color = Color(0xFFEF4444), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No pilot operations logged yet.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs) { log ->
                    LogTerminalCard(log = log)
                }
            }
        }
    }
}

// --- RIGHT ACTIVITY LOG PANEL (WIDE DESKTOP VIEW) ---
@Composable
fun RightActivityLogPanel(
    logs: List<AgentLogEntry>,
    isAnalyzing: Boolean,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(0.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = "Terminal",
                    tint = ColorElectricIndigo,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Agent Activity Stream",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = "CLEAR",
                color = Color(0xFFEF4444),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clickable { onClearLogs() }
                    .padding(4.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Monospace Terminal stream
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SYSTEM STANDBY.\nAwaiting workflow triggers...",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    LogTerminalCard(log = log)
                }
            }
        }
    }
}

@Composable
fun LogTerminalCard(log: AgentLogEntry) {
    val timeStr = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(log.timestamp))

    val (toolColor, icon) = when (log.toolCalled) {
        "classify_task" -> Pair(ColorElectricIndigo, Icons.Default.AutoAwesome)
        "break_into_pomodoros" -> Pair(ColorMutedGreen, Icons.Default.Sync)
        "auto_schedule_task" -> Pair(Color(0xFF8B5CF6), Icons.Default.DateRange)
        "detect_drift" -> Pair(ColorAmberUrgent, Icons.Default.Warning)
        "replan_day" -> Pair(Color(0xFFEC4899), Icons.Default.Sync)
        "suggest_delegation_or_elimination" -> Pair(Color(0xFF06B6D4), Icons.Default.AutoAwesome)
        else -> Pair(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), Icons.Default.Terminal)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Tool",
                    tint = toolColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = log.toolCalled.uppercase(),
                    color = toolColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = timeStr,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "> Input: ${log.inputSummary}",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp
        )
        Text(
            text = "> Output: ${log.outputSummary}",
            color = ColorMutedGreen,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp
        )
        Text(
            text = "Reasoning: ${log.reasoningText}",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// --- MOBILE CONSOLE PANEL COMPONENT ---
@Composable
fun MobileConsolePanel(logs: List<AgentLogEntry>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
    ) {
        // Console Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = "Console",
                    tint = ColorElectricIndigo,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AGENT ACTIVITY LOG",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            // Two small decorative dots
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(6.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape))
                Box(modifier = Modifier.size(6.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape))
            }
        }

        // Logs Stream
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Awaiting pilot operations...",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(logs.takeLast(5).reversed()) { log ->
                    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                    val toolColor = when (log.toolCalled) {
                        "classify_task" -> ColorAmberUrgent
                        "detect_drift" -> ColorAmberUrgent
                        "auto_schedule_task" -> ColorElectricIndigo
                        else -> ColorMutedGreen
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = timeStr,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = log.toolCalled,
                            color = toolColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = log.outputSummary,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// --- MOBILE BOTTOM NAV COMPONENT ---
@Composable
fun MobileBottomNav(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onAddTaskClicked: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(0.dp))
    ) {
        // Nav tab row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 1: Plan
            val tabPlanSelected = selectedTab == "dashboard"
            Column(
                modifier = Modifier
                    .clickable { onTabSelected("dashboard") }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Dashboard,
                    contentDescription = "Plan",
                    tint = if (tabPlanSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "PLAN",
                    color = if (tabPlanSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Tab 2: Matrix
            val tabMatrixSelected = selectedTab == "matrix"
            Column(
                modifier = Modifier
                    .clickable { onTabSelected("matrix") }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Grid4x4,
                    contentDescription = "Matrix",
                    tint = if (tabMatrixSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "MATRIX",
                    color = if (tabMatrixSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Empty spacer for middle overlapping FAB
            Spacer(modifier = Modifier.width(56.dp))

            // Tab 3: Logs
            val tabLogsSelected = selectedTab == "logs"
            Column(
                modifier = Modifier
                    .clickable { onTabSelected("logs") }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = "Logs",
                    tint = if (tabLogsSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "LOGS",
                    color = if (tabLogsSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Tab 4: Goals
            val tabGoalsSelected = selectedTab == "goals"
            Column(
                modifier = Modifier
                    .clickable { onTabSelected("goals") }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = "Goals",
                    tint = if (tabGoalsSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "GOALS",
                    color = if (tabGoalsSelected) ColorElectricIndigo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Floating Action Button absolutely positioned in the middle, overlapping the nav
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-20).dp) // absolute offset
                .size(48.dp)
                .background(ColorElectricIndigo, CircleShape)
                .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                .clickable { onAddTaskClicked() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Task",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// --- ADD TASK DIALOG COMPONENT ---
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("Today") }
    var minutes by remember { mutableStateOf(60f) }

    val deadlineOptions = listOf("Today", "Tomorrow", "In 3 days", "In 5 days")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Plan",
                    tint = ColorElectricIndigo,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Add Messy Task to Pilot",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = ColorSurfaceDark,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title or Description") },
                    placeholder = { Text("e.g. Prep study guides for final exam tomorrow") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ColorElectricIndigo,
                        unfocusedBorderColor = Color(0xFF2E2F38)
                    )
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Detailed Context (optional)") },
                    placeholder = { Text("e.g. Read lecture slides and practice architecture formulas.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ColorElectricIndigo,
                        unfocusedBorderColor = Color(0xFF2E2F38)
                    )
                )

                // Deadline chips Selector
                Column {
                    Text(
                        text = "Suggested Timeline:",
                        color = ColorSlateText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        deadlineOptions.forEach { option ->
                            val isSelected = deadline == option
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) ColorElectricIndigo else ColorNearBlack,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(1.dp, if (isSelected) ColorElectricIndigo else Color(0xFF2E2F38), RoundedCornerShape(8.dp))
                                    .clickable { deadline = option }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option,
                                    color = if (isSelected) Color.White else ColorSlateSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Estimated time slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated Focus: ${minutes.toInt()} mins",
                            color = ColorSlateText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { /* Simulated voice entry trigger */ },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice",
                                tint = ColorElectricIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Slider(
                        value = minutes,
                        onValueChange = { minutes = it },
                        valueRange = 15f..180f,
                        steps = 10,
                        colors = SliderDefaults.colors(
                            thumbColor = ColorElectricIndigo,
                            activeTrackColor = ColorElectricIndigo,
                            inactiveTrackColor = ColorNearBlack
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, desc, deadline, minutes.toInt()) },
                colors = ButtonDefaults.buttonColors(containerColor = ColorElectricIndigo),
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("task_submit_button")
            ) {
                Text("Launch AI Pilot", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ColorSlateSecondary)
            }
        }
    )
}

// --- AI SUGGESTION RECOMMENDER DIALOG COMPONENT ---
@Composable
fun AIRecommendationDialog(
    task: Task,
    suggestionText: String?,
    onDismiss: () -> Unit,
    onActionConfirmed: (String) -> Unit
) {
    val isDelegate = task.quadrant == 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Reasoner",
                    tint = ColorElectricIndigo,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isDelegate) "AI Delegation Counsel" else "AI Elimination Inspector",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = ColorSurfaceDark,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Analyzing Task: '${task.title}'",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ColorNearBlack, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    if (suggestionText == null) {
                        Text(
                            text = "Calculating optimal focus-yield values...",
                            color = ColorSlateSecondary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        Text(
                            text = suggestionText,
                            color = ColorSlateText,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (suggestionText != null) {
                Button(
                    onClick = { onActionConfirmed(if (isDelegate) "delegate" else "eliminate") },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDelegate) ColorElectricIndigo else Color(0xFFEF4444))
                ) {
                    Text(if (isDelegate) "Delegate & Clear" else "Eliminate Task", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = ColorSlateSecondary)
            }
        }
    )
}

// Custom Coroutine Flow inline delay
private suspend fun delay(timeMillis: Long) {
    kotlinx.coroutines.delay(timeMillis)
}
