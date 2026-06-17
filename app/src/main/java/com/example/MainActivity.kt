package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DailyCapacityEntity
import com.example.data.EventEntity
import com.example.data.TaskEntity
import com.example.ui.AiAdviceUiState
import com.example.ui.CapacityViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.*
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_screen")
                ) { innerPadding ->
                    CapacityAppContent(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CapacityAppContent(
    modifier: Modifier = Modifier,
    viewModel: CapacityViewModel = viewModel()
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val todayCapacity by viewModel.todayCapacity.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val aiAdviceState by viewModel.aiAdviceState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) } // 0 = Dashboard, 1 = Daily Tasks & Hours, 2 = Event Registry

    val capacity = todayCapacity ?: DailyCapacityEntity("", 8.0, 0.0)

    // Calculate Productivity Score (PS = (Completed Tasks / Total Tasks) * 100)
    val totalTasksCount = tasks.size
    val completedTasksCount = tasks.count { it.isCompleted }
    val productivityScore = if (totalTasksCount > 0) {
        (completedTasksCount.toDouble() / totalTasksCount * 100).toInt()
    } else {
        0
    }

    // Calculate Burnout Score (BS = Work Hours / Available Hours)
    val burnoutScore = if (capacity.availableHours > 0) {
        capacity.workedHours / capacity.availableHours
    } else {
        0.0
    }

    Column(
        modifier = modifier
            .background(HighDensityBg)
    ) {
        // --- Custom Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CAPACITY ANALYST",
                    style = MaterialTheme.typography.labelSmall,
                    color = HighDensityPrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Daily Pulse",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HighDensityTextDark
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(HighDensityPrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "JD",
                    style = MaterialTheme.typography.bodyLarge,
                    color = HighDensityOnPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // --- Custom Navigation Tabs ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .background(HighDensityCardProd, RoundedCornerShape(24.dp))
                .padding(4.dp)
        ) {
            val tabTitles = listOf("Dashboard", "Tasks & Hours", "Events")
            tabTitles.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) HighDensityPrimary else Color.Transparent)
                        .clickable { selectedTab = index }
                        .padding(vertical = 10.dp)
                        .testTag("tab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) HighDensityWhite else HighDensityTextSub,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // --- Main Content Area ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    productivityScore = productivityScore,
                    completedTasks = completedTasksCount,
                    totalTasks = totalTasksCount,
                    burnoutScore = burnoutScore,
                    capacity = capacity,
                    events = events,
                    aiAdviceState = aiAdviceState,
                    onGetAdvice = { query -> viewModel.fetchAiAdvice(query) }
                )
                1 -> TasksAndHoursScreen(
                    tasks = tasks,
                    capacity = capacity,
                    onAddTask = { viewModel.addTask(it) },
                    onToggleTask = { viewModel.toggleTask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onUpdateHours = { avail, worked -> viewModel.updateHours(avail, worked) }
                )
                2 -> EventsScreen(
                    events = events,
                    onAddEvent = { name, desc, r, l, n -> viewModel.addEvent(name, desc, r, l, n) },
                    onToggleSkip = { event, skip -> viewModel.toggleEventAction(event, skip) },
                    onDeleteEvent = { viewModel.deleteEvent(it) }
                )
            }
        }
    }
}

// ==================== DASHBOARD SCREEN ====================

@Composable
fun DashboardScreen(
    productivityScore: Int,
    completedTasks: Int,
    totalTasks: Int,
    burnoutScore: Double,
    capacity: DailyCapacityEntity,
    events: List<EventEntity>,
    aiAdviceState: AiAdviceUiState,
    onGetAdvice: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    var customQuery by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Productivity Score Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HighDensityBorder, RoundedCornerShape(28.dp))
                .testTag("productivity_card"),
            colors = CardDefaults.cardColors(containerColor = HighDensityCardProd),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .background(HighDensityPrimary, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Productivity Icon",
                            tint = HighDensityWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "PRODUCTIVITY SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighDensityPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$productivityScore%",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Light,
                            color = HighDensityTextDark
                        )
                    }
                }

                // Custom Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(HighDensityGaugeTrack, RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = (productivityScore / 100f).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(HighDensityPrimary, RoundedCornerShape(4.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tasks: $completedTasks / $totalTasks completed",
                        style = MaterialTheme.typography.labelMedium,
                        color = HighDensityTextSub,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (productivityScore >= 80) "Exceptional Pace" else "Keep pushing!",
                        style = MaterialTheme.typography.labelMedium,
                        color = HighDensityPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Burnout Score Card
        val burnoutRiskText = when {
            burnoutScore < 0.7 -> "Safe State"
            burnoutScore in 0.7..0.9 -> "Warning State"
            else -> "Overloaded State"
        }
        val burnoutRiskColor = when {
            burnoutScore < 0.7 -> HighDensityGaugeGreen
            burnoutScore in 0.7..0.9 -> HighDensityGaugeYellow
            else -> HighDensityRiskWarning
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HighDensityBorderBurnout, RoundedCornerShape(28.dp))
                .testTag("burnout_card"),
            colors = CardDefaults.cardColors(containerColor = HighDensityCardBurnout),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BURNOUT RISK",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighDensityRiskWarning,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = burnoutRiskText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = HighDensityTextDark
                        )
                    }
                    Text(
                        text = String.format("%.2f", burnoutScore),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Light,
                        color = HighDensityRiskWarning
                    )
                }

                // Multi-color Custom Gauge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(HighDensityGaugeTrack)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(0.7f)
                                .fillMaxHeight()
                                .background(HighDensityGaugeGreen)
                        )
                        Spacer(modifier = Modifier.width(1.dp).fillMaxHeight().background(HighDensityWhite))
                        Box(
                            modifier = Modifier
                                .weight(0.2f)
                                .fillMaxHeight()
                                .background(HighDensityGaugeYellow)
                        )
                        Spacer(modifier = Modifier.width(1.dp).fillMaxHeight().background(HighDensityWhite))
                        Box(
                            modifier = Modifier
                                .weight(0.1f)
                                .fillMaxHeight()
                                .background(HighDensityGaugeRed)
                        )
                    }

                    // Needle/Indicator overlay based on total burnoutScore
                    val positionFraction = burnoutScore.toFloat().coerceIn(0f, 1.2f) / 1.2f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = positionFraction)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp, 12.dp)
                                .background(HighDensityRiskWarning, RoundedCornerShape(1.dp))
                                .border(1.dp, HighDensityWhite)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(HighDensityRiskWarning)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${capacity.workedHours}h Worked",
                            style = MaterialTheme.typography.labelMedium,
                            color = HighDensityTextSub,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(HighDensityTextSub.copy(alpha = 0.3F))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${capacity.availableHours}h Limit",
                            style = MaterialTheme.typography.labelMedium,
                            color = HighDensityTextSub.copy(alpha = 0.6F),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3. AI Counselor High-Intelligence Thinking Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, HighDensityPrimary.copy(alpha = 0.3F), RoundedCornerShape(28.dp))
                .testTag("ai_counselor_card"),
            colors = CardDefaults.cardColors(containerColor = HighDensityWhite),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Thinking Mode Icon",
                            tint = HighDensityPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "HIGH-INTELLIGENCE COUNSELOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighDensityPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(HighDensityPrimary.copy(alpha = 0.1F), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "GEMINI 3.1 PRO",
                            color = HighDensityPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "Let Gemini analyze your actual work hours, tasks, and proposed hackathons with High-Thinking reasoning to evaluate if you should proceed or sit back.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HighDensityTextSub
                )

                OutlinedTextField(
                    value = customQuery,
                    onValueChange = { customQuery = it },
                    placeholder = { Text("Ask advice (e.g., Should I attend the hackathon given my burnout warning?)", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_query_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HighDensityPrimary,
                        unfocusedBorderColor = HighDensityBorder
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboardController?.hide()
                        if (customQuery.isNotBlank()) {
                            onGetAdvice(customQuery)
                        } else {
                            onGetAdvice("Should I participate in these upcoming hackathons and events given my current capacity, productivity, and burnout risk?")
                        }
                    })
                )

                Button(
                    onClick = {
                        keyboardController?.hide()
                        if (customQuery.isNotBlank()) {
                            onGetAdvice(customQuery)
                        } else {
                            onGetAdvice("Should I participate in these upcoming hackathons and events given my current capacity, productivity, and burnout risk?")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HighDensityDarkCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_ai_button")
                ) {
                    Icon(Icons.Default.Star, contentDescription = "Sparkle", tint = HighDensityWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Compute AI Recommendation",
                        color = HighDensityWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // AI Response Section
                when (aiAdviceState) {
                    is AiAdviceUiState.Initial -> {}
                    is AiAdviceUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = HighDensityPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Gemini High Thinking: Analyzing logs...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HighDensityPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    is AiAdviceUiState.Success -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = HighDensityCardProd),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, HighDensityBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Advisor Icon",
                                        tint = HighDensityPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "AI Counselor Directive",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HighDensityPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = aiAdviceState.advice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HighDensityTextDark,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                    is AiAdviceUiState.Error -> {
                        Text(
                            text = "Advisory compilation failed: ${aiAdviceState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HighDensityRiskWarning,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }

        // 4. Quick Event Values Overview
        if (events.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "UPCOMING HACKATHONS REVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = HighDensityTextSub,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                events.filter { !it.isSkipped }.forEach { event ->
                    val evs = event.reward + event.learning + event.networking
                    val isHighVal = evs >= 20

                    Card(
                        colors = CardDefaults.cardColors(containerColor = HighDensityWhite),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, HighDensityBorder, RoundedCornerShape(24.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = event.name,
                                    fontWeight = FontWeight.Bold,
                                    color = HighDensityTextDark,
                                    style = MaterialTheme.typography.bodyLarge
                                )

                                if (isHighVal) {
                                    Box(
                                        modifier = Modifier
                                            .background(HighDensityPrimary.copy(alpha = 0.1F), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "RECOMMENDED",
                                            color = HighDensityPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .background(HighDensityTextSub.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "OPTIONAL",
                                            color = HighDensityTextSub,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = event.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = HighDensityTextSub
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AttributeBadge(label = "Reward", valStr = event.reward.toString())
                                    AttributeBadge(label = "Learn", valStr = event.learning.toString())
                                    AttributeBadge(label = "Network", valStr = event.networking.toString())
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = "EVS Score:", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = HighDensityTextSub)
                                    Text(text = "$evs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttributeBadge(label: String, valStr: String) {
    Box(
        modifier = Modifier
            .background(HighDensityCardProd, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label, fontSize = 10.sp, color = HighDensityTextSub, fontWeight = FontWeight.Bold)
            Text(text = valStr, fontSize = 10.sp, color = HighDensityPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

// ==================== TASK & HOURS SCREEN ====================

@Composable
fun TasksAndHoursScreen(
    tasks: List<TaskEntity>,
    capacity: DailyCapacityEntity,
    onAddTask: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onUpdateHours: (Double, Double) -> Unit
) {
    val scrollState = rememberScrollState()
    var rawTaskTitle by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Hours Calculator Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HighDensityBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = HighDensityWhite),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "CAPACITY HOURS CALCULATOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = HighDensityPrimary,
                    fontWeight = FontWeight.Bold
                )

                // Available Hours Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Daily Available Hours", style = MaterialTheme.typography.bodyMedium, color = HighDensityTextDark)
                        Text(text = "${String.format("%.1f", capacity.availableHours)} hrs", fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = capacity.availableHours.toFloat(),
                        onValueChange = { onUpdateHours(it.toDouble(), capacity.workedHours) },
                        valueRange = 1f..24f,
                        steps = 46, // increments of 0.5
                        colors = SliderDefaults.colors(
                            thumbColor = HighDensityPrimary,
                            activeTrackColor = HighDensityPrimary,
                            inactiveTrackColor = HighDensityGaugeTrack
                        ),
                        modifier = Modifier.testTag("available_hours_slider")
                    )
                }

                // Worked Hours Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Worked Hours Today", style = MaterialTheme.typography.bodyMedium, color = HighDensityTextDark)
                        Text(text = "${String.format("%.1f", capacity.workedHours)} hrs", fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = capacity.workedHours.toFloat().coerceAtMost(capacity.availableHours.toFloat()),
                        onValueChange = { onUpdateHours(capacity.availableHours, it.toDouble()) },
                        valueRange = 0f..capacity.availableHours.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = HighDensityPrimary,
                            activeTrackColor = HighDensityPrimary,
                            inactiveTrackColor = HighDensityGaugeTrack
                        ),
                        modifier = Modifier.testTag("worked_hours_slider")
                    )
                }
            }
        }

        // Daily Checklist Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HighDensityBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = HighDensityWhite),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DAILY TASK LIST",
                    style = MaterialTheme.typography.labelSmall,
                    color = HighDensityPrimary,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rawTaskTitle,
                        onValueChange = { rawTaskTitle = it },
                        placeholder = { Text("Enter a task title...", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_title_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HighDensityPrimary,
                            unfocusedBorderColor = HighDensityBorder
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (rawTaskTitle.isNotBlank()) {
                                onAddTask(rawTaskTitle)
                                rawTaskTitle = ""
                            }
                            keyboardController?.hide()
                        })
                    )

                    Button(
                        onClick = {
                            if (rawTaskTitle.isNotBlank()) {
                                onAddTask(rawTaskTitle)
                                rawTaskTitle = ""
                            }
                            keyboardController?.hide()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("add_task_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Task")
                    }
                }

                if (tasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tasks listed for today yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HighDensityTextSub,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("tasks_list")
                    ) {
                        tasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HighDensityBg, RoundedCornerShape(16.dp))
                                    .clickable { onToggleTask(task) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("task_item_${task.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = { onToggleTask(task) },
                                        colors = CheckboxDefaults.colors(checkedColor = HighDensityPrimary),
                                        modifier = Modifier.testTag("task_check_box_${task.id}")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (task.isCompleted) HighDensityTextSub.copy(alpha = 0.6f) else HighDensityTextDark,
                                        textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteTask(task) },
                                    modifier = Modifier.testTag("delete_task_${task.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = HighDensityRiskWarning.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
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

// ==================== EVENTS SCREEN ====================

@Composable
fun EventsScreen(
    events: List<EventEntity>,
    onAddEvent: (String, String, Int, Int, Int) -> Unit,
    onToggleSkip: (EventEntity, Boolean) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit
) {
    val scrollState = rememberScrollState()
    var eventName by remember { mutableStateOf("") }
    var eventDesc by remember { mutableStateOf("") }

    var sliderReward by remember { mutableFloatStateOf(5f) }
    var sliderLearn by remember { mutableFloatStateOf(5f) }
    var sliderNetwork by remember { mutableFloatStateOf(5f) }

    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Event Creation Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HighDensityBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = HighDensityWhite),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "REGISTER NEW EVENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = HighDensityPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    label = { Text("Hackathon or Event Name", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_name_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HighDensityPrimary,
                        unfocusedBorderColor = HighDensityBorder
                    )
                )

                OutlinedTextField(
                    value = eventDesc,
                    onValueChange = { eventDesc = it },
                    label = { Text("Brief Description", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_desc_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HighDensityPrimary,
                        unfocusedBorderColor = HighDensityBorder
                    )
                )

                // Sliders for Reward, Learning, Networking metrics (1-10)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Reward Score
                    Column {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Reward Potential (1-10)", fontSize = 13.sp, color = HighDensityTextDark)
                            Text(text = "${sliderReward.toInt()}", fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                        }
                        Slider(
                            value = sliderReward,
                            onValueChange = { sliderReward = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary),
                            modifier = Modifier.testTag("slider_reward")
                        )
                    }

                    // Learn Score
                    Column {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Learning Potential (1-10)", fontSize = 13.sp, color = HighDensityTextDark)
                            Text(text = "${sliderLearn.toInt()}", fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                        }
                        Slider(
                            value = sliderLearn,
                            onValueChange = { sliderLearn = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary),
                            modifier = Modifier.testTag("slider_learn")
                        )
                    }

                    // Network Score
                    Column {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Networking Potential (1-10)", fontSize = 13.sp, color = HighDensityTextDark)
                            Text(text = "${sliderNetwork.toInt()}", fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                        }
                        Slider(
                            value = sliderNetwork,
                            onValueChange = { sliderNetwork = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary),
                            modifier = Modifier.testTag("slider_network")
                        )
                    }
                }

                Button(
                    onClick = {
                        if (eventName.isNotBlank()) {
                            onAddEvent(
                                eventName,
                                eventDesc,
                                sliderReward.toInt(),
                                sliderLearn.toInt(),
                                sliderNetwork.toInt()
                            )
                            eventName = ""
                            eventDesc = ""
                            sliderReward = 5f
                            sliderLearn = 5f
                            sliderNetwork = 5f
                        }
                        keyboardController?.hide()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_event_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = HighDensityWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Add Event to Agenda", color = HighDensityWhite, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Event Schedule List
        Text(
            text = "REGISTERED AGENDA",
            style = MaterialTheme.typography.labelSmall,
            color = HighDensityTextSub,
            fontWeight = FontWeight.Bold
        )

        if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No events registered in database yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HighDensityTextSub,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("events_list")
            ) {
                events.forEach { event ->
                    val totalEvs = event.reward + event.learning + event.networking
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (event.isSkipped) HighDensityBg else HighDensityWhite
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (event.isSkipped) HighDensityBorder.copy(alpha = 0.5f) else HighDensityBorder,
                                RoundedCornerShape(24.dp)
                            )
                            .testTag("event_item_${event.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (event.isSkipped) HighDensityTextSub.copy(alpha = 0.6f) else HighDensityTextDark,
                                        textDecoration = if (event.isSkipped) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                    )
                                    Text(
                                        text = event.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HighDensityTextSub
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { onToggleSkip(event, !event.isSkipped) },
                                        modifier = Modifier.testTag("skip_event_${event.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (event.isSkipped) Icons.Filled.PlayArrow else Icons.Default.Close,
                                            contentDescription = "Skip toggle",
                                            tint = if (event.isSkipped) HighDensityPrimary else HighDensityRiskWarning
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeleteEvent(event) },
                                        modifier = Modifier.testTag("delete_event_${event.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = HighDensityTextSub.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AttributeBadge(label = "Reward", valStr = event.reward.toString())
                                    AttributeBadge(label = "Learn", valStr = event.learning.toString())
                                    AttributeBadge(label = "Network", valStr = event.networking.toString())
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(text = "EVS:", fontSize = 11.sp, color = HighDensityTextSub)
                                    Text(
                                        text = "$totalEvs",
                                        fontWeight = FontWeight.Bold,
                                        color = HighDensityPrimary,
                                        fontSize = 15.sp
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
