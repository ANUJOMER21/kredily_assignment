package com.kredily.assignment

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kredily.assignment.service.LocationTrackingService
import com.kredily.assignment.ui.Screen.LocationHistoryScreen
import com.kredily.assignment.ui.Screen.TrackingViewModel
import com.kredily.assignment.ui.theme.Kredily_assignmentTheme
import com.kredily.assignment.util.SyncScheduler
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TrackingViewModel by viewModel()
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            Kredily_assignmentTheme {
                val context = LocalContext.current
                val pending = viewModel.pendingCount.collectAsState()
                val online = viewModel.isOnline.collectAsState()
                val isServiceRunning = LocationTrackingService.isRunning.collectAsState()
                val isSyncing = viewModel.isSyncing.collectAsState()
                var hasPermissions by remember { mutableStateOf(false) }
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                    onResult = { permissions ->
                        permissions.entries.forEach { (permission, isGranted) ->
                            Log.d("MainActivity", "Permission: $permission, Granted: $isGranted")
                        }

                        val locationPermissionGranted =
                            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

                        val notificationPermissionGranted =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissions[Manifest.permission.POST_NOTIFICATIONS] == true
                            } else {
                                true
                            }

                        hasPermissions = locationPermissionGranted && notificationPermissionGranted

                        if (!hasPermissions) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Location and notification permissions are required.")
                            }
                        }
                        Log.d("MainActivity", "Overall permissions granted: $hasPermissions")
                    }
                )

                val requiredPermissions = remember {
                    mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ).apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                fun checkAndRequestPermissions() {
                    val permissionsToRequest = requiredPermissions.filter {
                        ContextCompat.checkSelfPermission(
                            context,
                            it
                        ) != PackageManager.PERMISSION_GRANTED
                    }.toTypedArray()

                    if (permissionsToRequest.isNotEmpty()) {
                        Log.d(
                            "MainActivity",
                            "Requesting permissions: ${permissionsToRequest.joinToString()}"
                        )
                        permissionLauncher.launch(permissionsToRequest)
                    } else {
                        hasPermissions = true
                        Log.d("MainActivity", "All permissions already granted")
                    }
                }

                LaunchedEffect(Unit) {
                    checkAndRequestPermissions()
                }

                var selectedTabIndex by remember { mutableStateOf(0) }
                val tabs = listOf("Dashboard", "History")
                val locationHistory = viewModel.locationHistory.collectAsState()

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = "Location Tracker",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                            TabRow(selectedTabIndex = selectedTabIndex) {
                                tabs.forEachIndexed { index, title ->
                                    Tab(
                                        selected = selectedTabIndex == index,
                                        onClick = { selectedTabIndex = index },
                                        text = { Text(title) }
                                    )
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when (selectedTabIndex) {
                            0 -> DashboardScreen(
                                pending = pending.value,
                                online = online.value,
                                isServiceRunning = isServiceRunning.value,
                                isSyncing = isSyncing.value,
                                hasPermissions = hasPermissions,
                                onStartTracking = {
                                    if (hasPermissions) {
                                        Log.d(
                                            "MainActivity",
                                            "Start Tracking button clicked, permissions are granted."
                                        )
                                        val intent = Intent(
                                            context,
                                            LocationTrackingService::class.java
                                        ).apply {
                                            action = LocationTrackingService.ACTION_START
                                        }
                                        ContextCompat.startForegroundService(
                                            context,
                                            intent
                                        )
                                    } else {
                                        Log.d(
                                            "MainActivity",
                                            "Start Tracking button clicked, re-requesting permissions."
                                        )
                                        checkAndRequestPermissions()
                                    }
                                },
                                onStopTracking = {
                                    Log.d("MainActivity", "Stop Tracking button clicked")
                                    val intent = Intent(
                                        context,
                                        LocationTrackingService::class.java
                                    ).apply {
                                        action = LocationTrackingService.ACTION_STOP
                                    }
                                    ContextCompat.startForegroundService(
                                        context,
                                        intent
                                    )
                                },
                                checkAndRequestPermissions = ::checkAndRequestPermissions
                            )
                            1 -> LocationHistoryScreen(
                                locations = locationHistory.value,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SyncScheduler.schedule(this)
    }
}

@Composable
fun DashboardScreen(
    pending: Int,
    online: Boolean,
    isServiceRunning: Boolean,
    isSyncing: Boolean,
    hasPermissions: Boolean,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    checkAndRequestPermissions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (online) {
                                        Color(0xFFE8F5E9)
                                    } else {
                                        Color(0xFFFFEBEE)
                                    }
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (online) "Online" else "Offline",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (online) {
                                                Color(0xFF2E7D32)
                                            } else {
                                                Color(0xFFC62828)
                                            }
                                        )
                                        Text(
                                            text = if (online) {
                                                "Connected to network"
                                            } else {
                                                "No internet connection"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = pending.toString(),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (pending == 1) {
                                            "Pending Location"
                                        } else {
                                            "Pending Locations"
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                    if (pending > 0 && !online) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Will sync when online",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            if (isServiceRunning) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                            alpha = 0.5f
                                        )
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Location tracking is active",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onStartTracking,
                                    enabled = !isServiceRunning && hasPermissions,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(
                                        text = "Start Tracking",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onStopTracking,
                                    enabled = isServiceRunning,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = ButtonDefaults.outlinedButtonBorder
                                ) {
                                    Text(
                                        text = "Stop Tracking",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

        Spacer(modifier = Modifier.height(8.dp))
    }
}