package com.ducnguyen.carparking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ParkingStore(applicationContext)
        setContent {
            CarParkingTheme {
                CarParkingApp(store)
            }
        }
    }
}

@Composable
private fun CarParkingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF0B5FA5),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD6E8F7),
            onPrimaryContainer = Color(0xFF073763),
            secondary = Color(0xFF0E7C6B),
            secondaryContainer = Color(0xFFD3EEE7),
            onSecondaryContainer = Color(0xFF06473E),
            background = Color(0xFFF4F7FA),
            surface = Color.White,
            onSurface = Color(0xFF14202B),
            onSurfaceVariant = Color(0xFF5B6B7A),
            outlineVariant = Color(0xFFC9D5E0),
            error = Color(0xFFB3261E)
        ),
        content = content
    )
}

private enum class Tab { GARAGE, HISTORY }

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm, dd/MM/yyyy", Locale("vi", "VN")).format(Date(timestamp))

private fun vehicleEmoji(type: VehicleType): String = when (type) {
    VehicleType.CAR -> "🚗"
    VehicleType.MOTORBIKE -> "🏍️"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarParkingApp(store: ParkingStore) {
    var state by remember(store) { mutableStateOf(store.load()) }
    val updateState: (AppState) -> Unit = { newState ->
        state = newState
        store.save(newState)
    }

    var tab by remember { mutableStateOf(Tab.GARAGE) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var parkingVehicleId by remember { mutableStateOf<String?>(null) }
    var clearingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var deletingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    fun saveLocation(vehicle: Vehicle, building: String, floor: String, zone: String) {
        val now = System.currentTimeMillis()
        val location = ParkingLocation(building, floor, zone.trim(), now)
        val entry = HistoryEntry(
            id = UUID.randomUUID().toString(),
            vehicleId = vehicle.id,
            vehicleName = vehicle.name,
            plate = vehicle.plate,
            type = vehicle.type,
            building = building,
            floor = floor,
            zone = zone.trim(),
            timestamp = now,
            cleared = false
        )
        updateState(
            state.copy(
                locations = state.locations + (vehicle.id to location),
                history = listOf(entry) + state.history
            )
        )
    }

    fun clearLocation(vehicle: Vehicle) {
        val old = state.locations[vehicle.id] ?: return
        val entry = HistoryEntry(
            id = UUID.randomUUID().toString(),
            vehicleId = vehicle.id,
            vehicleName = vehicle.name,
            plate = vehicle.plate,
            type = vehicle.type,
            building = old.building,
            floor = old.floor,
            zone = old.zone,
            timestamp = System.currentTimeMillis(),
            cleared = true
        )
        updateState(
            state.copy(
                locations = state.locations - vehicle.id,
                history = listOf(entry) + state.history
            )
        )
    }

    fun saveVehicle(vehicle: Vehicle) {
        val exists = state.vehicles.any { it.id == vehicle.id }
        val vehicles = if (exists) {
            state.vehicles.map { if (it.id == vehicle.id) vehicle else it }
        } else {
            state.vehicles + vehicle
        }
        updateState(state.copy(vehicles = vehicles))
    }

    fun deleteVehicle(vehicle: Vehicle) {
        updateState(
            state.copy(
                vehicles = state.vehicles.filter { it.id != vehicle.id },
                locations = state.locations - vehicle.id,
                history = state.history.filter { it.vehicleId != vehicle.id }
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Vị trí đỗ xe", fontWeight = FontWeight.Bold)
                        Text(
                            "Hầm B1 · B2 · B3 — River / Park",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == Tab.GARAGE,
                    onClick = { tab = Tab.GARAGE },
                    icon = { Text("🚗", fontSize = 20.sp) },
                    label = { Text("Xe của tôi") }
                )
                NavigationBarItem(
                    selected = tab == Tab.HISTORY,
                    onClick = { tab = Tab.HISTORY },
                    icon = { Text("🕘", fontSize = 20.sp) },
                    label = { Text("Lịch sử") }
                )
            }
        },
        floatingActionButton = {
            if (tab == Tab.GARAGE) {
                ExtendedFloatingActionButton(onClick = { showAddVehicle = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Thêm xe")
                    Spacer(Modifier.width(8.dp))
                    Text("Thêm xe")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (tab) {
                Tab.GARAGE -> GarageScreen(
                    state = state,
                    onPark = { parkingVehicleId = it.id },
                    onEditVehicle = { editingVehicle = it },
                    onClearLocation = { clearingVehicle = it }
                )
                Tab.HISTORY -> HistoryScreen(
                    history = state.history,
                    onClearHistoryRequest = { confirmClearHistory = true }
                )
            }
        }
    }

    if (showAddVehicle) {
        VehicleDialog(
            vehicle = null,
            onDismiss = { showAddVehicle = false },
            onSave = { vehicle ->
                saveVehicle(vehicle)
                showAddVehicle = false
            },
            onDeleteRequest = null
        )
    }

    editingVehicle?.let { vehicle ->
        VehicleDialog(
            vehicle = vehicle,
            onDismiss = { editingVehicle = null },
            onSave = { updated ->
                saveVehicle(updated)
                editingVehicle = null
            },
            onDeleteRequest = {
                editingVehicle = null
                deletingVehicle = vehicle
            }
        )
    }

    parkingVehicleId?.let { vehicleId ->
        val vehicle = state.vehicles.firstOrNull { it.id == vehicleId }
        if (vehicle != null) {
            ParkingDialog(
                vehicles = state.vehicles,
                initialVehicleId = vehicleId,
                initialLocation = state.locations[vehicleId],
                onDismiss = { parkingVehicleId = null },
                onSave = { selectedVehicle, building, floor, zone ->
                    saveLocation(selectedVehicle, building, floor, zone)
                    parkingVehicleId = null
                }
            )
        } else {
            parkingVehicleId = null
        }
    }

    clearingVehicle?.let { vehicle ->
        ConfirmDialog(
            title = "Đã lấy xe?",
            message = "Xoá vị trí đỗ hiện tại của \"${vehicle.name}\" và ghi vào lịch sử?",
            confirmText = "Đã lấy xe",
            onConfirm = {
                clearLocation(vehicle)
                clearingVehicle = null
            },
            onDismiss = { clearingVehicle = null }
        )
    }

    deletingVehicle?.let { vehicle ->
        ConfirmDialog(
            title = "Xoá xe này?",
            message = "Xe \"${vehicle.name}\", vị trí đỗ và lịch sử của xe này sẽ bị xoá khỏi máy.",
            confirmText = "Xoá xe",
            destructive = true,
            onConfirm = {
                deleteVehicle(vehicle)
                deletingVehicle = null
            },
            onDismiss = { deletingVehicle = null }
        )
    }

    if (confirmClearHistory) {
        ConfirmDialog(
            title = "Xoá toàn bộ lịch sử?",
            message = "Các lần đỗ xe trước đây sẽ bị xoá. Vị trí đỗ hiện tại không bị ảnh hưởng.",
            confirmText = "Xoá lịch sử",
            destructive = true,
            onConfirm = {
                updateState(state.copy(history = emptyList()))
                confirmClearHistory = false
            },
            onDismiss = { confirmClearHistory = false }
        )
    }
}

@Composable
private fun GarageScreen(
    state: AppState,
    onPark: (Vehicle) -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onClearLocation: (Vehicle) -> Unit
) {
    val parkedCount = state.vehicles.count { state.locations.containsKey(it.id) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.vehicles.isEmpty()) {
                        "Chưa có xe nào. Bấm \"Thêm xe\" để bắt đầu."
                    } else {
                        "Đang đỗ: $parkedCount/${state.vehicles.size} xe"
                    },
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        if (state.vehicles.isEmpty()) {
            item {
                Text(
                    "Thêm ô tô hoặc xe máy của bạn, rồi mỗi lần đỗ xe chỉ cần bấm " +
                        "\"Lưu vị trí\" và chọn toà + tầng hầm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(state.vehicles, key = { it.id }) { vehicle ->
            VehicleCard(
                vehicle = vehicle,
                location = state.locations[vehicle.id],
                onPark = { onPark(vehicle) },
                onEditVehicle = { onEditVehicle(vehicle) },
                onClearLocation = { onClearLocation(vehicle) }
            )
        }
    }
}

@Composable
private fun VehicleCard(
    vehicle: Vehicle,
    location: ParkingLocation?,
    onPark: () -> Unit,
    onEditVehicle: () -> Unit,
    onClearLocation: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (vehicle.type == VehicleType.CAR) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(vehicleEmoji(vehicle.type), fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        vehicle.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(vehicle.plate.ifBlank { "Chưa có biển số" })
                            append(" • ")
                            append(vehicle.type.label)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditVehicle) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Sửa thông tin xe",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (location != null) Color(0xFFE8F1FA) else Color(0xFFF1F1F1)
                    )
                    .padding(12.dp)
            ) {
                if (location != null) {
                    Column {
                        Text(
                            "${location.building} • Tầng ${location.floor}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (location.zone.isNotBlank()) {
                            Text(location.zone, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "Lưu lúc ${formatTime(location.updatedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        "Chưa lưu vị trí đỗ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPark,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (location != null) "📍 Đổi vị trí" else "📍 Lưu vị trí")
                }
                if (location != null) {
                    OutlinedButton(
                        onClick = onClearLocation,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Đã lấy xe")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    history: List<HistoryEntry>,
    onClearHistoryRequest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Lịch sử đỗ xe",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistoryRequest) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Xoá lịch sử", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            Text(
                "Chưa có lần đỗ xe nào được lưu. " +
                    "Vào tab \"Xe của tôi\", chọn xe rồi bấm \"Lưu vị trí\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(vehicleEmoji(entry.type), fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.vehicleName +
                                        entry.plate.takeIf { it.isNotBlank() }
                                            ?.let { " • $it" }.orEmpty(),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (entry.cleared) {
                                    Text(
                                        "Đã lấy xe${if (entry.building.isNotBlank()) " (trước đó ở ${entry.building} • ${entry.floor})" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        buildString {
                                            append("Đỗ ở ${entry.building} • Tầng ${entry.floor}")
                                            if (entry.zone.isNotBlank()) append(" • ${entry.zone}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    formatTime(entry.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ParkingDialog(
    vehicles: List<Vehicle>,
    initialVehicleId: String,
    initialLocation: ParkingLocation?,
    onDismiss: () -> Unit,
    onSave: (Vehicle, String, String, String) -> Unit
) {
    var selectedVehicleId by remember(initialVehicleId) {
        mutableStateOf(initialVehicleId)
    }
    var building by remember(initialLocation?.building) {
        mutableStateOf(initialLocation?.building ?: "PARK 1")
    }
    var floor by remember(initialLocation?.floor) {
        mutableStateOf(initialLocation?.floor ?: "B1")
    }
    var zone by remember(initialVehicleId, initialLocation?.zone) {
        mutableStateOf(initialLocation?.zone.orEmpty())
    }
    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
    val quickNotes = listOf("Gần thang máy", "Gần cầu thang", "Góc trong cùng")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lưu vị trí đỗ xe", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionLabel("Xe")
                vehicles.chunked(2).forEach { rowVehicles ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowVehicles.forEach { vehicle ->
                            ChoiceChip(
                                text = vehicle.name,
                                selected = vehicle.id == selectedVehicleId,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedVehicleId = vehicle.id }
                            )
                        }
                        if (rowVehicles.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                SectionLabel("Toà nhà")
                ParkingConstants.BUILDINGS.chunked(2).forEach { rowBuildings ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowBuildings.forEach { item ->
                            ChoiceChip(
                                text = item,
                                selected = building == item,
                                modifier = Modifier.weight(1f),
                                onClick = { building = item }
                            )
                        }
                        if (rowBuildings.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                SectionLabel("Tầng hầm")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ParkingConstants.FLOORS.forEach { item ->
                        ChoiceChip(
                            text = item,
                            selected = floor == item,
                            modifier = Modifier.weight(1f),
                            onClick = { floor = item }
                        )
                    }
                }
                SectionLabel("Số cột / mốc dễ nhớ (tuỳ chọn)")
                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("VD: Cột 15, gần thang máy") },
                    singleLine = false,
                    maxLines = 3
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickNotes.forEach { note ->
                        ChoiceChip(
                            text = note,
                            selected = zone == note,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                zone = if (zone == note) "" else note
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedVehicle?.let { onSave(it, building, floor, zone) }
                },
                enabled = selectedVehicle != null
            ) {
                Text("Lưu vị trí")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}

@Composable
private fun VehicleDialog(
    vehicle: Vehicle?,
    onDismiss: () -> Unit,
    onSave: (Vehicle) -> Unit,
    onDeleteRequest: (() -> Unit)?
) {
    val isNew = vehicle == null
    var name by remember(vehicle?.id) { mutableStateOf(vehicle?.name.orEmpty()) }
    var plate by remember(vehicle?.id) { mutableStateOf(vehicle?.plate.orEmpty()) }
    var type by remember(vehicle?.id) {
        mutableStateOf(vehicle?.type ?: VehicleType.CAR)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isNew) "Thêm xe mới" else "Sửa thông tin xe",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tên xe") },
                    placeholder = { Text("VD: Ô tô trắng nhà mình") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Biển số (tuỳ chọn)") },
                    placeholder = { Text("VD: 30A-123.45") },
                    singleLine = true
                )
                SectionLabel("Loại xe")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(
                        text = "🚗 Ô tô",
                        selected = type == VehicleType.CAR,
                        modifier = Modifier.weight(1f),
                        onClick = { type = VehicleType.CAR }
                    )
                    ChoiceChip(
                        text = "🏍️ Xe máy",
                        selected = type == VehicleType.MOTORBIKE,
                        modifier = Modifier.weight(1f),
                        onClick = { type = VehicleType.MOTORBIKE }
                    )
                }
                if (onDeleteRequest != null) {
                    TextButton(onClick = onDeleteRequest) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Xoá xe này", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Vehicle(
                            id = vehicle?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            plate = plate.trim().uppercase(),
                            type = type
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (isNew) "Thêm xe" else "Lưu thay đổi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            if (destructive) {
                Button(onClick = onConfirm) { Text(confirmText) }
            } else {
                Button(onClick = onConfirm) { Text(confirmText) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}
