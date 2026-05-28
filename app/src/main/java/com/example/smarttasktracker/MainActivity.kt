package com.example.smarttasktracker

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: TaskViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colorScheme = if (Build.VERSION.SDK_INT >= 31) {
                dynamicDarkColorScheme(this)
            } else {
                darkColorScheme()
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun MainNavigation(viewModel: TaskViewModel) {
    var showSplash by remember { mutableStateOf(true) }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = {
            (fadeIn(animationSpec = tween(800, easing = LinearOutSlowInEasing)) + 
             scaleIn(initialScale = 0.8f, animationSpec = tween(800))) togetherWith 
            (fadeOut(animationSpec = tween(800)) + 
             scaleOut(targetScale = 1.2f, animationSpec = tween(800)))
        },
        label = "SplashTransition"
    ) { isSplash ->
        if (isSplash) {
            SplashScreen(onFinished = { showSplash = false })
        } else {
            TodoScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val iconScale = remember { Animatable(0f) }
    val iconRotate = remember { Animatable(-180f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffset = remember { Animatable(100f) }
    val backgroundPulse = rememberInfiniteTransition(label = "Pulse")
    
    val pulseScale by backgroundPulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    LaunchedEffect(Unit) {
        launch {
            iconScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
        launch {
            iconRotate.animateTo(0f, tween(1200, easing = FastOutSlowInEasing))
        }
        delay(600)
        launch { textAlpha.animateTo(1f, tween(1000)) }
        launch { textOffset.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                .alpha(0.1f)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(160.dp)
                    .scale(iconScale.value)
                    .rotate(iconRotate.value)
            )
            Spacer(Modifier.height(32.dp))
            Column(
                modifier = Modifier.offset(y = textOffset.value.dp).alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Task Master", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, letterSpacing = 2.sp)
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Master your day, one task at a time",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Text(
            text = "Created by Dhruv",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .alpha(textAlpha.value),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(viewModel: TaskViewModel) {
    val taskList by viewModel.allTasks.collectAsState(initial = emptyList())
    var taskTitle by remember { mutableStateOf("") }
    var taskCategory by remember { mutableStateOf("") }
    
    // Using a Calendar to track the combined date and time
    var calendar by remember { mutableStateOf(Calendar.getInstance()) }
    var hasSetReminder by remember { mutableStateOf(false) }
    
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var isInputVisible by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Task Master", fontWeight = FontWeight.Bold, letterSpacing = 1.sp) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp))
            )
        },
        floatingActionButton = {
            val rotation by animateFloatAsState(if (isInputVisible) 45f else 0f, label = "FABRotate")
            FloatingActionButton(
                onClick = { 
                    if (isInputVisible) {
                        isInputVisible = false
                        editingTask = null
                        taskTitle = ""
                        taskCategory = ""
                        hasSetReminder = false
                        calendar = Calendar.getInstance()
                    } else {
                        isInputVisible = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, "Add", modifier = Modifier.rotate(rotation))
            }
        }
    ) { paddingValues ->
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            AnimatedVisibility(
                visible = isInputVisible,
                enter = expandVertically(spring(stiffness = Spring.StiffnessLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(Modifier.fillMaxWidth().padding(16.dp), RoundedCornerShape(24.dp), CardDefaults.cardColors(MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (editingTask == null) "What's the plan?" else "Edit Task", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(taskTitle, { taskTitle = it }, label = { Text("Task Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(taskCategory, { taskCategory = it }, label = { Text("Category (Optional)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                        
                        Spacer(Modifier.height(12.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Date Picker Button
                            OutlinedButton(
                                onClick = {
                                    DatePickerDialog(context, { _, year, month, day ->
                                        calendar.set(Calendar.YEAR, year)
                                        calendar.set(Calendar.MONTH, month)
                                        calendar.set(Calendar.DAY_OF_MONTH, day)
                                        hasSetReminder = true
                                    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.DateRange, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (!hasSetReminder) "Set Date" else SimpleDateFormat("MMM dd", Locale.getDefault()).format(calendar.time))
                            }

                            // Time Picker Button
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(context, { _, h, m ->
                                        calendar.set(Calendar.HOUR_OF_DAY, h)
                                        calendar.set(Calendar.MINUTE, m)
                                        calendar.set(Calendar.SECOND, 0)
                                        hasSetReminder = true
                                    }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Notifications, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (!hasSetReminder) "Set Time" else SimpleDateFormat("hh:mm a", Locale.getDefault()).format(calendar.time))
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        
                        Button(
                            onClick = {
                                if (taskTitle.isNotBlank()) {
                                    val cat = if (taskCategory.isNotBlank()) taskCategory else "General"
                                    val reminderTime = if (hasSetReminder) calendar.timeInMillis else null
                                    if (editingTask == null) {
                                        viewModel.addTask(taskTitle, "", cat, reminderTime)
                                    } else {
                                        viewModel.updateTask(editingTask!!.copy(title = taskTitle, category = cat, reminderTime = reminderTime))
                                    }
                                    taskTitle = ""
                                    taskCategory = ""
                                    hasSetReminder = false
                                    calendar = Calendar.getInstance()
                                    editingTask = null
                                    isInputVisible = false
                                }
                            },
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(if (editingTask == null) "Save Task" else "Update Task", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text("Your Journey", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 80.dp, start = 16.dp, end = 16.dp), modifier = Modifier.fillMaxSize()) {
                items(taskList, key = { it.id }) { task ->
                    TaskRow(
                        modifier = Modifier.animateItem(),
                        task = task,
                        onCheckedChange = { viewModel.toggleTaskCompletion(task) },
                        onDeleteClick = { viewModel.deleteTask(task) },
                        onEditClick = {
                            editingTask = task
                            taskTitle = task.title
                            taskCategory = task.category
                            if (task.reminderTime != null) {
                                calendar.timeInMillis = task.reminderTime
                                hasSetReminder = true
                            } else {
                                hasSetReminder = false
                                calendar = Calendar.getInstance()
                            }
                            isInputVisible = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TaskRow(
    modifier: Modifier = Modifier,
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(if (task.isCompleted) MaterialTheme.colorScheme.primaryContainer.copy(0.5f) else MaterialTheme.colorScheme.surfaceVariant, tween(500), label = "BgColor")
    val scale by animateFloatAsState(if (task.isCompleted) 0.98f else 1f, label = "Scale")

    Card(modifier.fillMaxWidth().scale(scale), RoundedCornerShape(20.dp), CardDefaults.cardColors(backgroundColor), CardDefaults.cardElevation(if (task.isCompleted) 0.dp else 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton({ onCheckedChange(!task.isCompleted) }, Modifier.clip(CircleShape).background(if (task.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(0.2f))) {
                Icon(Icons.Default.Done, "Complete", tint = if (task.isCompleted) MaterialTheme.colorScheme.onPrimary else Color.Transparent)
            }
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(task.title, style = MaterialTheme.typography.bodyLarge.copy(textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None, color = if (task.isCompleted) MaterialTheme.colorScheme.onSurface.copy(0.6f) else MaterialTheme.colorScheme.onSurface, fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.Medium))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(task.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.sp)
                    if (task.reminderTime != null) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Notifications, null, Modifier.size(12.dp), MaterialTheme.colorScheme.secondary)
                        Text(SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(task.reminderTime)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            IconButton(onEditClick) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onDeleteClick, colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Icon(Icons.Default.Delete, "Delete") }
        }
    }
}
