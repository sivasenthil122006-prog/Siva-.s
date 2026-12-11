package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SymptomGuide
import com.example.data.model.buildSlotLockId
import com.example.data.repository.SlotAlreadyBookedException
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.EmergencyDisclaimerBanner
import com.example.ui.viewmodel.MediFindViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DateOption(
    val dateKey: String,
    val displayLabel: String
)

private fun upcomingDates(): List<DateOption> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFmt = SimpleDateFormat("EEE, dd MMM", Locale.US)
    val cal = Calendar.getInstance()
    return List(7) { offset ->
        val copy = cal.clone() as Calendar
        copy.add(Calendar.DAY_OF_YEAR, offset)
        DateOption(
            dateKey = keyFmt.format(copy.time),
            displayLabel = labelFmt.format(copy.time)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingScreen(
    doctorId: String,
    viewModel: MediFindViewModel,
    selectedLanguage: AppLanguage,
    onBack: () -> Unit,
    onBookingConfirmed: () -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val doctorsState by viewModel.rankedDoctors.collectAsStateWithLifecycle()
    val slotLocks by viewModel.selectedDoctorSlotLocks.collectAsStateWithLifecycle()

    LaunchedEffect(doctorId) {
        viewModel.selectDoctorForDetail(doctorId)
    }

    val doctor = (doctorsState as? UiState.Success)?.data?.firstOrNull { it.doctor.id == doctorId }?.doctor
    val dates = remember { upcomingDates() }
    var selectedDate by remember { mutableStateOf(dates.first()) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var symptomNote by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val lockedIds = remember(slotLocks) { slotLocks.map { it.id }.toSet() }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onBookingConfirmed()
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text(strings.bookingConfirmedTitle) },
            text = {
                Text("${strings.bookingConfirmedDesc}\n${doctor?.name.orEmpty()} • ${selectedDate.displayLabel} • ${selectedSlot.orEmpty()}")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSuccessDialog = false
                        onBookingConfirmed()
                    },
                    modifier = Modifier.testTag("booking_done_button")
                ) {
                    Text(strings.navAppointments)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.bookAppointmentCta) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("booking_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (doctor == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(doctor.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = SymptomGuide.localizeSpecialty(doctor.specialty, selectedLanguage),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${doctor.clinicName} • ₹${doctor.consultationFee}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.selectDate, style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(dates, key = { it.dateKey }) { dateOpt ->
                                    FilterChip(
                                        selected = selectedDate.dateKey == dateOpt.dateKey,
                                        onClick = {
                                            selectedDate = dateOpt
                                            selectedSlot = null
                                            errorMsg = null
                                        },
                                        label = { Text(dateOpt.displayLabel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("date_chip_${dateOpt.dateKey}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(strings.selectTimeSlot, style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                doctor.availableSlots.forEach { slot ->
                                    val lockId = buildSlotLockId(doctor.id, selectedDate.dateKey, slot)
                                    val isBooked = lockedIds.contains(lockId)
                                    val isSelected = selectedSlot == slot && !isBooked
                                    Surface(
                                        onClick = {
                                            if (!isBooked) {
                                                selectedSlot = slot
                                                errorMsg = null
                                            }
                                        },
                                        enabled = !isBooked,
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isBooked -> MaterialTheme.colorScheme.surfaceVariant
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isBooked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                            }
                                        ),
                                        modifier = Modifier.testTag("slot_chip_${slot.replace(" ", "_")}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isBooked) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = strings.bookedLabel,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isBooked) "$slot (${strings.bookedLabel})" else slot,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = when {
                                                    isBooked -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = symptomNote,
                            onValueChange = { if (it.length <= 250) symptomNote = it },
                            label = { Text(strings.symptomNoteLabel) },
                            placeholder = { Text(strings.symptomNotePlaceholder) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booking_symptom_note")
                        )
                    }

                    if (errorMsg != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        EmergencyDisclaimerBanner()
                    }

                    item {
                        Button(
                            onClick = {
                                val chosenSlot = selectedSlot ?: return@Button
                                isSubmitting = true
                                errorMsg = null
                                scope.launch {
                                    val result = viewModel.bookAppointment(
                                        doctor = doctor,
                                        dateKey = selectedDate.dateKey,
                                        timeSlot = chosenSlot,
                                        symptomNote = symptomNote
                                    )
                                    isSubmitting = false
                                    result.onSuccess {
                                        showSuccessDialog = true
                                    }.onFailure { err ->
                                        errorMsg = if (err is SlotAlreadyBookedException) {
                                            strings.slotAlreadyBookedError
                                        } else {
                                            err.localizedMessage ?: strings.slotAlreadyBookedError
                                        }
                                    }
                                }
                            },
                            enabled = selectedSlot != null && !isSubmitting,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("confirm_booking_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "${strings.confirmBooking} • ₹${doctor.consultationFee}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
