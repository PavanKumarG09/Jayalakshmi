package com.example.jayalakshmi.presentation.calculations

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.LoomCalcEntry
import com.example.jayalakshmi.data.LoomCalculationRepository
import com.example.jayalakshmi.data.LoomCalcConfigRepository
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class CalculationsViewModel : ViewModel() {
    val entries: StateFlow<List<LoomCalcEntry>> =
        LoomCalculationRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Looms 1-6 plus any looms added with "+ Add Loom".
     * A loom that already has entries is always included.
     */
    val looms: StateFlow<List<Int>> =
        combine(LoomCalcConfigRepository.observeLooms(), entries) { configured, e ->
            (configured + e.map { it.loom })
                .filter { it >= 1 }
                .distinct()
                .sorted()
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            (1..LoomCalcConfigRepository.BASE_LOOMS).toList()
        )
}

/** The only predefined item names. Anything else is typed by the user. */
private val PRESET_ITEMS = listOf("Item", "Jari", "Wrap")

private val DANGER = Color(0xFFB3261E)

private fun fullDate(iso: String): String = try {
    LocalDate.parse(iso).format(
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    )
} catch (e: Exception) {
    iso
}

private fun fmtDateTime(ms: Long): String =
    if (ms <= 0L) "just now"
    else SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(ms))

private fun pickDate(
    context: Context,
    initial: LocalDate,
    onPick: (LocalDate) -> Unit
) {
    DatePickerDialog(
        context,
        { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth
    ).show()
}

@Composable
fun CalculationsScreen(
    userName: String,
    onBack: () -> Unit,
    vm: CalculationsViewModel = viewModel()
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val looms by vm.looms.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler {
        if (selected != null) selected = null else onBack()
    }

    val loom = selected

    if (loom == null) {
        LoomListContent(
            looms = looms,
            entries = entries,
            userName = userName,
            onOpen = { selected = it },
            onBack = onBack
        )
    } else {
        LoomDetailContent(
            loom = loom,
            entries = entries.filter { it.loom == loom },
            userName = userName,
            onBack = { selected = null }
        )
    }
}

@Composable
private fun CalcHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ArrowBack, "Back", tint = AntiqueGold)
            }

            Spacer(Modifier.size(8.dp))

            Column {
                Text(
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Ivory
                )
                Text(subtitle, fontSize = 12.sp, color = Ivory.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun LoomListContent(
    looms: List<Int>,
    entries: List<LoomCalcEntry>,
    userName: String,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var confirmAdd by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    val nextLoom = (looms.maxOrNull() ?: LoomCalcConfigRepository.BASE_LOOMS) + 1

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        CalcHeader("Calculations", "Pick a loom to view or add data", onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            looms.forEach { n ->
                val count = entries.count { it.loom == n }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(n) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Loom $n",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Burgundy
                            )
                            Text(
                                if (count == 1) "1 entry" else "$count entries",
                                fontSize = 13.sp,
                                color = WarmGrey
                            )
                        }

                        Text("›", fontSize = 26.sp, color = Burgundy)
                    }
                }
            }

            OutlinedButton(
                onClick = { confirmAdd = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !adding
            ) {
                Icon(
                    Icons.Default.Add,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = Burgundy
                )
                Spacer(Modifier.size(6.dp))
                Text("Add Loom", color = Burgundy)
            }
        }
    }

    if (confirmAdd) {
        AlertDialog(
            onDismissRequest = { if (!adding) confirmAdd = false },
            title = {
                Text(
                    "Add Loom $nextLoom?",
                    fontFamily = FontFamily.Serif,
                    color = Burgundy
                )
            },
            text = {
                Text(
                    "A new Loom $nextLoom will be created with the same data options as the other looms.",
                    fontSize = 13.sp,
                    color = WarmGrey
                )
            },
            confirmButton = {
                Button(
                    enabled = !adding,
                    onClick = {
                        adding = true

                        LoomCalcConfigRepository.addNextLoom(userName) { created ->
                            adding = false
                            confirmAdd = false

                            Toast.makeText(
                                context,
                                if (created != null) "Loom $created added"
                                else "Could not add loom. Check internet and Firestore rules.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
                ) {
                    Text(if (adding) "Adding..." else "Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmAdd = false },
                    enabled = !adding
                ) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

@Composable
private fun LoomDetailContent(
    loom: Int,
    entries: List<LoomCalcEntry>,
    userName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LoomCalcEntry?>(null) }
    var deleting by remember { mutableStateOf<LoomCalcEntry?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf<LoomCalcEntry?>(null) }

    val sorted = entries.sortedWith(
        compareBy<LoomCalcEntry>({ it.date }, { it.createdAt })
    )

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        CalcHeader("Loom $loom", "Data", onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Add Data")
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 3.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (sorted.isEmpty()) {
                        Text(
                            "No data for Loom $loom yet.",
                            color = WarmGrey,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    sorted.forEach { e ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                fullDate(e.date),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Burgundy
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                e.particulars,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Charcoal
                            )

                            if (e.expression.isNotBlank()) {
                                Text(
                                    e.expression,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Charcoal
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            Text(
                                "${e.lastChangedBy} · ${fmtDateTime(e.lastChangedAt)}",
                                fontSize = 10.sp,
                                color = WarmGrey
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    "Edit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Burgundy,
                                    modifier = Modifier
                                        .clickable { editing = e }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )

                                if (e.photo.isNotBlank()) {
                                    Text(
                                        "View Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        modifier = Modifier
                                            .clickable { viewingPhoto = e }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                Text(
                                    "Delete",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DANGER,
                                    modifier = Modifier
                                        .clickable { deleting = e }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(SoftBeige)
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        DataDialog(
            loom = loom,
            userName = userName,
            existing = null,
            onDismiss = { showAdd = false },
            onSave = { date, particulars, data, photoUri, _, done ->
                LoomCalculationRepository.addEntry(
                    context,
                    loom,
                    date.toString(),
                    particulars,
                    data,
                    photoUri,
                    userName
                ) { ok ->
                    done()
                    if (ok) {
                        showAdd = false
                    } else {
                        Toast.makeText(
                            context,
                            "Could not save. Check internet and Firestore rules.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    val toEdit = editing

    if (toEdit != null) {
        DataDialog(
            loom = loom,
            userName = userName,
            existing = toEdit,
            onDismiss = { editing = null },
            onSave = { date, particulars, data, photoUri, removePhoto, done ->
                LoomCalculationRepository.updateEntry(
                    context,
                    toEdit,
                    date.toString(),
                    particulars,
                    data,
                    photoUri,
                    removePhoto,
                    userName
                ) { ok ->
                    done()
                    if (ok) {
                        editing = null
                    } else {
                        Toast.makeText(
                            context,
                            "Could not update. Check internet and Firestore rules.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    val photoEntry = viewingPhoto

    if (photoEntry != null) {
        PhotoViewDialog(
            entry = photoEntry,
            onDismiss = { viewingPhoto = null }
        )
    }

    val toDelete = deleting

    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) deleting = null },
            title = {
                Text(
                    "Delete this entry?",
                    fontFamily = FontFamily.Serif,
                    color = Burgundy
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${fullDate(toDelete.date)} · ${toDelete.particulars}",
                        color = Charcoal
                    )

                    if (toDelete.expression.isNotBlank()) {
                        Text(toDelete.expression, color = Charcoal)
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        "This will permanently remove it from Loom $loom. This cannot be undone.",
                        fontSize = 13.sp,
                        color = WarmGrey
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !deleteBusy,
                    onClick = {
                        deleteBusy = true

                        LoomCalculationRepository.deleteEntry(toDelete) { ok ->
                            deleteBusy = false

                            if (ok) {
                                deleting = null
                            } else {
                                Toast.makeText(
                                    context,
                                    "Could not delete. Check internet and Firestore rules.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DANGER)
                ) {
                    Text(if (deleteBusy) "Deleting..." else "Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleting = null },
                    enabled = !deleteBusy
                ) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

/** Displays the Base64 photo stored directly in Firestore. */
@Composable
private fun PhotoViewDialog(
    entry: LoomCalcEntry,
    onDismiss: () -> Unit
) {
    var image by remember(entry.id) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(entry.id) { mutableStateOf(false) }

    LaunchedEffect(entry.photo) {
        image = null
        failed = false

        try {
            if (entry.photo.isBlank()) {
                failed = true
            } else {
                val bytes = Base64.decode(entry.photo, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size
                )

                if (bitmap != null) {
                    image = bitmap.asImageBitmap()
                } else {
                    failed = true
                }
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${fullDate(entry.date)} · ${entry.particulars}",
                fontFamily = FontFamily.Serif,
                color = Burgundy,
                fontSize = 16.sp
            )
        },
        text = {
            when {
                image != null -> Image(
                    bitmap = image!!,
                    contentDescription = "Attached photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )

                failed -> Text(
                    "Could not display the photo.",
                    color = DANGER
                )

                else -> Text(
                    "Loading photo...",
                    color = WarmGrey
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Burgundy)
            }
        }
    )
}

/**
 * Used for adding new data and editing saved entries.
 * Data is saved exactly as typed. Nothing is calculated.
 */
@Composable
private fun DataDialog(
    loom: Int,
    userName: String,
    existing: LoomCalcEntry?,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, String, Uri?, Boolean, () -> Unit) -> Unit
) {
    val context = LocalContext.current

    var date by remember {
        mutableStateOf(
            existing?.let {
                runCatching { LocalDate.parse(it.date) }.getOrNull()
            } ?: LocalDate.now()
        )
    }

    var particulars by remember { mutableStateOf(existing?.particulars ?: "") }
    var data by remember { mutableStateOf(existing?.expression ?: "") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var removeExisting by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            photoUri = uri
            removeExisting = false
        }
    }

    val hadPhoto = existing != null && existing.photo.isNotBlank()
    val hasPhoto = photoUri != null || (hadPhoto && !removeExisting)

    val valid = particulars.trim().isNotEmpty() && data.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(
                if (existing == null) "Add Data · Loom $loom"
                else "Edit Data · Loom $loom",
                fontFamily = FontFamily.Serif,
                color = Burgundy
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Date: ${fullDate(date.toString())}",
                        color = Burgundy
                    )
                }

                OutlinedTextField(
                    value = particulars,
                    onValueChange = {
                        if (it.length <= 60) particulars = it
                    },
                    label = { Text("Particular") },
                    supportingText = {
                        Text("Tap Item, Jari or Wrap, or type any name")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRESET_ITEMS.forEach { label ->
                        val chosen = particulars.trim().equals(
                            label,
                            ignoreCase = true
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (chosen) Burgundy else SoftBeige,
                            modifier = Modifier.clickable {
                                particulars = label
                            }
                        ) {
                            Text(
                                label,
                                fontSize = 13.sp,
                                color = if (chosen) Ivory else Burgundy,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 6.dp
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = data,
                    onValueChange = {
                        if (it.length <= 500) data = it
                    },
                    label = { Text("Calculation / Data, e.g. 670 × 270") },
                    minLines = 2,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    when {
                        photoUri != null -> "Photo selected"
                        hasPhoto -> "Photo attached"
                        else -> "No photo attached"
                    },
                    fontSize = 13.sp,
                    color = if (hasPhoto) Charcoal else WarmGrey
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch("image/*")
                        },
                        enabled = !saving
                    ) {
                        Text(
                            if (hasPhoto) "Change Photo" else "Add Photo",
                            color = Burgundy
                        )
                    }

                    if (hasPhoto) {
                        TextButton(
                            onClick = {
                                photoUri = null
                                removeExisting = hadPhoto
                            },
                            enabled = !saving
                        ) {
                            Text("Remove", color = DANGER)
                        }
                    }
                }

                Text(
                    if (existing == null) {
                        "Recorded by: $userName"
                    } else {
                        "Originally by ${existing.recordedBy}. This edit will be logged as $userName."
                    },
                    fontSize = 12.sp,
                    color = WarmGrey
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    saving = true

                    onSave(
                        date,
                        particulars.trim(),
                        data,
                        photoUri,
                        removeExisting
                    ) {
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) {
                Text(
                    if (saving) "Saving..."
                    else if (existing == null) "Save" else "Update"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving
            ) {
                Text("Cancel", color = WarmGrey)
            }
        }
    )
}